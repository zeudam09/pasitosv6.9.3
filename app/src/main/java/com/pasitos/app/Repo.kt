package com.pasitos.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.math.min
import java.time.YearMonth
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

private val lock = Any()

/** Lee una vez el contador de pasos del telefono (acumulado desde el ultimo reinicio). */
suspend fun readStepCounter(ctx: Context): Long? {
    val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return null
    return withTimeoutOrNull(1500L) {
        suspendCancellableCoroutine<Long> { cont ->
            val l = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    sm.unregisterListener(this)
                    if (cont.isActive) cont.resume(e.values[0].toLong())
                }
                override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            }
            sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            cont.invokeOnCancellation { sm.unregisterListener(l) }
        }
    }
}

class Repo(private val ctx: Context) {
    private val store = DayStore.get(ctx)
    private val prefs = ctx.getSharedPreferences("pasitos", Context.MODE_PRIVATE)
    val days: StateFlow<List<Day>> = store.days

    var goal: Int
        get() = prefs.getInt("goal", 8000)
        private set(v) { prefs.edit().putInt("goal", v).apply() }

    /** true cuando el usuario pulso "Iniciar conteo". */
    var tracking: Boolean
        get() = prefs.getBoolean("tracking", false)
        private set(v) { prefs.edit().putBoolean("tracking", v).apply() }

    /** true si el usuario pulso "Detener conteo": en ese caso no se reinicia solo. */
    val userStopped: Boolean get() = prefs.getBoolean("user_stopped", false)

    /** Modo alternativo: cuenta con el acelerometro en vez del contador por hardware. */
    val altMode: Boolean get() = prefs.getBoolean("alt_mode", false)

    fun setAltMode(on: Boolean) {
        prefs.edit().putBoolean("alt_mode", on).apply()
        resetDiag()
        if (tracking && hasPermission()) {
            StepService.stop(ctx)
            StepService.start(ctx)
        }
    }

    fun noteEvent(kind: String, n: Int = 1) {
        prefs.edit().putInt("ev_$kind", prefs.getInt("ev_$kind", 0) + n).apply()
    }

