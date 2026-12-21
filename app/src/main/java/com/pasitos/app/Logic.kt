package com.pasitos.app

import java.time.DayOfWeek
import java.time.LocalDate

fun Day.met() = steps >= goal || rest
fun byDate(days: List<Day>): Map<String, Day> = days.associateBy { it.date }

/** Días seguidos cumpliendo la meta (o con descanso). Si hoy aún no se cumple, no rompe la racha. */
fun currentStreak(days: List<Day>): Int {
    val m = byDate(days)
    val today = LocalDate.now()
    var d = if (m[today.toString()]?.met() == true) today else today.minusDays(1)
    var n = 0
    while (m[d.toString()]?.met() == true) { n++; d = d.minusDays(1) }
    return n
}

fun bestStreak(days: List<Day>): Int {
    var best = 0
    var run = 0
    var prev: LocalDate? = null
    days.filter { it.met() }.map { LocalDate.parse(it.date) }.sorted().forEach { d ->
        run = if (prev != null && prev!!.plusDays(1) == d) run + 1 else 1
        prev = d
        best = maxOf(best, run)
    }
    return best
}

/** Pasos de la semana (lunes a domingo) que contiene a [ref]. */
fun weekSteps(days: List<Day>, ref: LocalDate = LocalDate.now()): Int {
    val start = ref.with(DayOfWeek.MONDAY)
    val end = start.plusDays(6)
    return days.filter { val d = LocalDate.parse(it.date); !d.isBefore(start) && !d.isAfter(end) }
        .sumOf { it.steps }
}

/** Mejor semana anterior a la actual. */
fun bestWeekBefore(days: List<Day>): Int {
    val thisWeek = LocalDate.now().with(DayOfWeek.MONDAY)
    return days.map { LocalDate.parse(it.date).with(DayOfWeek.MONDAY) }
        .distinct().filter { it != thisWeek }
        .maxOfOrNull { weekSteps(days, it) } ?: 0
}

fun bestDayBefore(days: List<Day>): Int =
    days.filter { it.date != LocalDate.now().toString() }.maxOfOrNull { it.steps } ?: 0

/** Reto semanal: tu mejor día de la semana actual (por ejemplo, tu mejor viernes). */
fun weekdayBest(days: List<Day>, goal: Int): Int {
    val dow = LocalDate.now().dayOfWeek
    val today = LocalDate.now().toString()
    return days.filter { it.date != today && LocalDate.parse(it.date).dayOfWeek == dow }
        .maxOfOrNull { it.steps }?.coerceAtLeast(goal) ?: goal
}

/** Meta inteligente: sube 500 si cumpliste los 7 días anteriores, baja 500 si cumpliste 3 o menos. */
fun nextGoal(current: Int, m: Map<String, Day>): Int {
    if (m.size < 7) return current
    val hits = (1..7).count { m[LocalDate.now().minusDays(it.toLong()).toString()]?.met() == true }
    return when {
        hits == 7 -> minOf(current + 500, 20000)
        hits <= 3 -> maxOf(current - 500, 3000)
        else -> current
    }
}

data class Badge(val id: String, val name: String, val desc: String, val earned: Boolean, val glyph: String)

fun badges(days: List<Day>): List<Badge> {
    val m = byDate(days)
    val total = days.sumOf { it.steps }
    val streak = bestStreak(days)
    val perfect = days.map { LocalDate.parse(it.date).with(DayOfWeek.MONDAY) }.distinct().any { w ->
        (0..6).all { m[w.plusDays(it.toLong()).toString()]?.met() == true }
    }
    return listOf(
        Badge("first", tr("Primera meta", "First goal"), tr("Cumple tu meta una vez", "Reach your goal once"), days.any { it.met() }, "1"),
        Badge("streak7", tr("Racha de 7 días", "7-day streak"), tr("7 días seguidos", "7 days in a row"), streak >= 7, "7"),
        Badge("streak30", tr("Racha de 30 días", "30-day streak"), tr("30 días seguidos", "30 days in a row"), streak >= 30, "30"),
        Badge("perfect", tr("Semana perfecta", "Perfect week"), tr("Meta cumplida los 7 días", "Goal reached all 7 days"), perfect, "7/7"),
        Badge("k100", tr("100.000 pasos", "100,000 steps"), tr("Pasos totales", "Total steps"), total >= 100_000, "100K"),
        Badge("m1", tr("1 millón de pasos", "1 million steps"), tr("Pasos totales", "Total steps"), total >= 1_000_000, "1M"),
    )
}
