package com.pasitos.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as DayStyle
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private fun pp(c: Context) = c.applicationContext.getSharedPreferences("pasitos_premium", Context.MODE_PRIVATE)

/** Color de acento de la app. Solo se puede cambiar con Premium; sin Premium siempre es el de siempre. */
object Accent {
    val options = listOf(
        Color(0xFFD6FF3D), Color(0xFF7DF9C4), Color(0xFF8EDBFF), Color(0xFFFFA8D6), Color(0xFFFFC86B)
    )
    var color by mutableStateOf(options[0])
        private set
    var index by mutableIntStateOf(0)
        private set

    fun load(c: Context, premium: Boolean) {
        val i = if (premium) pp(c).getInt("accent", 0).coerceIn(0, options.lastIndex) else 0
        index = i
        color = options[i]
    }

    fun pick(c: Context, i: Int) {
        pp(c).edit().putInt("accent", i).apply()
        index = i
        color = options[i]
    }
}

private class Perk(val es: String, val en: String, val dEs: String, val dEn: String)

private val PERKS = listOf(
    Perk("Sin anuncios", "No ads", "Ni banners ni pantallas completas", "No banners or full-screen ads"),
    Perk("Tu meta, tu decisión", "Your goal, your call", "Elige cuántos pasos al día", "Pick how many steps a day"),
    Perk("Plan a tu medida", "A plan that fits you", "Tu ritmo y tu meta final", "Your pace and your final goal"),
    Perk("Menú interactivo", "Interactive menu", "3 estilos y 7 días", "3 styles and 7 days"),
    Perk("Lista de compras", "Shopping list", "Con casillas para marcar", "With checkboxes"),
    Perk("Reto de 4 semanas", "4-week challenge", "Hábitos paso a paso", "Habits step by step"),
    Perk("Estadísticas", "Stats", "Tu semana contra la anterior", "Your week vs the last one"),
    Perk("4 días de descanso", "4 rest days", "Para proteger tu racha", "To protect your streak"),
    Perk("Tu color", "Your color", "Elige el color de la app", "Pick the app color"),
)

