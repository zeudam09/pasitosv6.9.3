package com.pasitos.app

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Niveles de actividad segun los indices de pasos/dia de Tudor-Locke y Bassett (Sports Med 2004;
 * Med Sci Sports Exerc 2008). Se usa un valor representativo de cada rango como punto de partida.
 */
enum class Level(
    private val es: String, private val en: String,
    private val esDesc: String, private val enDesc: String,
    val baseline: Int
) {
    SEDENTARY("Sedentario", "Sedentary", "Casi todo el día sentado (menos de 5.000 pasos)", "Sitting most of the day (under 5,000 steps)", 3500),
    LOW("Poco activo", "Lightly active", "Me muevo en lo cotidiano (5.000 a 7.500 pasos)", "I move around in daily life (5,000 to 7,500 steps)", 6250),
    SOME("Algo activo", "Somewhat active", "Camino o hago algo de ejercicio (7.500 a 10.000 pasos)", "I walk or exercise a bit (7,500 to 10,000 steps)", 8750),
    ACTIVE("Activo", "Active", "Ejercicio frecuente (10.000 a 12.500 pasos)", "Frequent exercise (10,000 to 12,500 steps)", 11250),
    VERY("Muy activo", "Very active", "Más de 12.500 pasos", "Over 12,500 steps", 13000);

    val label: String get() = tr(es, en)
    val desc: String get() = tr(esDesc, enDesc)
}

data class PlanResult(
    val baseline: Int,
    val target: Int,
    val weeklyStep: Int,
    val weeks: Int,
    val firstGoal: Int,
    val km: Double,
    val kcal: Int,
    val minutes: Int
)

data class PlanInfo(val week: Int, val goal: Int, val target: Int, val baseline: Int, val step: Int)

/**
 * Meta final de pasos al dia segun la edad.
 * Paluch et al. (Lancet Public Health 2022): el riesgo de mortalidad deja de bajar hacia 6.000-8.000 pasos
 * si se tienen 60 anos o mas y hacia 8.000-10.000 si se es menor de 60. Protocolos con podometro usan
 * 7.500 para mayores de 65 o con enfermedades cronicas.
 */
fun targetFor(age: Int, condition: Boolean): Int = when {
    condition || age >= 65 -> 7500
    age >= 60 -> 8000
    else -> 10000
}

/**
 * Plan gradual:
 *  - punto de partida B: segun el nivel de actividad.
 *  - incremento semanal: 10% de B (ensayo con podometro en adultos mayores), minimo 250 pasos, redondeado a 50.
 *  - meta de la semana n = min(meta final, B + n * incremento).
 *  - distancia = pasos x longitud de paso (0,414 x estatura, promedio de 0,413 mujeres y 0,415 hombres).
 *  - energia = 0,75 kcal x kg x km caminado en llano.
 *  - tiempo = pasos / 100 pasos por minuto (ritmo moderado).
 */
fun makePlan(weightKg: Double, heightCm: Double, age: Int, level: Level, condition: Boolean): PlanResult {
    val b = level.baseline
    val t = max(targetFor(age, condition), b)
    val step = max(250, (b * 0.10 / 50.0).roundToInt() * 50)
    val weeks = if (t > b) ceil((t - b) / step.toDouble()).toInt() else 0
    val first = min(t, b + step)
    val stepLengthM = 0.414 * heightCm / 100.0
    val km = t * stepLengthM / 1000.0
    return PlanResult(b, t, step, weeks, first, km, (0.75 * weightKg * km).roundToInt(), t / 100)
}
