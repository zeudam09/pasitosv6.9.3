package com.pasitos.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Idioma de la app (en / es). Es estado de Compose: al cambiarlo, toda la pantalla se redibuja. */
object Lang {
    var code by mutableStateOf("en")
        private set

    val locale: Locale get() = if (code == "es") Locale("es") else Locale.ENGLISH

    fun init(ctx: Context) {
        code = ctx.applicationContext.getSharedPreferences("pasitos", Context.MODE_PRIVATE)
            .getString("lang", "en") ?: "en"
    }

    fun set(ctx: Context, c: String) {
        ctx.applicationContext.getSharedPreferences("pasitos", Context.MODE_PRIVATE)
            .edit().putString("lang", c).apply()
        code = c
    }
}

/** Devuelve el texto en el idioma elegido. */
fun tr(es: String, en: String): String = if (Lang.code == "es") es else en

fun dayInitials(): String = tr("LMMJVSD", "MTWTFSS")
