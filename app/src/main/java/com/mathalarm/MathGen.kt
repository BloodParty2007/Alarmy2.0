package com.mathalarm

import kotlin.random.Random

data class Problem(val text: String, val answer: Int, val options: List<Int>)

object MathGen {
    private fun r(a: Int, b: Int) = Random.nextInt(a, b + 1)

    /** Builds a problem with the right answer plus two believable wrong ones, shuffled. */
    private fun p(text: String, ans: Int, level: Int): Problem {
        val steps = if (level == 0) listOf(1, 2, 3) else listOf(1, 2, 10)
        val wrong = steps.flatMap { listOf(ans + it, ans - it) }
            .filter { it >= 0 && it != ans }
            .distinct().shuffled().take(2).toMutableList()
        var k = ans + 4
        while (wrong.size < 2) { if (k !in wrong) wrong.add(k); k++ }
        return Problem(text, ans, (wrong + ans).shuffled())
    }

    fun make(level: Int): Problem = when (level) {
        0 -> {
            val a = r(2, 9); val b = r(2, 9)
            if (Random.nextBoolean()) p("$a + $b", a + b, 0)
            else p("${maxOf(a, b)} − ${minOf(a, b)}", maxOf(a, b) - minOf(a, b), 0)
        }
        1 -> when (r(0, 2)) {
            0 -> { val a = r(10, 99); val b = r(10, 99); p("$a + $b", a + b, 1) }
            1 -> { val a = r(30, 99); val b = r(10, a - 1); p("$a − $b", a - b, 1) }
            else -> { val a = r(3, 9); val b = r(6, 12); p("$a × $b", a * b, 1) }
        }
        else -> when (r(0, 2)) {
            0 -> { val a = r(12, 19); val b = r(3, 9); val c = r(10, a * b - 1); p("$a × $b − $c", a * b - c, 2) }
            1 -> { val a = r(12, 19); val b = r(3, 9); val c = r(10, 60); p("$a × $b + $c", a * b + c, 2) }
            else -> { val a = r(10, 30); val b = r(10, 30); val c = r(2, 9); p("($a + $b) × $c", (a + b) * c, 2) }
        }
    }
}
