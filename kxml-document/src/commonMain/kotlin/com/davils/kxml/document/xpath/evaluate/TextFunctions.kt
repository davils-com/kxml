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
package com.davils.kxml.document.xpath.evaluate

import com.davils.kxml.document.internal.appendCode
import com.davils.kxml.document.internal.codePointCountOf
import com.davils.kxml.document.internal.codePointsOf
import com.davils.kxml.document.xpath.syntax.CoreFunction

internal class TextFunctions(private val conversions: Conversions, private val bounds: EvaluationBounds) {
    val handlers: Map<CoreFunction, FunctionHandler> = mapOf(
        CoreFunction.String to FunctionHandler { arguments, focus -> Value.Text(contextText(arguments, focus)) },
        CoreFunction.Concat to FunctionHandler { arguments, _ -> concat(arguments) },
        CoreFunction.StartsWith to FunctionHandler { arguments, _ ->
            val [text, prefix] = texts(arguments)
            Value.Truth(text.startsWith(prefix))
        },
        CoreFunction.Contains to FunctionHandler { arguments, _ ->
            val [text, pattern] = texts(arguments)
            Value.Truth(indexIn(text, pattern) >= 0)
        },
        CoreFunction.SubstringBefore to FunctionHandler { arguments, _ -> before(arguments) },
        CoreFunction.SubstringAfter to FunctionHandler { arguments, _ -> after(arguments) },
        CoreFunction.Substring to FunctionHandler { arguments, _ -> substring(arguments) },
        CoreFunction.StringLength to FunctionHandler { arguments, focus ->
            val text = contextText(arguments, focus)
            Value.Number(text.codePointCountOf().toDouble())
        },
        CoreFunction.NormalizeSpace to FunctionHandler { arguments, focus ->
            Value.Text(normalizedSpaceOf(contextText(arguments, focus)))
        },
        CoreFunction.Translate to FunctionHandler { arguments, _ -> translate(arguments) },
    )

    private fun contextText(arguments: List<Value>, focus: Focus): String {
        val value = conversions.argumentOrContext(arguments, focus)
        val text = conversions.stringOf(value)
        bounds.copied(text.length)
        return text
    }

    private fun texts(arguments: List<Value>): Pair<String, String> {
        val first = conversions.stringOf(arguments[0])
        val second = conversions.stringOf(arguments[1])
        bounds.copied(first.length + second.length)
        return first to second
    }

    private fun concat(arguments: List<Value>): Value {
        val result = StringBuilder()
        arguments.forEach { argument ->
            val text = conversions.stringOf(argument)
            bounds.length(result.length + text.length)
            bounds.copied(text.length)
            result.append(text)
        }
        return Value.Text(result.toString())
    }

    private fun before(arguments: List<Value>): Value {
        val [text, pattern] = texts(arguments)
        val index = indexIn(text, pattern)
        if (index < 0) return Value.Text("")
        return Value.Text(text.substring(startIndex = 0, endIndex = index))
    }

    private fun after(arguments: List<Value>): Value {
        val [text, pattern] = texts(arguments)
        val index = indexIn(text, pattern)
        if (index < 0) return Value.Text("")
        return Value.Text(text.substring(startIndex = index + pattern.length))
    }

    private fun substring(arguments: List<Value>): Value {
        val text = conversions.stringOf(arguments[0])
        bounds.copied(text.length)
        val codes = text.codePointsOf()
        val start = roundOf(conversions.numberOf(arguments[1]))
        val length = arguments.getOrNull(2)?.let { argument -> roundOf(conversions.numberOf(argument)) }
        val end = start + (length ?: Double.POSITIVE_INFINITY)
        val from = maxOf(a = start, b = 1.0)
        val until = minOf(a = end, b = codes.size + 1.0)
        if (!(from < until)) return Value.Text("")
        val result = StringBuilder()
        for (index in from.toInt() - 1..<until.toInt() - 1) result.appendCode(codes[index])
        return Value.Text(result.toString())
    }

    private fun translate(arguments: List<Value>): Value {
        val text = conversions.stringOf(arguments[0])
        val from = conversions.stringOf(arguments[1])
        val to = conversions.stringOf(arguments[2])
        bounds.copied(text.length + from.length + to.length)
        return Value.Text(translated(text, from = from, to = to))
    }
}
