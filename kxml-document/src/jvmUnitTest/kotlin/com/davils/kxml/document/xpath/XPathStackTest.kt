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
import com.davils.kxml.document.fixture.valueOf
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.util.concurrent.FutureTask

private const val NESTING: Int = XmlLimits.HARD_QUERY_NESTING - 1
private const val STACK_BYTES: Long = 128L * 1024L

private fun onSmallStack(expression: String): XPathValue {
    val task = FutureTask { valueOf(expression, "<a/>", limits = XmlLimits.Relaxed) }
    Thread(null, task, "small stack", STACK_BYTES).start()
    return task.get()
}

class XPathStackTest : FunSpec({
    context("an expression at the deepest nesting on a thread with a small stack") {
        test("is evaluated when it nests through parentheses") {
            val sums = "(1 + ".repeat(NESTING) + "1" + ")".repeat(NESTING)

            onSmallStack(sums) shouldBe XPathValue.Number(NESTING + 1.0)
        }

        test("is evaluated when it nests through functions and predicates") {
            val counts = "count(/a[1 = ".repeat(NESTING / 2) + "1" + "])".repeat(NESTING / 2)

            onSmallStack(counts) shouldBe XPathValue.Number(1.0)
        }
    }
})
