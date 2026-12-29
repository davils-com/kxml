/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
@file:OptIn(DavilsInternal::class)

package com.davils.kxml.document.xpath.evaluate

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.kxml.core.limit.XmlLimits
import com.davils.kxml.core.name.XmlName
import com.davils.kxml.document.navigation.DocumentModel
import com.davils.kxml.document.navigation.NodeKind
import com.davils.kxml.document.xpath.XPathValue
import com.davils.kxml.document.xpath.syntax.Axis
import com.davils.kxml.document.xpath.syntax.Expression
import com.davils.kxml.document.xpath.syntax.Step

internal class Evaluator(
    private val model: DocumentModel,
    limits: XmlLimits,
    private val variables: Map<XmlName, XPathValue>,
    val bounds: EvaluationBounds = EvaluationBounds(limits),
) {
    val nodes: NodeAccess = NodeAccess(model, bounds)
    val conversions: Conversions = Conversions(nodes)
    private val matching: StepMatching = StepMatching(nodes)
    private val walker: AxisWalker = AxisWalker(nodes, bounds)
    private val comparisons: Comparisons = Comparisons(conversions, nodes, bounds)
    private val functions: Functions = Functions(this)

    private val evaluating = DeepRecursiveFunction<Evaluation, Value> { evaluation ->
        evaluated(evaluation.expression, evaluation.focus)
    }

    fun evaluate(expression: Expression, focus: Focus): Value = evaluating(Evaluation(expression, focus))

    fun nodesOf(expression: Expression, focus: Focus): LongArray = conversions.nodesOf(evaluate(expression, focus))

    fun collector(): KeyCollector = KeyCollector(capacity = model.size, bounds = bounds)

    private suspend fun DeepRecursiveScope<Evaluation, Value>.evaluated(expression: Expression, focus: Focus): Value {
        bounds.charge()
        return when (expression) {
            is Expression.Or -> Value.Truth(expression.operands.any { operand -> isTrue(operand, focus) })
            is Expression.And -> Value.Truth(expression.operands.all { operand -> isTrue(operand, focus) })
            is Expression.Comparison -> comparison(expression, focus)
            is Expression.Arithmetic -> arithmetic(expression, focus)
            is Expression.Negation -> negation(expression, focus)
            is Expression.Union -> union(expression, focus)
            is Expression.Path -> Value.Nodes(path(expression, focus))
            is Expression.Filter -> Value.Nodes(filtered(keys(expression.primary, focus), expression.predicates))
            is Expression.Literal -> Value.Text(expression.value)
            is Expression.Number -> Value.Number(expression.value)
            is Expression.Variable -> variable(expression)
            is Expression.Call -> call(expression, focus)
        }
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.value(expression: Expression, focus: Focus): Value =
        callRecursive(Evaluation(expression, focus))

    private suspend fun DeepRecursiveScope<Evaluation, Value>.keys(expression: Expression, focus: Focus): LongArray =
        conversions.nodesOf(value(expression, focus))

    private suspend fun DeepRecursiveScope<Evaluation, Value>.number(expression: Expression, focus: Focus): Double =
        conversions.numberOf(value(expression, focus))

    private suspend fun DeepRecursiveScope<Evaluation, Value>.isTrue(expression: Expression, focus: Focus): Boolean =
        conversions.truthOf(value(expression, focus))

    private suspend fun DeepRecursiveScope<Evaluation, Value>.call(call: Expression.Call, focus: Focus): Value {
        val arguments = call.arguments.map { argument -> value(argument, focus) }
        return functions.call(call.function, arguments, focus)
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.comparison(
        comparison: Expression.Comparison,
        focus: Focus,
    ): Value {
        var result = value(comparison.first, focus)
        comparison.links.forEach { [operator, operand] ->
            val right = value(operand, focus)
            result = Value.Truth(comparisons.holds(result, operator, right))
        }
        return result
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.arithmetic(
        arithmetic: Expression.Arithmetic,
        focus: Focus,
    ): Value {
        var result = number(arithmetic.first, focus)
        arithmetic.links.forEach { [operator, operand] ->
            result = operator.applied(left = result, right = number(operand, focus))
        }
        return Value.Number(result)
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.negation(
        negation: Expression.Negation,
        focus: Focus,
    ): Value {
        val number = number(negation.operand, focus)
        if (negation.isNegated) return Value.Number(-number)
        return Value.Number(number)
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.union(union: Expression.Union, focus: Focus): Value {
        val collector = collector()
        union.operands.forEach { operand -> collector.addAll(keys(operand, focus)) }
        return Value.Nodes(collector.keys())
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.path(path: Expression.Path, focus: Focus): LongArray {
        var context = startOf(path, focus)
        path.steps.forEach { step -> context = step(context, step) }
        return context
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.startOf(path: Expression.Path, focus: Focus): LongArray {
        val base = path.base ?: return contextOf(path, focus)
        return keys(base, focus)
    }

    private fun contextOf(path: Expression.Path, focus: Focus): LongArray {
        if (path.isAbsolute) return longArrayOf(NodeKeys.keyOf(DocumentModel.ROOT))
        return longArrayOf(focus.key)
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.step(context: LongArray, step: Step): LongArray {
        val collector = collector()
        if (step.predicates.isEmpty()) {
            unfiltered(context, step, collector)
            return collector.keys()
        }
        context.forEach { key -> collector.addAll(filtered(matchesOf(key, step), step.predicates)) }
        return collector.keys()
    }

    private fun unfiltered(context: LongArray, step: Step, collector: KeyCollector) {
        val isDescending = step.axis == Axis.Descendant || step.axis == Axis.DescendantOrSelf
        var coveredEnd = -1
        context.forEach { key ->
            val ordinal = NodeKeys.ordinalOf(key)
            val isTreeNode = !NodeKeys.isNamespace(key) && model.kind(ordinal) != NodeKind.Attribute
            val isSpanning = isDescending && isTreeNode
            if (isSpanning && ordinal < coveredEnd) return@forEach
            walker.walk(step.axis, key) { candidate -> if (matching.matches(candidate, step)) collector.add(candidate) }
            if (isSpanning) coveredEnd = maxOf(a = coveredEnd, b = model.end(ordinal))
        }
    }

    private fun matchesOf(key: Long, step: Step): LongArray {
        val found = mutableListOf<Long>()
        walker.walk(step.axis, key) { candidate -> if (matching.matches(candidate, step)) found += candidate }
        bounds.results(found.size)
        return found.toLongArray()
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.filtered(
        candidates: LongArray,
        predicates: List<Expression>,
    ): LongArray {
        var kept = candidates
        predicates.forEach { predicate -> kept = filtered(kept, predicate) }
        return kept
    }

    private suspend fun DeepRecursiveScope<Evaluation, Value>.filtered(
        candidates: LongArray,
        predicate: Expression,
    ): LongArray {
        val kept = mutableListOf<Long>()
        candidates.forEachIndexed { index, key ->
            val focus = Focus(key = key, position = index + 1, size = candidates.size)
            if (accepts(value(predicate, focus), focus.position)) kept += key
        }
        return kept.toLongArray()
    }

    private fun accepts(value: Value, position: Int): Boolean {
        val number = value as? Value.Number ?: return conversions.truthOf(value)
        return number.value == position.toDouble()
    }

    private fun variable(variable: Expression.Variable): Value {
        val bound = variables[variable.name]
            ?: throw IllegalArgumentException("The variable ${SafeText.quoted(variable.name.local)} is not bound")
        return when (bound) {
            is XPathValue.Text -> Value.Text(bound.value)
            is XPathValue.Number -> Value.Number(bound.value)
            is XPathValue.Truth -> Value.Truth(bound.isTrue)
            is XPathValue.NodeSet -> throw IllegalArgumentException("A variable holds a string, a number or a boolean")
        }
    }

    private class Evaluation(val expression: Expression, val focus: Focus)
}
