package com.pasitos.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Un dia de pasos. La fecha es ISO (yyyy-MM-dd) y la meta queda fija para ese dia. */
data class Day(
    val date: String,
    val steps: Int,
    val goal: Int,
    val rest: Boolean = false   // dia de descanso: protege la racha
)

/** Guarda todos los dias en el telefono (sin base de datos externa). */
class DayStore private constructor(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("pasitos_days", Context.MODE_PRIVATE)
    private val _days = MutableStateFlow(load())
    val days: StateFlow<List<Day>> = _days

    private fun load(): List<Day> {
        val raw = prefs.getString("days", null) ?: return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Day(o.getString("date"), o.getInt("steps"), o.getInt("goal"), o.optBoolean("rest", false))
        }.sortedByDescending { it.date }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var dirty = false
    private val writer = Runnable { flush() }

    private fun json(list: List<Day>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("date", it.date).put("steps", it.steps)
                    .put("goal", it.goal).put("rest", it.rest)
            )
        }
        return arr.toString()
    }

    /** Borra todos los dias guardados (boton "Borrar mis datos"). */
    @Synchronized
    fun clear() {
        handler.removeCallbacks(writer)
        dirty = false
        prefs.edit().clear().apply()
        _days.value = emptyList()
    }

    /**
     * Para el conteo de pasos: la pantalla se actualiza al instante, pero el guardado en disco se junta
     * (maximo cada 2 s) para no reescribir todo el historial en cada paso. Ahorra bateria y fluidez.
     */
    @Synchronized
    fun upsertLazy(day: Day) {
        _days.value = (_days.value.filter { it.date != day.date } + day).sortedByDescending { it.date }
        dirty = true
        handler.removeCallbacks(writer)
        handler.postDelayed(writer, 2000L)
    }

    /** Guarda ya lo pendiente (al cerrar la app, parar el servicio o terminar una sincronizacion). */
    @Synchronized
    fun flush() {
        handler.removeCallbacks(writer)
        if (!dirty) return
        dirty = false
        prefs.edit().putString("days", json(_days.value)).apply()
    }

    /** Historial como texto JSON (para la copia de seguridad que el usuario comparte donde quiera). */
    @Synchronized
    fun exportJson(): String = json(_days.value)

    /** Importa un historial exportado. Si ya hay un dia con esa fecha, se queda el que tenga mas pasos. Devuelve cuantos dias entraron, o -1 si el texto no es valido. */
    @Synchronized
    fun importJson(raw: String): Int {
        val arr = try { JSONArray(raw.trim()) } catch (e: Exception) { return -1 }
        val map = _days.value.associateBy { it.date }.toMutableMap()
        val dateRe = Regex("\\d{4}-\\d{2}-\\d{2}")
        var n = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val date = o.optString("date", "")
            val steps = o.optInt("steps", -1)
            val goal = o.optInt("goal", -1)
            if (!dateRe.matches(date) || steps !in 0..200000 || goal !in 0..200000) continue
            val d = Day(date, steps, goal, o.optBoolean("rest", false))
            val cur = map[date]
            if (cur == null || d.steps > cur.steps) { map[date] = d; n++ }
        }
        if (n > 0) {
            val list = map.values.sortedByDescending { it.date }
            handler.removeCallbacks(writer)
            dirty = false
            prefs.edit().putString("days", json(list)).apply()
            _days.value = list
        }
        return n
    }

    fun get(date: String): Day? = _days.value.firstOrNull { it.date == date }

    @Synchronized
    fun upsert(day: Day) {
        val list = (_days.value.filter { it.date != day.date } + day).sortedByDescending { it.date }
        handler.removeCallbacks(writer)
        dirty = false
        prefs.edit().putString("days", json(list)).apply()
        _days.value = list
    }

    companion object {
        @Volatile private var inst: DayStore? = null
        fun get(c: Context): DayStore = inst ?: synchronized(this) {
            inst ?: DayStore(c.applicationContext).also { inst = it }
        }
    }
}
