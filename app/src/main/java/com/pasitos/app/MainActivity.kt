package com.pasitos.app

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainVm(app: Application) : AndroidViewModel(app) {
    private val repo = Repo(app)
    val days = repo.days

    var restLeft by mutableIntStateOf(repo.restLeft())
        private set
    var tracking by mutableStateOf(repo.tracking)
        private set
    var noticeFail by mutableStateOf(false)
        private set
    var plan by mutableStateOf<PlanInfo?>(repo.planInfo())
        private set
    var diag by mutableStateOf(repo.diagnostic())
        private set
    var altMode by mutableStateOf(repo.altMode)
        private set
    var customGoal by mutableIntStateOf(repo.customGoal())
        private set

    fun setGoal(v: Int) {
        viewModelScope.launch {
            repo.setCustomGoal(v)
            customGoal = repo.customGoal()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            // 1) Se pinta todo con lo que ya hay guardado (instantaneo)
            withContext(Dispatchers.Default) { repo.ensureToday() }
            altMode = repo.altMode
            restLeft = repo.restLeft()
            tracking = repo.tracking
            plan = repo.planInfo()
            diag = repo.diagnostic()
            // 2) El conteo arranca solo al entrar a la app (si hay permiso), salvo que el usuario lo haya detenido
            val autoStarted = withContext(Dispatchers.Default) {
                !repo.tracking && !repo.userStopped && repo.hasPermission() && repo.start()
            }
            tracking = repo.tracking
            altMode = repo.altMode
            repo.resumeService()
            // 3) Lo lento (leer el sensor) va aparte y sin hacer esperar a la pantalla
            withContext(Dispatchers.Default) {
                if (autoStarted) repo.primeBaseline()
                repo.sync()
            }
            diag = repo.diagnostic()
        }
    }

    fun toggleTracking() {
        if (repo.tracking) {
            repo.stop()
            tracking = false
            noticeFail = false
        } else {
            tracking = true      // respuesta inmediata: el boton cambia al tocarlo
            noticeFail = false
            viewModelScope.launch {
                val ok = withContext(Dispatchers.Default) { repo.start() }
                if (ok) {
                    altMode = repo.altMode
                    withContext(Dispatchers.Default) { repo.primeBaseline() }
                } else {
                    tracking = false
                    noticeFail = true
                }
            }
        }
    }

    fun applyPlan(p: PlanResult) {
        viewModelScope.launch {
            repo.savePlan(p)
            plan = repo.planInfo()
        }
    }

    fun refreshDiag() {
        diag = repo.diagnostic()
    }

    fun changeAltMode(on: Boolean) {
        repo.setAltMode(on)
        altMode = on
        diag = repo.diagnostic()
    }

    fun clearPlan() {
        repo.clearPlan()
        plan = null
    }

    fun wipeData() {
        viewModelScope.launch {
            repo.wipeAll()
            repo.ensureToday()
            restLeft = repo.restLeft()
            tracking = repo.tracking
            plan = null
            customGoal = repo.customGoal()
            noticeFail = false
            altMode = repo.altMode
            diag = repo.diagnostic()
            refresh()
        }
    }

    fun useRest() {
        viewModelScope.launch {
            repo.useRest()
            restLeft = repo.restLeft()
        }
    }
}

class MainActivity : ComponentActivity() {
    private val vm: MainVm by viewModels()

    /** Lo que arranca la app: solo despues de aceptar los terminos. */
    private fun startServices() {
        scheduleSync(this)
        BillingManager.get(this).connect()
        // Los anuncios se inician despues de pintar la primera pantalla, para no frenar la app
        window.decorView.post { if (!BillingManager.cachedPremium(this)) Ads.start(this) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Lang.init(this)
        if (Terms.isAccepted(this)) startServices()
        setContent {
            PasitosTheme {
                var accepted by remember { mutableStateOf(Terms.isAccepted(this@MainActivity)) }
                if (accepted) App(vm) else WelcomeScreen(onAccept = {
                    Terms.accept(this@MainActivity)
                    accepted = true
                    startServices()
                    vm.refresh()
                })
            }
        }
    }

    override fun onStop() {
        DayStore.get(this).flush()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        if (Terms.isAccepted(this)) vm.refresh()
    }
}
