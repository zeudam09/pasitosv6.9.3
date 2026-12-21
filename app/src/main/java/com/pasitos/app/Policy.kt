package com.pasitos.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Datos del desarrollador que aparecen en la politica.
 * EDITA estos valores antes de publicar (y haz lo mismo en docs/privacy-policy.html).
 */
object PolicyInfo {
    const val DEVELOPER = "Studio ZA"
    const val CONTACT_EMAIL = "soporte.pasitos@gmail.com"
    const val UPDATED_ES = "20 de diciembre de 2026"
    const val UPDATED_EN = "December 20, 2026"
}

/** Un parrafo con titulo. */
@Composable
private fun PolicyBlock(title: String, vararg paragraphs: String) {
    Block {
        H2(title)
        paragraphs.forEach {
            Spacer(Modifier.height(6.dp))
            Text(it)
        }
    }
}

/** Declaraciones de politicas: privacidad, seguridad de los datos, permisos y aviso de salud. */
@Composable
fun PolicyScreen(onBack: () -> Unit, onWipe: () -> Unit, canWipe: Boolean = true) {
    BackHandler(onBack = onBack)
    var confirmWipe by remember { mutableStateOf(false) }
    var wiped by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    val ctx = LocalContext.current
    val act = ctx.findActivity()

    OutlinedButton(onClick = onBack) { Text(tr("← Volver", "← Back")) }
    Spacer(Modifier.height(12.dp))
    Title(tr("Declaraciones de políticas", "Policy declarations"))
    Muted(tr("Última actualización: ${PolicyInfo.UPDATED_ES}", "Last updated: ${PolicyInfo.UPDATED_EN}"))
    Spacer(Modifier.height(16.dp))

    // ---------- Terminos de uso ----------
    PolicyBlock(
        tr("Términos de uso", "Terms of use"),
        tr("Al usar Pasitos aceptas estos términos. Si no estás de acuerdo, no uses la app.",
            "By using Pasitos you accept these terms. If you do not agree, do not use the app."),
        tr("Uso: Pasitos es para uso personal y no comercial, y debes tener 18 años o más. No copies, modifiques ni intentes descompilar la app, ni la uses de forma ilegal o para dañar a otras personas.",
            "Use: Pasitos is for personal, non-commercial use and you must be 18 or older. Do not copy, modify or reverse-engineer the app, or use it unlawfully or to harm others."),
        tr("Salud: la app es una guía general de bienestar y no ofrece consejo médico. Ante cualquier duda sobre tu salud, consulta a un profesional.",
            "Health: the app is a general wellness guide and gives no medical advice. If you have any doubt about your health, talk to a professional."),
        tr("Premium: es una suscripción mensual con renovación automática que procesa Google Play. Puedes cancelarla cuando quieras en Google Play; al cancelar, conservas Premium hasta el final del período pagado. Los reembolsos se rigen por las políticas de Google Play.",
            "Premium: a monthly auto-renewing subscription handled by Google Play. You can cancel any time in Google Play; if you cancel, you keep Premium until the end of the paid period. Refunds are governed by Google Play's policies."),
        tr("Sin garantías: la app se ofrece tal cual. Los pasos y las calorías son aproximados y puede haber errores o interrupciones. En la máxima medida permitida por la ley, ${PolicyInfo.DEVELOPER} no se hace responsable de daños derivados del uso de la app.",
            "No warranties: the app is provided as is. Steps and calories are approximate and there may be errors or interruptions. To the maximum extent permitted by law, ${PolicyInfo.DEVELOPER} is not liable for damages arising from use of the app."),
        tr("Cambios: podemos actualizar la app y estos términos. La versión vigente aparece aquí, con su fecha. Si sigues usando la app después de un cambio, lo aceptas.",
            "Changes: we may update the app and these terms. The current version appears here, with its date. If you keep using the app after a change, you accept it."),
        tr("Contacto: ${PolicyInfo.CONTACT_EMAIL}", "Contact: ${PolicyInfo.CONTACT_EMAIL}")
    )

    // ---------- Seguridad de los datos (resumen estilo Google Play) ----------
    Block {
        H2(tr("Seguridad de los datos", "Data safety"))
        Spacer(Modifier.height(8.dp))
        Stat(tr("Pasos, plan y datos de salud", "Steps, plan and health data"), tr("Solo en tu teléfono", "Only on your phone"))
        Stat(tr("Se envían a anunciantes", "Sent to advertisers"), tr("Nunca", "Never"))
        Stat(tr("Cuenta o registro", "Account or sign-up"), tr("No hay", "None"))
        Stat(tr("Anuncios (versión gratuita)", "Ads (free version)"), tr("Sí, con Google AdMob", "Yes, via Google AdMob"))
        Stat(tr("Sin anuncios", "Without ads"), tr("Con Premium", "With Premium"))
        Stat(tr("Cifrado en tránsito", "Encrypted in transit"), tr("Sí (TLS)", "Yes (TLS)"))
        Stat(tr("Venta de datos", "Sale of data"), tr("Nunca", "Never"))
        Spacer(Modifier.height(8.dp))
        Muted(tr(
            "Lo que ves en Pasitos (pasos, metas, rachas, plan) se guarda y se procesa solo en este teléfono. La app usa internet únicamente para mostrar anuncios y gestionar la compra Premium.",
            "What you see in Pasitos (steps, goals, streaks, plan) is stored and processed only on this phone. The app uses the internet only to show ads and handle the Premium purchase."
        ))
    }

    PolicyBlock(
        tr("Anuncios y datos que recopila Google AdMob", "Ads and data collected by Google AdMob"),
        tr("En la versión gratuita se muestran anuncios de Google AdMob: un banner y, de vez en cuando, anuncios a pantalla completa (a veces de video) al terminar de usar la calculadora de comida. Para eso, el SDK de Google recopila y comparte de forma automática: dirección IP (que puede servir para estimar tu ubicación aproximada), interacciones con los anuncios y la app, información de diagnóstico (fallos, rendimiento) e identificadores del dispositivo, como el ID de publicidad de Android. Los usa para publicidad, analítica y prevención de fraude, y los envía cifrados (TLS).",
            "The free version shows Google AdMob ads: a banner and, now and then, full-screen ads (sometimes video) when you finish using the food calculator. For that, the Google SDK automatically collects and shares: IP address (which can be used to estimate your approximate location), interactions with ads and the app, diagnostic information (crashes, performance) and device identifiers such as the Android advertising ID. It uses them for advertising, analytics and fraud prevention, and sends them encrypted (TLS)."),
        tr("Pasitos NO envía a anunciantes tus pasos, tu plan, tu peso, estatura ni ningún dato de salud.",
            "Pasitos does NOT send your steps, plan, weight, height or any health data to advertisers."),
        tr("Consentimiento: donde la ley lo exige (por ejemplo, Espacio Económico Europeo y Reino Unido) verás un formulario para aceptar o rechazar los anuncios personalizados, y podrás cambiar tu decisión después.",
            "Consent: where the law requires it (for example the European Economic Area and the UK) you will see a form to accept or reject personalized ads, and you can change your choice later."),
        tr("Control: puedes restablecer o borrar tu ID de publicidad en Ajustes de Android (Google, Anuncios). Más información: policies.google.com/technologies/partner-sites",
            "Control: you can reset or delete your advertising ID in Android Settings (Google, Ads). More information: policies.google.com/technologies/partner-sites"),
        tr("Los usuarios de Premium no ven anuncios y la app no inicia el SDK de anuncios.",
            "Premium users see no ads and the app does not start the ads SDK.")
    )

    if (Ads.privacyOptionsRequired(ctx)) {
        Block {
            H2(tr("Opciones de privacidad de anuncios", "Ad privacy options"))
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { act?.let { Ads.showPrivacyOptions(it) } }) {
                Text(tr("Cambiar mi consentimiento de anuncios", "Change my ad consent"))
            }
        }
    }

    // ---------- Politica de privacidad ----------
    PolicyBlock(
        tr("Política de privacidad", "Privacy policy"),
        tr("Pasitos es una app de conteo de pasos creada por ${PolicyInfo.DEVELOPER}. No vendemos tus datos y no pedimos que crees una cuenta.",
            "Pasitos is a step-counting app made by ${PolicyInfo.DEVELOPER}. We do not sell your data and we do not ask you to create an account."),
        tr("Qué guarda la app, solo en tu teléfono: los pasos de cada día, la meta de cada día, los días de descanso usados, tu plan gradual (punto de partida, meta final y aumento semanal), el idioma elegido, si tienes Premium activo y contadores técnicos del diagnóstico.",
            "What the app keeps, only on your phone: your steps for each day, each day's goal, rest days used, your gradual plan (starting point, final goal and weekly increase), the chosen language, whether Premium is active and technical diagnostic counters."),
        tr("Peso, estatura, edad y la casilla de condición de salud de la pantalla Plan se usan únicamente para calcular el plan en ese momento. No se guardan ni se envían.",
            "The weight, height, age and health-condition box on the Plan screen are used only to calculate your plan at that moment. They are not stored or sent anywhere."),
        tr("Compra Premium: la procesa Google Play. Pasitos no recibe ni guarda tus datos de pago; solo sabe si la compra existe.",
            "Premium purchase: handled by Google Play. Pasitos does not receive or store your payment details; it only learns whether the purchase exists."),
        tr("Pasitos no tiene servidores propios ni cuentas de usuario.", "Pasitos has no servers of its own and no user accounts."),
        tr("Retención y eliminación: tus datos de la app se conservan en tu teléfono hasta que los borres. Puedes borrarlos con el botón de abajo, desde Ajustes de Android (Almacenamiento, Borrar datos) o desinstalando la app. No tenemos copia, así que no podemos recuperarlos ni borrarlos por ti. Los datos que Google AdMob o Google Play tratan se rigen por las políticas de Google.",
            "Retention and deletion: your app data stays on your phone until you delete it. You can delete it with the button below, from Android Settings (Storage, Clear data) or by uninstalling the app. We hold no copy, so we cannot recover or delete it for you. Data handled by Google AdMob or Google Play is governed by Google's policies."),
        tr("Copia de seguridad: si exportas tu historial, el texto se comparte con la app que tú elijas y queda bajo tu control; Pasitos no lo recibe.",
            "Backup: if you export your history, the text is shared with the app you choose and stays under your control; Pasitos does not receive it."),
        tr("Menores: Pasitos está pensada para personas adultas (18 años o más) y no está dirigida a menores.",
            "Children: Pasitos is meant for adults (18 or older) and is not directed at children."),
        tr("Cambios: si esta política cambia, verás la nueva versión aquí, en la app, con su fecha de actualización.",
            "Changes: if this policy changes, you will see the new version here in the app, with its update date.")
    )

    // ---------- Permisos ----------
    PolicyBlock(
        tr("Permisos que usa la app", "Permissions the app uses"),
        tr("Actividad física (ACTIVITY_RECOGNITION): leer el sensor de pasos de tu teléfono para contar tus pasos.",
            "Physical activity (ACTIVITY_RECOGNITION): read your phone's step sensor to count your steps."),
        tr("Servicio en primer plano de salud (FOREGROUND_SERVICE_HEALTH): seguir contando con la app cerrada. Verás una notificación mientras el conteo esté activo. El conteo empieza solo al abrir la app; puedes detenerlo con el botón «Detener conteo».",
            "Health foreground service (FOREGROUND_SERVICE_HEALTH): keep counting while the app is closed. You will see a notification while counting is active. Counting starts by itself when you open the app; you can stop it with the \"Stop counting\" button."),
        tr("Notificaciones (POST_NOTIFICATIONS): mostrar esa notificación con tus pasos de hoy.",
            "Notifications (POST_NOTIFICATIONS): show that notification with today's steps."),
        tr("Internet y estado de red (INTERNET, ACCESS_NETWORK_STATE): mostrar anuncios y comprobar la compra Premium.",
            "Internet and network state (INTERNET, ACCESS_NETWORK_STATE): show ads and check the Premium purchase."),
        tr("ID de publicidad (AD_ID): lo usa Google AdMob para anuncios en la versión gratuita.",
            "Advertising ID (AD_ID): used by Google AdMob for ads in the free version."),
        tr("Mantener el teléfono despierto (WAKE_LOCK): solo en el modo opcional del acelerómetro, para no perder pasos con la pantalla apagada.",
            "Keep the phone awake (WAKE_LOCK): only in the optional accelerometer mode, so steps aren't missed with the screen off.")
    )

    // ---------- Aviso de salud ----------
    PolicyBlock(
        tr("Aviso de salud", "Health notice"),
        tr("Pasitos es una guía general de bienestar y no es un dispositivo ni un servicio médico. No diagnostica, trata ni previene enfermedades. El conteo de pasos y las calorías son aproximados. Si tienes una condición de salud o dudas, consulta a un profesional antes de aumentar tu actividad o cambiar tu alimentación.",
            "Pasitos is a general wellness guide and is not a medical device or service. It does not diagnose, treat or prevent any disease. Step counts and calories are approximate. If you have a health condition or doubts, talk to a professional before increasing your activity or changing your diet.")
    )

    // ---------- Descargo de responsabilidad ----------
    PolicyBlock(
        tr("Descargo de responsabilidad (nutrición y plan)", "Disclaimer (nutrition and plan)"),
        tr("Los consejos de nutrición, la calculadora de alimentos, el plan Premium, las listas de alimentos, los menús, las cantidades, las calorías y las referencias científicas son solo para fines educativos e informativos.",
            "The nutrition tips, the food calculator, the Premium plan, food lists, menus, amounts, calories and scientific references are for educational and informational purposes only."),
        tr("No constituyen consejo médico, nutricional ni dietético, ni sustituyen a un médico, dietista o nutricionista. No se crea ninguna relación profesional.",
            "They are not medical, nutritional or dietary advice, nor a substitute for a doctor or dietitian. No professional relationship is created."),
        tr("Los valores nutricionales son aproximados y pueden variar según el producto y la preparación. Revisa siempre las etiquetas, en especial si tienes alergias o intolerancias.",
            "Nutritional values are approximate and may vary by product and preparation. Always check labels, especially if you have allergies or intolerances."),
        tr("Usas la app bajo tu propia responsabilidad. En la máxima medida permitida por la ley, ${PolicyInfo.DEVELOPER} no se hace responsable de lesiones, daños a la salud ni pérdidas derivadas del uso del contenido. Esto no limita derechos que la ley te reconozca como consumidor.",
            "You use the app at your own responsibility. To the maximum extent permitted by law, ${PolicyInfo.DEVELOPER} is not liable for injuries, harm to health or losses arising from use of the content. This does not limit any rights the law gives you as a consumer."),
        tr("Premium es una suscripción mensual con renovación automática; se cancela en Google Play y los reembolsos se rigen por sus políticas.",
            "Premium is a monthly auto-renewing subscription; you cancel it in Google Play and refunds follow its policies.")
    )

    // ---------- Contacto ----------
    Block {
        H2(tr("Contacto", "Contact"))
        Spacer(Modifier.height(6.dp))
        Text(PolicyInfo.CONTACT_EMAIL)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            runCatching { uri.openUri("mailto:${PolicyInfo.CONTACT_EMAIL}") }
        }) { Text(tr("Escribir un correo", "Send an email")) }
    }

    // ---------- Borrar datos ----------
    if (canWipe) Block {
        H2(tr("Tus datos", "Your data"))
        Spacer(Modifier.height(6.dp))
        Muted(tr("Borra del teléfono todo el historial, rachas, plan y ajustes de Pasitos (tu compra Premium no se pierde: la guarda Google Play). No se puede deshacer.",
            "Erase all Pasitos history, streaks, plan and settings from this phone (your Premium purchase is not lost: Google Play keeps it). This cannot be undone."))
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { confirmWipe = true }) { Text(tr("Borrar mis datos", "Delete my data")) }
        if (wiped) {
            Spacer(Modifier.height(8.dp))
            Text(tr("Listo: tus datos se borraron.", "Done: your data was deleted."), fontWeight = FontWeight.Bold)
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text(tr("¿Borrar todos tus datos?", "Delete all your data?"), fontSize = 20.sp) },
            text = { Text(tr("Se perderán tu historial, tu racha y tu plan. No se puede deshacer.",
                "You will lose your history, streak and plan. This cannot be undone.")) },
            confirmButton = {
                TextButton(onClick = { confirmWipe = false; onWipe(); wiped = true }) {
                    Text(tr("Borrar", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text(tr("Cancelar", "Cancel")) }
            }
        )
    }
}
