package com.pasitos.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Aceptacion de terminos y politica. Se guarda aparte para que "Borrar mis datos" no la pierda. */
object Terms {
    private const val FILE = "pasitos_terms"
    private const val KEY = "accepted_v1"

    fun isAccepted(c: Context): Boolean =
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun accept(c: Context) {
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply()
    }
}

@Composable
private fun Point(title: String, text: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, fontWeight = FontWeight.Bold)
        Muted(text)
    }
}

/** Pantalla de bienvenida que se ve una sola vez, antes de usar la app. */
@Composable
fun WelcomeScreen(onAccept: () -> Unit) {
    val ctx = LocalContext.current
    var checked by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }

    val page = Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding().navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 16.dp)

    if (reading) {
        Column(page) { PolicyScreen(onBack = { reading = false }, onWipe = {}, canWipe = false) }
        return
    }

    Column(page, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LangChoice("Español", Lang.code == "es", { Lang.set(ctx, "es") }, Modifier.weight(1f))
            LangChoice("English", Lang.code != "es", { Lang.set(ctx, "en") }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(28.dp))
        Logo(96.dp)
        Spacer(Modifier.height(18.dp))
        Text(tr("Bienvenido a Pasitos", "Welcome to Pasitos"), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Muted(tr("Cuenta tus pasos y camina un poco más cada día.", "Count your steps and walk a little more each day."),
            Modifier.fillMaxWidth(), TextAlign.Center)
        Spacer(Modifier.height(22.dp))

        Block {
            Point(tr("Tus datos se quedan en tu teléfono", "Your data stays on your phone"),
                tr("Sin cuenta ni registro. Nunca vendemos tus datos.", "No account or sign-up. We never sell your data."))
            Point(tr("Anuncios en la versión gratis", "Ads in the free version"),
                tr("Usamos Google AdMob. Con Premium no hay anuncios.", "We use Google AdMob. Premium removes ads."))
            Point(tr("No es una app médica", "Not a medical app"),
                tr("Es una guía general de bienestar. Ante dudas, consulta a un profesional.", "It is a general wellness guide. If in doubt, talk to a professional."))
        }

        Row(Modifier.fillMaxWidth().clickable { checked = !checked; hint = false }, verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { checked = it; hint = false })
            Text(tr("Tengo 18 años o más y acepto los Términos de uso y la Política de privacidad.",
                "I am 18 or older and I accept the Terms of use and the Privacy policy."), Modifier.weight(1f))
        }
        TextButton(onClick = { reading = true }) { Text(tr("Leer términos y política", "Read terms and policy")) }
        if (hint) {
            Text(tr("Marca la casilla para continuar.", "Tick the box to continue."),
                color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
        }
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = { if (checked) onAccept() else hint = true },
            modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black)
        ) { Text(tr("Aceptar y continuar", "Accept and continue"), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(10.dp))
        Muted(PolicyInfo.DEVELOPER, Modifier.fillMaxWidth(), TextAlign.Center)
    }
}