    private fun resetDiag() {
        prefs.edit().putInt("ev_counter", 0).putInt("ev_detector", 0).putInt("ev_accel", 0).apply()
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED

    /** Dias de descanso al mes: 2, o 4 con Premium. */
    private fun restQuota(): Int = if (BillingManager.cachedPremium(ctx)) 4 else 2

    /** Dias de descanso que quedan este mes. */
    fun restLeft(): Int {
        val month = YearMonth.now().toString()
        if (prefs.getString("rest_month", null) != month)
            prefs.edit().putString("rest_month", month).putInt("rest_used", 0).apply()
        return (restQuota() - prefs.getInt("rest_used", 0)).coerceAtLeast(0)
    }

    /** Meta propia (Premium): 0 = automatica. */
    fun customGoal(): Int = prefs.getInt("custom_goal", 0)

    fun setCustomGoal(v: Int) {
        synchronized(lock) {
            prefs.edit().putInt("custom_goal", v.coerceAtLeast(0)).apply()
            goal = when {
                v > 0 -> v
                hasPlan() -> planGoal()
                else -> goal
            }
            val d = ensureToday()
            store.upsert(d.copy(goal = goal))
        }
    }

    fun todaySteps(): Int = store.get(LocalDate.now().toString())?.steps ?: 0

    /** Crea la fila de hoy si no existe y, al empezar el dia, ajusta la meta inteligente. */
    fun ensureToday(): Day = synchronized(lock) {
        val t = LocalDate.now().toString()
        store.get(t) ?: run {
            goal = when {
                customGoal() > 0 -> customGoal()
                hasPlan() -> { advancePlan(); planGoal() }
                else -> nextGoal(goal, byDate(store.days.value))
            }
            Day(t, 0, goal).also { store.upsert(it) }
        }
    }

    /** Suma a hoy los pasos nuevos desde la ultima lectura del contador. */
    fun applyCounter(now: Long) {
        synchronized(lock) {
            val last = prefs.getLong("last_counter", -1L)
            prefs.edit().putLong("last_counter", now).putLong("last_event", System.currentTimeMillis()).apply()
            val delta = when {
                last < 0 -> 0L          // primera lectura: solo guardamos la referencia
                now >= last -> now - last
                else -> now             // el telefono se reinicio y el contador volvio a empezar
            }
            val d = ensureToday()
            if (delta > 0) store.upsertLazy(d.copy(steps = d.steps + delta.toInt()))
        }
    }

    // ---------- Plan gradual (calculadora) ----------
    fun hasPlan(): Boolean = prefs.getBoolean("plan_on", false)

    private fun planGoal(): Int {
        val b = prefs.getInt("plan_b", 8000)
        val t = prefs.getInt("plan_t", 10000)
        val step = prefs.getInt("plan_step", 500)
        val w = prefs.getInt("plan_week", 1)
        return min(t, b + w * step)
    }

    fun planInfo(): PlanInfo? =
        if (!hasPlan()) null
        else PlanInfo(
            prefs.getInt("plan_week", 1), planGoal(), prefs.getInt("plan_t", 0),
            prefs.getInt("plan_b", 0), prefs.getInt("plan_step", 0)
        )

    /** Cada semana completa: si se cumplio la meta al menos 4 de 7 dias sube de nivel; si no, se repite. */
    private fun advancePlan() {
        var start = LocalDate.parse(prefs.getString("plan_week_start", null) ?: return)
        val today = LocalDate.now()
        var week = prefs.getInt("plan_week", 1)
        val m = byDate(store.days.value)
        while (!today.isBefore(start.plusDays(7))) {
            val s = start
            val hits = (0..6).count { m[s.plusDays(it.toLong()).toString()]?.met() == true }
            if (hits >= 4) week += 1
            start = start.plusDays(7)
        }
        prefs.edit().putInt("plan_week", week).putString("plan_week_start", start.toString()).apply()
    }

    fun savePlan(p: PlanResult) {
        synchronized(lock) {
            prefs.edit().putBoolean("plan_on", true).putInt("plan_b", p.baseline).putInt("plan_t", p.target)
                .putInt("plan_step", p.weeklyStep).putInt("plan_week", 1)
                .putString("plan_week_start", LocalDate.now().toString()).apply()
            goal = planGoal()
            val d = ensureToday()
            store.upsert(d.copy(goal = goal))
        }
    }

    fun clearPlan() {
        prefs.edit().putBoolean("plan_on", false).apply()
    }

    /** Lectura de respaldo (cada 15 min y al abrir la app) por si el servicio fue detenido. */
    suspend fun sync() {
        if (!tracking || altMode || !hasPermission()) return
        // Si el servicio acaba de recibir pasos, esta vivo y no hace falta leer otra vez
        if (System.currentTimeMillis() - prefs.getLong("last_event", 0L) < 20_000L) return
        val now = readStepCounter(ctx) ?: return
        applyCounter(now)
    }

    /** Boton "Iniciar conteo": guarda el punto de partida y arranca el servicio. */
    suspend fun start(): Boolean {
        if (!hasPermission()) return false
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val hasHw = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null ||
            sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null
        if (!hasHw) {
            // Telefono sin sensor de pasos: se usa el acelerometro si existe
            if (sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) == null) return false
            prefs.edit().putBoolean("alt_mode", true).apply()
        }
        synchronized(lock) {
            // sin punto de partida: si el sensor no responde ahora, el primer evento lo fijara
            prefs.edit().putLong("last_counter", -1L).apply()
            resetDiag()
            prefs.edit().putBoolean("user_stopped", false).apply()
            tracking = true
        }
        // El servicio arranca lo primero (es lo que el usuario espera); el resto se prepara despues
        StepService.start(ctx)
        ensureToday()
        return true
    }

