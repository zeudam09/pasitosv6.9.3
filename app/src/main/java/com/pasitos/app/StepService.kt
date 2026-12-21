package com.pasitos.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlin.math.sqrt

/**
 * Detector de pasos con el acelerometro, para telefonos donde el contador por hardware no cuenta.
 * Busca picos de aceleracion al caminar y exige varios pasos seguidos para evitar falsos positivos.
 */
class AccelStepDetector {
    private var base = 9.81f
    private var smooth = 0f
    private var prev = 0f
    private var lastStep = 0L
    private var streak = 0

    /** Devuelve cuantos pasos sumar con esta muestra. */
    fun feed(x: Float, y: Float, z: Float, tMs: Long): Int {
        val mag = sqrt(x * x + y * y + z * z)
        base = 0.98f * base + 0.02f * mag
        smooth = 0.7f * smooth + 0.3f * (mag - base)
        var add = 0
        if (prev <= THRESH && smooth > THRESH) {
            val dt = tMs - lastStep
            if (dt in MIN_MS..MAX_MS) {
                streak++
                add = when {
                    streak == 4 -> 4
                    streak > 4 -> 1
                    else -> 0
                }
            } else if (dt > MAX_MS) {
                streak = 1
            }
            if (dt >= MIN_MS) lastStep = tMs
        }
        prev = smooth
        return add
    }

    companion object {
        const val THRESH = 1.2f
        const val MIN_MS = 280L
        const val MAX_MS = 1200L
    }
}

/**
 * Servicio que escucha el sensor mientras el conteo esta activo y sigue con la app cerrada.
 * Modo normal: TYPE_STEP_COUNTER (o TYPE_STEP_DETECTOR si no hay contador).
 * Modo alternativo: acelerometro.
 */
class StepService : Service(), SensorEventListener {
    private lateinit var repo: Repo
    private lateinit var sm: SensorManager
    private val accel = AccelStepDetector()
    private var wl: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastNotify = 0L

    /** Renueva el wake lock mientras el servicio vive; si el sistema mata el servicio, el lock caduca solo. */
    private val renewLock = object : Runnable {
        override fun run() {
            wl?.acquire(LOCK_MS)
            handler.postDelayed(this, LOCK_MS - 60_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Lang.init(applicationContext)
        repo = Repo(applicationContext)
        sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CH, tr("Conteo de pasos", "Step counting"), NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = notification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTI, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
        } else {
            startForeground(NOTI, n)
        }
        if (!repo.tracking || !repo.hasPermission()) {
            stopSelf()
            return START_NOT_STICKY
        }
        sm.unregisterListener(this)
        releaseLock()
        val counter = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        val detector = sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (repo.altMode && acc != null) {
            sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_GAME)
            wl = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pasitos:steps")
                .also { it.setReferenceCounted(false) }
            renewLock.run()
        } else {
            when {
                counter != null -> sm.registerListener(this, counter, SensorManager.SENSOR_DELAY_UI, 0)
                detector != null -> sm.registerListener(this, detector, SensorManager.SENSOR_DELAY_UI, 0)
            }
        }
        return START_STICKY
    }

    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                repo.noteEvent("counter")
                repo.applyCounter(e.values[0].toLong())
            }
            Sensor.TYPE_STEP_DETECTOR -> {
                repo.noteEvent("detector")
                repo.addSteps(1)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val n = accel.feed(e.values[0], e.values[1], e.values[2], e.timestamp / 1_000_000L)
                if (n <= 0) return
                repo.noteEvent("accel", n)
                repo.addSteps(n)
            }
        }
        // Actualiza la notificacion como maximo cada 5 s (no en cada paso)
        val t = SystemClock.elapsedRealtime()
        if (t - lastNotify >= 5_000L) {
            lastNotify = t
            getSystemService(NotificationManager::class.java).notify(NOTI, notification())
        }
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    private fun releaseLock() {
        handler.removeCallbacks(renewLock)
        wl?.let { if (it.isHeld) it.release() }
        wl = null
    }

    override fun onDestroy() {
        sm.unregisterListener(this)
        DayStore.get(applicationContext).flush()
        releaseLock()
        super.onDestroy()
    }

    override fun onBind(i: Intent?): IBinder? = null

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CH)
            .setSmallIcon(R.drawable.ic_stat_steps)
            .setOnlyAlertOnce(true)
            .setContentTitle(tr("Contando tus pasos", "Counting your steps"))
            .setContentText(tr("Hoy: ${fmt(repo.todaySteps())} pasos", "Today: ${fmt(repo.todaySteps())} steps"))
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CH = "steps"
        private const val NOTI = 1
        private const val LOCK_MS = 10 * 60_000L

        fun start(c: Context) {
            ContextCompat.startForegroundService(c, Intent(c, StepService::class.java))
        }

        fun stop(c: Context) {
            c.stopService(Intent(c, StepService::class.java))
        }
    }
}