private fun starPath(c: Offset, r: Float): Path = Path().apply {
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else r * 0.45f
        val a = (-90.0 + i * 36.0) * PI / 180.0
        val x = c.x + (rad * cos(a)).toFloat()
        val y = c.y + (rad * sin(a)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Pestaña Premium: si no lo tienes, ves la presentacion animada; si lo tienes, tu panel de personalizacion. */
@Composable
fun PremiumTab(
    days: List<Day>, goal: Int, customGoal: Int, plan: PlanInfo?,
    onGoal: (Int) -> Unit, onApplyPlan: (PlanResult) -> Unit
) {
    val ctx = LocalContext.current
    val billing = remember { BillingManager.get(ctx) }
    val premium by billing.premium.collectAsState()
    val price by billing.price.collectAsState()
    var taps by remember { mutableIntStateOf(0) }
    // Solo en versiones de prueba (debug): tocar 7 veces la estrella o el titulo activa o desactiva Premium.
    val secret: () -> Unit = {
        if (BuildConfig.DEBUG) {
            taps++
            if (taps >= 7) {
                taps = 0
                billing.debugTogglePremium()
                Toast.makeText(ctx, "Premium (prueba): " + if (billing.premium.value) "ON" else "OFF", Toast.LENGTH_SHORT).show()
            }
        }
    }
    var showPolicy by remember { mutableStateOf(false) }
    if (showPolicy) {
        PolicyScreen(onBack = { showPolicy = false }, onWipe = {}, canWipe = false)
        return
    }
    if (!premium) {
        PaywallScreen(price, { ctx.findActivity()?.let { billing.buy(it) } }, { billing.refresh() }, secret) { showPolicy = true }
    } else {
        PremiumHub(days, goal, customGoal, plan, onGoal, onApplyPlan, secret)
    }
}

// ============================ PRESENTACION ANIMADA ============================

@Composable
private fun PaywallScreen(price: String?, onBuy: () -> Unit, onRestore: () -> Unit, onSecret: () -> Unit, onPolicy: () -> Unit) {
    var appear by remember { mutableStateOf(false) }
    var shown by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        appear = true
        for (i in 1..PERKS.size) {
            delay(110)
            shown = i
        }
    }
    val inf = rememberInfiniteTransition(label = "paywall")
    val pulse by inf.animateFloat(
        0.94f, 1.06f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse"
    )
    val spin by inf.animateFloat(
        0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "spin"
    )
    val beat by inf.animateFloat(
        1f, 1.035f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "beat"
    )
    val accent = Lime

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(170.dp).clickable(onClick = onSecret), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center
                val r = size.minDimension / 2f
                rotate(spin, c) {
                    for (k in 0 until 12) {
                        val a = k * 30.0 * PI / 180.0
                        drawLine(
                            accent.copy(alpha = 0.6f),
                            Offset(c.x + (r * 0.72 * cos(a)).toFloat(), c.y + (r * 0.72 * sin(a)).toFloat()),
                            Offset(c.x + (r * 0.96 * cos(a)).toFloat(), c.y + (r * 0.96 * sin(a)).toFloat()),
                            4.dp.toPx(), StrokeCap.Round
                        )
                    }
                }
                drawPath(starPath(c, r * 0.6f * pulse), accent)
            }
        }
        AnimatedVisibility(appear, enter = fadeIn(tween(600)) + scaleIn(tween(600), initialScale = 0.7f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Pasitos Premium", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Muted(tr("Todo desbloqueado. Cancela cuando quieras.", "Everything unlocked. Cancel any time."),
                    Modifier.fillMaxWidth(), TextAlign.Center)
            }
        }
        Spacer(Modifier.height(16.dp))

        AnimatedVisibility(appear, enter = fadeIn(tween(900)) + slideInVertically(tween(700)) { it / 2 }) {
            Block {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Muted(tr("Por solo", "For only"))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(price ?: "...", fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
                        Text(tr(" / mes", " / month"), fontSize = 18.sp, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Muted(tr("Suscripción mensual. Cancela cuando quieras.", "Monthly subscription. Cancel any time."),
                        Modifier.fillMaxWidth(), TextAlign.Center)
                }
            }
        }

        Block {
            H2(tr("Con Premium tienes", "With Premium you get"))
            Spacer(Modifier.height(4.dp))
            PERKS.forEachIndexed { i, p ->
                AnimatedVisibility(shown > i, enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 2 }) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(Lime), contentAlignment = Alignment.Center) {
                            Text("✓", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(tr(p.es, p.en), fontWeight = FontWeight.Bold)
                            Muted(tr(p.dEs, p.dEn))
                        }
                    }
                }
            }
        }

        Button(
            onClick = onBuy, enabled = price != null,
            modifier = Modifier.fillMaxWidth().height(58.dp).scale(if (price != null) beat else 1f),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black)
        ) {
            Text(
                if (price != null) tr("Suscribirme", "Subscribe") + "  ·  " + price + tr("/mes", "/mo")
                else tr("Cargando precio...", "Loading price..."),
                fontSize = 17.sp, fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onRestore) { Text(tr("Restaurar compra", "Restore purchase")) }
        Muted(tr("Se renueva cada mes hasta que canceles en Google Play (Pagos y suscripciones). El pago lo procesa Google Play; Pasitos no ve tus datos de pago.",
            "Renews every month until you cancel in Google Play (Payments and subscriptions). Payment is processed by Google Play; Pasitos never sees your payment details."),
            Modifier.fillMaxWidth(), TextAlign.Center)
        TextButton(onClick = onPolicy) { Text(tr("Términos de uso y política de privacidad", "Terms of use and privacy policy")) }
    }
}

// ============================ PANEL PREMIUM ============================