    /** Fija el punto de partida en segundo plano, sin hacer esperar al usuario. */
    suspend fun primeBaseline() {
        if (altMode || prefs.getLong("last_counter", -1L) >= 0) return   // ya hay punto de partida
        val v = readStepCounter(ctx) ?: return
        synchronized(lock) {
            if (prefs.getLong("last_counter", -1L) < 0) prefs.edit().putLong("last_counter", v).apply()
        }
    }

    /** Respaldo para telefonos sin contador acumulado: el detector avisa de cada paso. */
    fun addSteps(n: Int) {
        synchronized(lock) {
            prefs.edit().putLong("last_event", System.currentTimeMillis()).apply()
            val d = ensureToday()
            store.upsertLazy(d.copy(steps = d.steps + n))
        }
    }

    fun diagnostic(): String {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        fun has(t: Int) = if (sm.getDefaultSensor(t) != null) tr("sí", "yes") else "NO"
        val ev = prefs.getLong("last_event", 0L)
        val ago = if (ev == 0L) tr("nunca", "never") else tr("hace ${(System.currentTimeMillis() - ev) / 1000} s", "${(System.currentTimeMillis() - ev) / 1000} s ago")
        return tr("Sensor contador de pasos", "Step counter sensor") + ": ${has(Sensor.TYPE_STEP_COUNTER)}\n" +
            tr("Sensor detector de pasos", "Step detector sensor") + ": ${has(Sensor.TYPE_STEP_DETECTOR)}\n" +
            tr("Acelerómetro", "Accelerometer") + ": ${has(Sensor.TYPE_ACCELEROMETER)}\n" +
            tr("Permiso de actividad física", "Activity recognition permission") + ": " +
                (if (hasPermission()) tr("concedido", "granted") else tr("FALTA", "MISSING")) + "\n" +
            tr("Conteo", "Counting") + ": " + (if (tracking) tr("activo", "active") else tr("detenido", "stopped")) +
                ", " + tr("modo", "mode") + " " + (if (altMode) tr("alternativo", "alternate") else "normal") + "\n" +
            tr("Valor del sensor contador", "Counter sensor value") + ": ${prefs.getLong("last_counter", -1L)}\n" +
            tr("Eventos del contador", "Counter events") + ": ${prefs.getInt("ev_counter", 0)}\n" +
            tr("Eventos del detector", "Detector events") + ": ${prefs.getInt("ev_detector", 0)}\n" +
            tr("Pasos por acelerómetro", "Accelerometer steps") + ": ${prefs.getInt("ev_accel", 0)}\n" +
            tr("Pasos de hoy", "Steps today") + ": ${todaySteps()}\n" +
            tr("Último evento", "Last event") + ": $ago"
    }

    /** Boton "Borrar mis datos": elimina historial, plan, metas y contadores guardados en el telefono. */
    fun wipeAll() {
        synchronized(lock) {
            StepService.stop(ctx)
            prefs.edit().clear().putString("lang", Lang.code).apply()
            ctx.getSharedPreferences("pasitos_premium", Context.MODE_PRIVATE).edit().clear().apply()
            store.clear()
        }
    }

    /** Boton "Detener conteo". */
    fun stop() {
        prefs.edit().putBoolean("user_stopped", true).apply()
        tracking = false
        StepService.stop(ctx)
    }

    fun resumeService() {
        if (tracking && hasPermission()) StepService.start(ctx)
    }

    suspend fun useRest() {
        if (restLeft() <= 0) return
        val d = ensureToday()
        if (d.met()) return
        store.upsert(d.copy(rest = true))
        prefs.edit().putInt("rest_used", prefs.getInt("rest_used", 0) + 1).apply()
    }
}

/** Lee el sensor cada ~15 minutos aunque la app este cerrada. */
class StepSyncWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        Repo(applicationContext).sync()
        DayStore.get(applicationContext).flush()
        return Result.success()
    }
}

fun scheduleSync(ctx: Context) {
    val req = PeriodicWorkRequestBuilder<StepSyncWorker>(15, TimeUnit.MINUTES).build()
    WorkManager.getInstance(ctx)
        .enqueueUniquePeriodicWork("steps", ExistingPeriodicWorkPolicy.KEEP, req)
}
