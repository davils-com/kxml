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

import com.davils.kxml.document.xpath.XPathNodeKind
import com.davils.kxml.document.xpath.syntax.Axis
import com.davils.kxml.document.xpath.syntax.NodeTest
import com.davils.kxml.document.xpath.syntax.Step

private val principals: Map<Axis, XPathNodeKind> = mapOf(
    Axis.Attribute to XPathNodeKind.Attribute,
    Axis.Namespace to XPathNodeKind.Namespace,
)

internal class StepMatching(private val nodes: NodeAccess) {
    fun matches(key: Long, step: Step): Boolean {
        val kind = nodes.kindOf(key)
        val isPrincipal = kind == principalOf(step.axis)
        return when (val test = step.test) {
            NodeTest.AnyNode -> true
            NodeTest.Text -> kind == XPathNodeKind.Text
            NodeTest.Comment -> kind == XPathNodeKind.Comment
            is NodeTest.Instruction -> kind == XPathNodeKind.ProcessingInstruction && targets(key, test.target)
            NodeTest.AnyName -> isPrincipal
            is NodeTest.AnyLocal -> isPrincipal && nodes.nameOf(key)?.namespace == test.namespace
            is NodeTest.Name -> isPrincipal && named(key, test)
        }
    }

    private fun targets(key: Long, target: String?): Boolean = target == null || nodes.nameOf(key)?.local == target

    private fun named(key: Long, test: NodeTest.Name): Boolean {
        val name = nodes.nameOf(key) ?: return false
        return name.local == test.local && name.namespace == test.namespace
    }

    private fun principalOf(axis: Axis): XPathNodeKind = principals[axis] ?: XPathNodeKind.Element
}