@Composable
private fun PremiumHub(
    days: List<Day>, goal: Int, customGoal: Int, plan: PlanInfo?,
    onGoal: (Int) -> Unit, onApplyPlan: (PlanResult) -> Unit, onSecret: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Premium", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.clickable(onClick = onSecret))
        Spacer(Modifier.width(10.dp))
        Text(
            "★ " + tr("Activo", "Active"), color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(Lime).padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
    Muted(tr("Personaliza tu app y tus planes.", "Customize your app and your plans."))
    Spacer(Modifier.height(14.dp))

    StatsCard(days)
    GoalCard(goal, customGoal, onGoal)
    PlanCard(plan, customGoal, onGoal, onApplyPlan)
    ColorsCard()
    MenuCard()
    ShoppingCard()
    ChallengeCard()
    Collapsible(tr("Caminatas largas", "Long walks")) {
        Text(tr("• Más de 60 a 90 minutos: lleva agua y algo fácil de comer.", "• Over 60 to 90 minutes: bring water and something easy to eat."))
        Spacer(Modifier.height(4.dp))
        Text(tr("• Con calor, bebe a sorbos y descansa a la sombra.", "• In heat, sip regularly and rest in the shade."))
        Spacer(Modifier.height(4.dp))
        Text(tr("• Mareo o malestar fuerte: detente y pide ayuda si no mejora.", "• Dizziness or strong discomfort: stop and get help if it doesn't improve."))
    }
    val ctx = LocalContext.current
    TextButton(onClick = {
        runCatching {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(BillingManager.get(ctx).manageUrl())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }) { Text(tr("Administrar suscripción", "Manage subscription")) }
    DisclaimerCard()
}

@Composable
private fun PSlider(label: String, value: Int, unit: String, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = FontWeight.SemiBold)
        Text("${fmt(value)} $unit", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    }
    Slider(value = value.toFloat(), onValueChange = onChange, valueRange = range, steps = steps)
}

@Composable
private fun StatsCard(days: List<Day>) {
    val today = LocalDate.now()
    val m = days.associateBy { it.date }
    val last = (6 downTo 0).map { m[today.minusDays(it.toLong()).toString()]?.steps ?: 0 }
    val prev = (13 downTo 7).map { m[today.minusDays(it.toLong()).toString()]?.steps ?: 0 }
    val avgL = last.average().roundToInt()
    val avgP = prev.average().roundToInt()
    val diff = if (avgP > 0) ((avgL - avgP) * 100.0 / avgP).roundToInt() else null
    val best = max(1, last.max())
    val month = YearMonth.now().toString()
    val monthTotal = days.filter { it.date.startsWith(month) }.sumOf { it.steps }
    Block {
        H2(tr("Tu semana", "Your week"))
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().height(96.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom
        ) {
            last.forEach { v ->
                Box(
                    Modifier.weight(1f).fillMaxHeight((v.toFloat() / best).coerceIn(0.04f, 1f))
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (v == best) Orange else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (6 downTo 0).forEach { back ->
                val d = today.minusDays(back.toLong()).dayOfWeek.getDisplayName(DayStyle.NARROW, Lang.locale)
                Muted(d, Modifier.weight(1f), TextAlign.Center)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(tr("promedio", "average"), fmt(avgL), Modifier.weight(1f))
            StatTile(tr("mejor día", "best day"), fmt(last.max()), Modifier.weight(1f))
            StatTile(tr("vs semana pasada", "vs last week"),
                diff?.let { (if (it > 0) "+" else "") + "$it %" } ?: "-", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Muted(tr("Pasos este mes: ${fmt(monthTotal)}", "Steps this month: ${fmt(monthTotal)}"))
    }
}

@Composable
private fun GoalCard(goal: Int, customGoal: Int, onGoal: (Int) -> Unit) {
    val manual = customGoal > 0
    var v by remember(customGoal) {
        mutableFloatStateOf(if (customGoal > 0) customGoal.toFloat() else goal.toFloat().coerceIn(2000f, 30000f))
    }
    Block {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                H2(tr("Mi meta", "My goal"))
                Muted(if (manual) tr("Tú decides cuántos pasos", "You decide how many steps")
                else tr("Ahora es automática", "Currently automatic"))
            }
            Switch(checked = manual, onCheckedChange = { on -> onGoal(if (on) (v / 500).roundToInt() * 500 else 0) })
        }
        if (manual) {
            Spacer(Modifier.height(8.dp))
            Text(fmt((v / 500).roundToInt() * 500), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
            Slider(
                value = v, onValueChange = { v = it },
                onValueChangeFinished = { onGoal((v / 500).roundToInt() * 500) },
                valueRange = 2000f..30000f, steps = 55
            )
        }
    }
}

@Composable
private fun PlanCard(plan: PlanInfo?, customGoal: Int, onGoal: (Int) -> Unit, onApply: (PlanResult) -> Unit) {
    var b by remember { mutableFloatStateOf(plan?.baseline?.toFloat() ?: 6000f) }
    var t by remember { mutableFloatStateOf(plan?.target?.toFloat() ?: 10000f) }
    var w by remember { mutableFloatStateOf(plan?.step?.toFloat() ?: 500f) }
    val bi = (b / 250).roundToInt() * 250
    val ti = (t / 500).roundToInt() * 500
    val wi = max(50, (w / 50).roundToInt() * 50)
    val weeks = if (ti > bi) ceil((ti - bi) / wi.toDouble()).toInt() else 0
    Block {
        H2(tr("Mi plan", "My plan"))
        if (plan != null) Muted(tr("Plan activo: semana ${plan.week}, ${fmt(plan.goal)} pasos", "Active plan: week ${plan.week}, ${fmt(plan.goal)} steps"))
        Spacer(Modifier.height(6.dp))
        PSlider(tr("Empiezo en", "I start at"), bi, tr("pasos", "steps"), 2000f..15000f, 51) { b = it }
        PSlider(tr("Meta final", "Final goal"), ti, tr("pasos", "steps"), 4000f..20000f, 31) { t = it }
        PSlider(tr("Subo cada semana", "Weekly increase"), wi, tr("pasos", "steps"), 100f..1500f, 27) { w = it }
        Spacer(Modifier.height(6.dp))
        Text(
            if (weeks == 0) tr("Ya estás en tu meta.", "You are already at your goal.")
            else tr("Llegas a ${fmt(ti)} en unas $weeks semanas.", "You reach ${fmt(ti)} in about $weeks weeks."),
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                val target = max(ti, bi)
                val km = target * 0.7 / 1000.0
                onApply(PlanResult(bi, target, wi, weeks, min(target, bi + wi), km, (0.75 * 70 * km).roundToInt(), target / 100))
                if (customGoal > 0) onGoal(0)
            },
            modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black)
        ) { Text(tr("Aplicar mi plan", "Apply my plan"), fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun ColorsCard() {
    val ctx = LocalContext.current
    Block {
        H2(tr("Color de la app", "App color"))
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Accent.options.forEachIndexed { i, c ->
                val sel = i == Accent.index
                Box(
                    Modifier.size(46.dp).clip(CircleShape).background(c)
                        .border(
                            if (sel) 3.dp else 1.dp,
                            if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            CircleShape
                        )
                        .clickable { Accent.pick(ctx, i) },
                    contentAlignment = Alignment.Center
                ) { if (sel) Text("✓", color = Color.Black, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}

// ---------- Menu interactivo ----------

private class Plate(val b: Pair<String, String>, val l: Pair<String, String>)

private fun plate(be: String, bn: String, le: String, ln: String) = Plate(be to bn, le to ln)

private val VEG = listOf(
    plate("Avena con plátano y semillas", "Oats with banana and seeds", "Lentejas con verduras y arroz integral", "Lentils with vegetables and brown rice"),
    plate("Pan integral con aguacate y tomate", "Whole-grain toast with avocado and tomato", "Ensalada de garbanzos, pepino y queso fresco", "Chickpea, cucumber and fresh cheese salad"),
    plate("Yogur con nueces y fruta", "Yogurt with walnuts and fruit", "Tofu salteado con brócoli y quinoa", "Stir-fried tofu with broccoli and quinoa"),
    plate("Tortilla de espinacas y pan integral", "Spinach omelette with whole-grain bread", "Frijoles negros con arroz y verduras", "Black beans with rice and vegetables"),
    plate("Avena con manzana y canela", "Oats with apple and cinnamon", "Curry de garbanzos con espinaca", "Chickpea and spinach curry"),
    plate("Batido de plátano y yogur con avena", "Banana yogurt smoothie with oats", "Hamburguesa de lentejas con ensalada", "Lentil burger with salad"),
    plate("Pan integral con hummus y tomate", "Whole-grain toast with hummus and tomato", "Pasta integral con verduras y queso", "Whole-wheat pasta with vegetables and cheese"),
)

private val PROT = listOf(
    plate("Huevos revueltos con pan integral", "Scrambled eggs with whole-grain bread", "Pollo a la plancha con arroz y ensalada", "Grilled chicken with rice and salad"),
    plate("Yogur griego con avena y fruta", "Greek yogurt with oats and fruit", "Atún con garbanzos y verduras", "Tuna with chickpeas and vegetables"),
    plate("Tortilla de claras con espinaca", "Egg-white omelette with spinach", "Salmón al horno con batata", "Baked salmon with sweet potato"),
    plate("Avena con yogur y almendras", "Oats with yogurt and almonds", "Carne magra con frijoles y ensalada", "Lean beef with beans and salad"),
    plate("Requesón con fruta y nueces", "Cottage cheese with fruit and walnuts", "Pechuga de pollo con quinoa y brócoli", "Chicken breast with quinoa and broccoli"),
    plate("Pan integral con huevo y aguacate", "Whole-grain toast with egg and avocado", "Pescado blanco con papa cocida y verduras", "White fish with boiled potato and vegetables"),
    plate("Batido de yogur, plátano y avena", "Yogurt, banana and oat smoothie", "Lentejas con huevo y ensalada", "Lentils with egg and salad"),
)

@Composable
private fun MenuCard() {
    var diet by remember { mutableIntStateOf(0) }
    var day by remember { mutableIntStateOf(LocalDate.now().dayOfWeek.value - 1) }
    var variant by remember { mutableIntStateOf(0) }
    val list = when (diet) {
        1 -> VEG
        2 -> PROT
        else -> MENU.map { Plate(it.second, it.third) }
    }
    val p = list[(day + variant) % 7]
    val dayName = MENU[day].first
    Block {
        H2(tr("Menú de la semana", "Weekly menu"))
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LangChoice(tr("Clásico", "Classic"), diet == 0, { diet = 0; variant = 0 }, Modifier.weight(1f))
            LangChoice("Veggie", diet == 1, { diet = 1; variant = 0 }, Modifier.weight(1f))
            LangChoice(tr("Proteína", "Protein"), diet == 2, { diet = 2; variant = 0 }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 0..6) {
                val letter = DayOfWeek.of(i + 1).getDisplayName(DayStyle.NARROW, Lang.locale)
                LangChoice(letter, day == i, { day = i; variant = 0 }, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(tr(dayName.first, dayName.second), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Muted(tr("Desayuno", "Breakfast"))
        Text(tr(p.b.first, p.b.second), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Muted(tr("Comida", "Lunch"))
        Text(tr(p.l.first, p.l.second), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Muted(tr("Cena", "Dinner"))
        Text(tr("Verduras + proteína + pan integral", "Vegetables + protein + whole-grain bread"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { variant++ }) { Text(tr("Otra opción", "Another option")) }
            Muted("${(variant % 7) + 1}/7")
        }
        Spacer(Modifier.height(6.dp))
        Muted(tr("Sin conteo de calorías. Solo informativo.", "No calorie counting. For information only."))
    }
}

// ---------- Lista de compras ----------

private val SHOP: List<Pair<Pair<String, String>, List<Pair<String, String>>>> = listOf(
    ("Verduras" to "Vegetables") to listOf(
        "Espinaca" to "Spinach", "Brócoli" to "Broccoli", "Zanahoria" to "Carrot",
        "Tomate" to "Tomato", "Lechuga o ensalada" to "Salad greens"
    ),
    ("Frutas" to "Fruit") to listOf(
        "Manzana" to "Apples", "Plátano" to "Bananas", "Naranja" to "Oranges", "Arándanos" to "Blueberries"
    ),
    ("Cereales y legumbres" to "Grains and legumes") to listOf(
        "Lentejas" to "Lentils", "Garbanzos" to "Chickpeas", "Frijoles negros" to "Black beans", "Avena" to "Oats",
        "Arroz integral" to "Brown rice", "Quinoa" to "Quinoa", "Pan integral" to "Whole-grain bread"
    ),
    ("Proteínas" to "Proteins") to listOf(
        "Huevos" to "Eggs", "Yogur natural" to "Plain yogurt", "Pollo" to "Chicken",
        "Salmón" to "Salmon", "Atún en agua" to "Tuna in water", "Tofu" to "Tofu"
    ),
    ("Despensa" to "Pantry") to listOf(
        "Aceite de oliva" to "Olive oil", "Nueces" to "Walnuts", "Almendras" to "Almonds",
        "Aguacate" to "Avocado", "Batata" to "Sweet potato"
    ),
)

@Composable
private fun ShoppingCard() {
    val ctx = LocalContext.current
    val checked = remember {
        mutableStateListOf<String>().also { it.addAll(pp(ctx).getStringSet("shop", emptySet()) ?: emptySet()) }
    }
    val total = SHOP.sumOf { it.second.size }
    fun save() { pp(ctx).edit().putStringSet("shop", checked.toSet()).apply() }
    Collapsible(tr("Lista de compras", "Shopping list") + "  ${checked.size}/$total") {
        SHOP.forEach { (cat, items) ->
            Spacer(Modifier.height(6.dp))
            Muted(tr(cat.first, cat.second))
            items.forEach { (es, en) ->
                val on = es in checked
                Row(
                    Modifier.fillMaxWidth().clickable {
                        if (on) checked.remove(es) else checked.add(es)
                        save()
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = on, onCheckedChange = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr(es, en))
                }
            }
        }
        TextButton(onClick = { checked.clear(); save() }) { Text(tr("Reiniciar lista", "Reset list")) }
    }
}

// ---------- Reto de 4 semanas ----------

private val RETO = listOf(
    "Añade una porción de verdura a la comida y cambia una bebida azucarada por agua" to
        "Add a serving of vegetables at lunch and swap one sugary drink for water",
    "Come legumbres al menos 3 veces esta semana" to "Eat legumes at least 3 times this week",
    "Cambia un cereal refinado por uno integral y toma un puñado de frutos secos" to
        "Swap a refined grain for a whole grain and have a handful of nuts",
    "Planifica tus menús y camina 10 minutos después de la comida principal" to
        "Plan your menus and walk 10 minutes after your main meal",
)

@Composable
private fun ChallengeCard() {
    val ctx = LocalContext.current
    var mask by remember { mutableIntStateOf(pp(ctx).getInt("reto", 0)) }
    val done = Integer.bitCount(mask)
    val current = (0..3).firstOrNull { (mask and (1 shl it)) == 0 } ?: -1
    Block {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            H2(tr("Reto de 4 semanas", "4-week challenge"))
            Muted("$done/4")
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { done / 4f },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = Orange, trackColor = MaterialTheme.colorScheme.outline
        )
        Spacer(Modifier.height(8.dp))
        RETO.forEachIndexed { i, r ->
            val on = (mask and (1 shl i)) != 0
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape)
                    .border(1.5.dp, if (i == current) Lime else MaterialTheme.colorScheme.outline, shape)
                    .clickable {
                        mask = mask xor (1 shl i)
                        pp(ctx).edit().putInt("reto", mask).apply()
                    }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = on, onCheckedChange = null)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Semana ${i + 1}", "Week ${i + 1}"), fontWeight = FontWeight.Bold)
                    Muted(tr(r.first, r.second))
                }
            }
        }
    }
}
