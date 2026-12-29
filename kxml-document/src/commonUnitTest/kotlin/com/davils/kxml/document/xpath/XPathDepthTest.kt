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

package com.davils.kxml.document.xpath

import com.davils.kxml.core.limit.XmlLimits
import com.davils.kxml.document.fixture.onWorker
import com.davils.kxml.document.fixture.valueOf
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val NESTING: Int = XmlLimits.HARD_QUERY_NESTING - 1
private const val DOCUMENT: String = "<a/>"

private fun nested(open: String, inner: String, close: String): String =
    open.repeat(NESTING) + inner + close.repeat(NESTING)

private suspend fun evaluated(expression: String): XPathValue =
    onWorker { valueOf(expression, DOCUMENT, limits = XmlLimits.Relaxed) }

class XPathDepthTest : FunSpec({
    context("an expression at the deepest nesting, parsed and evaluated on a worker thread") {
        test("reads parentheses nested to the limit") {
            evaluated(nested(open = "(", inner = "1", close = ")")) shouldBe XPathValue.Number(1.0)
        }

        test("adds the operands of sums nested to the limit") {
            evaluated(nested(open = "(1 + ", inner = "1", close = ")")) shouldBe XPathValue.Number(NESTING + 1.0)
        }

        test("calls functions nested to the limit") {
            evaluated(nested(open = "string(", inner = "'x'", close = ")")) shouldBe XPathValue.Text("x")
        }

        test("filters through predicates nested to the limit") {
            val path = nested(open = "self::*[", inner = "true()", close = "]")

            evaluated("/a/$path = ''") shouldBe XPathValue.Truth(true)
        }
    }
})
