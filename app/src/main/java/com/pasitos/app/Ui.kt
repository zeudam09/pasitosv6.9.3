package com.pasitos.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DayStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import android.widget.Toast
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

val Lime: Color get() = Accent.color
val Orange = Color(0xFFFF4D1A)

fun fmt(n: Int): String = String.format(Locale.US, "%,d", n).let { if (Lang.code == "es") it.replace(',', '.') else it }
fun daysText(n: Int) = if (n == 1) tr("1 día", "1 day") else tr("$n días", "$n days")
fun compact(n: Int): String = if (n >= 1000) String.format(Locale.US, "%.1fk", n / 1000f) else n.toString()

@Composable
fun PasitosTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme())
        darkColorScheme(
            background = Color.Black, surface = Color.Black, surfaceVariant = Color(0xFF1A1A1A),
            onBackground = Color.White, onSurface = Color.White,
            primary = Color.White, onPrimary = Color.Black, outline = Color(0xFF262626)
        )
    else
        lightColorScheme(
            background = Color.White, surface = Color.White, surfaceVariant = Color(0xFFF1F1F1),
            onBackground = Color.Black, onSurface = Color.Black,
            primary = Color.Black, onPrimary = Color.White, outline = Color(0xFFE6E6E6)
        )
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable fun Title(t: String) = Text(t, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
@Composable fun Muted(t: String, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Text(t, modifier, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f), textAlign = align)
@Composable fun H2(t: String) = Text(t, fontSize = 18.sp, fontWeight = FontWeight.Bold)

@Composable
fun Block(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(16.dp))
        content()
        Spacer(Modifier.height(16.dp))
    }
}

/** Logo de Pasitos: cuadrado lima con dos huellas y un punto naranja, con sombra tipo sticker. */
@Composable
fun Logo(size: Dp = 36.dp) {
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 32f
        val rr = CornerRadius(9f * u)
        drawRoundRect(ink, Offset(4f * u, 4f * u), Size(28f * u, 28f * u), rr)
        drawRoundRect(Lime, Offset(2f * u, 2f * u), Size(28f * u, 28f * u), rr)
        drawRoundRect(Color.Black, Offset(2f * u, 2f * u), Size(28f * u, 28f * u), rr, style = Stroke(2.4f * u))
        rotate(-15f, Offset(11.5f * u, 13f * u)) {
            drawOval(Color.Black, Offset(8.5f * u, 8.5f * u), Size(6f * u, 9f * u))
        }
        rotate(15f, Offset(20.5f * u, 20.5f * u)) {
            drawOval(Color.Black, Offset(17.5f * u, 16f * u), Size(6f * u, 9f * u))
        }
        drawCircle(Orange, 2.6f * u, Offset(24f * u, 8f * u))
        drawCircle(Color.Black, 2.6f * u, Offset(24f * u, 8f * u), style = Stroke(1.6f * u))
    }
}

/** Iconos de linea del menu: huellas, grafica, copa, diana y persona. */
@Composable
fun NavIcon(i: Int, c: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        val st = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (i) {
            0 -> {
                rotate(-15f, Offset(8.5f * u, 8f * u)) {
                    drawOval(c, Offset(5.5f * u, 3.5f * u), Size(6f * u, 9f * u), style = st)
                }
                rotate(15f, Offset(15.5f * u, 16f * u)) {
                    drawOval(c, Offset(12.5f * u, 11.5f * u), Size(6f * u, 9f * u), style = st)
                }
            }
            1 -> {
                drawLine(c, Offset(5f * u, 20f * u), Offset(5f * u, 10f * u), 2f * u, StrokeCap.Round)
                drawLine(c, Offset(12f * u, 20f * u), Offset(12f * u, 4f * u), 2f * u, StrokeCap.Round)
                drawLine(c, Offset(19f * u, 20f * u), Offset(19f * u, 13f * u), 2f * u, StrokeCap.Round)
            }
            2 -> {
                val cup = Path().apply {
                    moveTo(7f * u, 4f * u); lineTo(17f * u, 4f * u); lineTo(17f * u, 9f * u)
                    arcTo(androidx.compose.ui.geometry.Rect(7f * u, 4f * u, 17f * u, 14f * u), 0f, 180f, false)
                    close()
                }
                drawPath(cup, c, style = st)
                val left = Path().apply {
                    moveTo(7f * u, 6f * u); lineTo(3.5f * u, 6f * u)
                    cubicTo(3.5f * u, 9f * u, 5f * u, 10.5f * u, 7f * u, 10.5f * u)
                }
                val right = Path().apply {
                    moveTo(17f * u, 6f * u); lineTo(20.5f * u, 6f * u)
                    cubicTo(20.5f * u, 9f * u, 19f * u, 10.5f * u, 17f * u, 10.5f * u)
                }
                drawPath(left, c, style = st)
                drawPath(right, c, style = st)
                drawLine(c, Offset(12f * u, 14f * u), Offset(12f * u, 18f * u), 2f * u, StrokeCap.Round)
                drawLine(c, Offset(8f * u, 20f * u), Offset(16f * u, 20f * u), 2f * u, StrokeCap.Round)
            }
            3 -> {
                drawCircle(c, 9f * u, Offset(12f * u, 12f * u), style = st)
                drawCircle(c, 4.5f * u, Offset(12f * u, 12f * u), style = st)
                drawCircle(c, 1.2f * u, Offset(12f * u, 12f * u))
            }
            4 -> {
                val star = Path().apply {
                    for (k in 0 until 10) {
                        val rad = (if (k % 2 == 0) 9.5f else 4.2f) * u
                        val a = (-90.0 + k * 36.0) * Math.PI / 180.0
                        val x = 12f * u + (rad * cos(a)).toFloat()
                        val y = 12.8f * u + (rad * sin(a)).toFloat()
                        if (k == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(star, c, style = st)
            }
            else -> {
                drawCircle(c, 4f * u, Offset(12f * u, 8f * u), style = st)
                val body = Path().apply {
                    moveTo(4f * u, 21f * u)
                    cubicTo(4f * u, 16.5f * u, 7.5f * u, 14f * u, 12f * u, 14f * u)
                    cubicTo(16.5f * u, 14f * u, 20f * u, 16.5f * u, 20f * u, 21f * u)
                }
                drawPath(body, c, style = st)
            }
        }
    }
}

@Composable
fun BottomBar(names: List<String>, tab: Int, onTab: (Int) -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(Modifier.fillMaxWidth()) {
            names.forEachIndexed { i, n ->
                val sel = i == tab
                val col = if (sel) ink else ink.copy(alpha = .55f)
                Column(
                    Modifier.weight(1f).clickable { onTab(i) }.padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NavIcon(i, col)
                    Spacer(Modifier.height(2.dp))
                    Text(n, fontSize = 12.sp, color = col, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.height(3.dp).fillMaxWidth(0.6f).background(if (sel) Orange else Color.Transparent))
                }
            }
        }
    }
}

@Composable
fun App(vm: MainVm) {
    val ctx = LocalContext.current
    val days by vm.days.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED)
    }
    val perms = remember {
        buildList {
            add(Manifest.permission.ACTIVITY_RECOGNITION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) vm.refresh()
    }
    LaunchedEffect(Unit) { if (!granted) ask.launch(perms) }

    val premium by remember { BillingManager.get(ctx) }.premium.collectAsState()
    LaunchedEffect(premium) { Accent.load(ctx, premium) }
    val todayRow = days.firstOrNull { it.date == LocalDate.now().toString() }
    val steps = todayRow?.steps ?: 0
    val goal = todayRow?.goal ?: 8000
    val names = listOf(tr("Hoy", "Today"), tr("Historial", "History"), tr("Récords", "Records"), "Plan", "Premium", tr("Perfil", "Profile"))

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                if (!premium && Ads.ready) AdBanner()
                BottomBar(names, tab) { tab = it }
            }
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            when (tab) {
                0 -> TodayScreen(
                    days, todayRow, steps, goal, granted, vm.restLeft, vm::useRest,
                    vm.tracking, vm.noticeFail, vm.altMode, vm::changeAltMode
                ) {
                    if (granted) vm.toggleTracking() else ask.launch(perms)
                }
                1 -> HistoryScreen(days, goal)
                2 -> RecordsScreen(days, steps)
                3 -> PlanScreen(vm.plan, vm::applyPlan, vm::clearPlan) { tab = 4 }
                4 -> PremiumTab(days, goal, vm.customGoal, vm.plan, vm::setGoal, vm::applyPlan)
                else -> ProfileScreen(days, vm.diag, vm::refreshDiag, vm::wipeData) { Lang.set(ctx, it) }
            }
        }
    }
}

@Composable
fun Ring(steps: Int, goal: Int, status: String) {
    val done = steps >= goal
    val p by animateFloatAsState(min(1f, steps / goal.toFloat()), label = "ring")
    val shown by animateIntAsState(steps, animationSpec = tween(450), label = "steps")
    val track = MaterialTheme.colorScheme.outline
    val arc = if (done) Orange else MaterialTheme.colorScheme.primary
    Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val st = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, style = st)
            drawArc(arc, -90f, 360f * p, false, style = st)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fmt(shown), fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
            Muted(tr("de ${fmt(goal)} pasos", "of ${fmt(goal)} steps"))
            Spacer(Modifier.height(4.dp))
            Muted(status)
        }
    }
}

@Composable
fun WeekDots(days: List<Day>) {
    val m = byDate(days)
    val mon = LocalDate.now().with(DayOfWeek.MONDAY)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        dayInitials().forEachIndexed { i, c ->
            val d = mon.plusDays(i.toLong())
            val met = m[d.toString()]?.met() == true
            val line = if (d == LocalDate.now()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            Box(
                Modifier.size(36.dp).clip(CircleShape)
                    .background(if (met) Lime else Color.Transparent).border(1.dp, line, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(c.toString(), fontWeight = FontWeight.SemiBold,
                    color = if (met) Color.Black else MaterialTheme.colorScheme.onSurface.copy(alpha = .6f))
            }
        }
    }
}

@Composable
fun TodayScreen(
    days: List<Day>, today: Day?, steps: Int, goal: Int, granted: Boolean, restLeft: Int,
    onRest: () -> Unit, tracking: Boolean, noticeFail: Boolean, altMode: Boolean,
    onAlt: (Boolean) -> Unit, onToggle: () -> Unit
) {
    val done = steps >= goal
    val resting = today?.rest == true
    val main = MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically) {
        Logo(36.dp)
        Spacer(Modifier.width(10.dp))
        Text("pasitos", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
    }
    Spacer(Modifier.height(12.dp))
    Title(tr("Hoy", "Today"))
    Spacer(Modifier.height(12.dp))
    if (!granted) {
        Block {
            Text(tr("Necesito el permiso de actividad física para contar tus pasos.", "I need the activity recognition permission to count your steps."))
            Spacer(Modifier.height(10.dp))
            Button(onClick = onToggle) { Text(tr("Dar permiso", "Grant permission")) }
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Ring(steps, goal, if (tracking) tr("Contando...", "Counting...") else tr("En pausa", "Paused"))
    }
    Muted(
        if (done) tr("¡Meta del día cumplida! Tu racha ya cuenta hoy.", "Daily goal reached! Today already counts for your streak.")
        else tr("Te faltan ${fmt(goal - steps)} pasos, unos ${(goal - steps + 99) / 100} minutos de caminata.",
            "${fmt(goal - steps)} steps to go, about ${(goal - steps + 99) / 100} minutes of walking."),
        Modifier.fillMaxWidth().padding(vertical = 12.dp), TextAlign.Center
    )
    if (tracking) {
        OutlinedButton(
            onClick = onToggle, modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(50), border = BorderStroke(1.5.dp, main)
        ) { Text(tr("Detener conteo", "Stop counting"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = main) }
    } else {
        Button(
            onClick = onToggle, modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black)
        ) { Text(tr("Iniciar conteo", "Start counting"), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
    if (noticeFail) {
        Spacer(Modifier.height(8.dp))
        Muted(tr("No pude iniciar el conteo. Revisa el permiso de actividad física y que tu teléfono tenga sensor de pasos.",
            "I couldn't start counting. Check the activity recognition permission and that your phone has a step sensor."))
    }
    Spacer(Modifier.height(16.dp))
    Block {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                H2(tr("Contar con el acelerómetro", "Count with the accelerometer"))
                Muted(tr("Actívalo si tus pasos no suben con el sensor normal. Gasta un poco más de batería.", "Turn it on if your steps don't increase with the normal sensor. Uses a bit more battery."))
            }
            Switch(
                checked = altMode, onCheckedChange = onAlt,
                colors = SwitchDefaults.colors(checkedTrackColor = Lime, checkedThumbColor = Color.Black)
            )
        }
    }
    Block {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(daysText(currentStreak(days)), fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(12.dp))
            Muted(tr("de racha seguida", "current streak"))
        }
        Spacer(Modifier.height(14.dp))
        WeekDots(days)
    }
    Block {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column { H2(tr("Días de descanso", "Rest days")); Muted(tr("Te quedan $restLeft este mes", "$restLeft left this month")) }
            OutlinedButton(onClick = onRest, enabled = !done && !resting && restLeft > 0) {
                Text(if (resting) tr("Activo hoy", "Active today") else tr("Usar hoy", "Use today"))
            }
        }
    }
    Block {
        H2(tr("Meta inteligente", "Smart goal"))
        Spacer(Modifier.height(6.dp))
        Muted(tr("Tu meta de hoy es ${fmt(goal)} pasos. Si cumples 7 días seguidos, sube 500. Si una semana te cuesta, baja 500.",
            "Today's goal is ${fmt(goal)} steps. If you reach it 7 days in a row, it goes up 500. If a week is hard, it goes down 500."))
    }
    val target = weekdayBest(days, goal)
    val dayName = LocalDate.now().dayOfWeek.getDisplayName(DayStyle.FULL, Lang.locale)
    Block {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.weight(1f).padding(end = 8.dp)) { H2(tr("Reto: supera tu mejor $dayName", "Challenge: beat your best $dayName")) }
            Text(fmt(target), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { min(1f, steps / target.toFloat()) }, modifier = Modifier.fillMaxWidth().height(6.dp),
            color = main, trackColor = MaterialTheme.colorScheme.outline
        )
        Spacer(Modifier.height(8.dp))
        Muted(if (steps > target) tr("¡Reto superado!", "Challenge beaten!") else tr("Faltan ${fmt(target - steps)} pasos", "${fmt(target - steps)} steps to go"))
    }
}

@Composable
fun Pill(text: String, filled: Boolean) {
    val shape = RoundedCornerShape(50)
    Text(
        text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        color = if (filled) Color.Black else MaterialTheme.colorScheme.onSurface.copy(alpha = .7f),
        modifier = Modifier.clip(shape).background(if (filled) Lime else Color.Transparent)
            .border(1.dp, if (filled) Lime else MaterialTheme.colorScheme.outline, shape)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)).padding(14.dp)
    ) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Muted(label)
    }
}

@Composable
fun Stat(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp)); Text(value, fontWeight = FontWeight.Bold)
    }
}

private fun shortDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("MMM d", Lang.locale))
private fun km(steps: Int) = String.format(Locale.US, "%.1f km", steps * 0.0007)

@Composable
fun HistoryScreen(days: List<Day>, goal: Int) {
    val ink = MaterialTheme.colorScheme.onSurface
    val m = byDate(days)
    val today = LocalDate.now()
    val thisMon = today.with(DayOfWeek.MONDAY)
    val earliest = days.minOfOrNull { it.date }?.let { LocalDate.parse(it) }
    val maxOffset = if (earliest == null) 0 else
        ChronoUnit.WEEKS.between(earliest.with(DayOfWeek.MONDAY), thisMon).toInt().coerceAtLeast(0)
    var offsetRaw by remember { mutableIntStateOf(0) }
    val offset = offsetRaw.coerceIn(0, maxOffset)
    val mon = thisMon.minusWeeks(offset.toLong())

    val week = (0..6).map { m[mon.plusDays(it.toLong()).toString()] }
    val total = weekSteps(days, mon)
    val prevTotal = weekSteps(days, mon.minusWeeks(1))
    val activeDays = week.count { (it?.steps ?: 0) > 0 }
    val best = week.maxOf { it?.steps ?: 0 }
    val goalDays = week.count { it != null && it.steps >= it.goal }
    val restDays = week.count { it?.rest == true && it.steps < it.goal }
    val lineGoal = if (offset == 0) goal else (week.filterNotNull().lastOrNull()?.goal ?: goal)
    val mx = maxOf(best.toFloat(), lineGoal * 1.15f)
    val valueH = 16.dp
    val chartH = 140.dp
    val labelH = 26.dp
    val initials = dayInitials()

    Title(tr("Historial", "History"))
    Muted(tr("Revisa tus pasos semana por semana.", "Browse your steps week by week."))
    Spacer(Modifier.height(16.dp))

    // Selector de semana
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { offsetRaw = offset + 1 }, enabled = offset < maxOffset,
            shape = RoundedCornerShape(50), contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)
        ) { Text("‹", fontSize = 22.sp) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (offset) {
                    0 -> tr("Esta semana", "This week")
                    1 -> tr("Semana pasada", "Last week")
                    else -> tr("Hace $offset semanas", "$offset weeks ago")
                }, fontWeight = FontWeight.Bold, fontSize = 17.sp
            )
            Muted("${shortDate(mon)} – ${shortDate(mon.plusDays(6))}")
        }
        OutlinedButton(onClick = { offsetRaw = offset - 1 }, enabled = offset > 0,
            shape = RoundedCornerShape(50), contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)
        ) { Text("›", fontSize = 22.sp) }
    }
    Spacer(Modifier.height(12.dp))

    Block {
        Text(fmt(total), fontSize = 52.sp, fontWeight = FontWeight.ExtraBold)
        Muted(tr("pasos en la semana", "steps this week"))
        Spacer(Modifier.height(10.dp))
        if (prevTotal > 0) {
            val delta = (total - prevTotal) * 100 / prevTotal
            Pill(
                (if (delta >= 0) "+$delta%" else "$delta%") + tr(" vs la semana anterior", " vs the previous week"),
                delta >= 0
            )
        } else if (total > 0) {
            Pill(tr("Primera semana registrada", "First recorded week"), false)
        }
        if (total == 0) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Logo(40.dp)
                Spacer(Modifier.width(12.dp))
                Muted(
                    if (offset == 0) tr("Aún no hay pasos esta semana. Pulsa Iniciar conteo en Hoy y sal a caminar.",
                        "No steps yet this week. Tap Start counting on Today and go for a walk.")
                    else tr("No hay pasos registrados esta semana.", "No steps were recorded this week."),
                    Modifier.weight(1f)
                )
            }
        }
    }

    Block {
        Box(Modifier.fillMaxWidth().height(valueH + chartH + labelH)) {
            Canvas(Modifier.fillMaxWidth().height(valueH + chartH)) {
                val y = (valueH + chartH * (1f - lineGoal / mx)).toPx()
                drawLine(
                    ink.copy(alpha = .5f), Offset(0f, y), Offset(size.width, y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
                )
            }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                week.forEachIndexed { i, d ->
                    val n = d?.steps ?: 0
                    val dDate = mon.plusDays(i.toLong())
                    val isToday = dDate == today
                    val future = dDate.isAfter(today)
                    val resting = d?.rest == true && n < d.goal
                    val barH = if (n == 0) 3.dp else (chartH * (n / mx)).coerceAtLeast(4.dp)
                    val col = when {
                        resting -> Orange.copy(alpha = .7f)
                        d?.met() == true -> Lime
                        isToday -> MaterialTheme.colorScheme.primary
                        else -> ink.copy(alpha = if (future) .12f else .35f)
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            when { n > 0 -> compact(n); resting -> tr("desc.", "rest"); else -> "" },
                            fontSize = 11.sp, maxLines = 1,
                            color = ink.copy(alpha = .8f), modifier = Modifier.height(valueH)
                        )
                        Box(
                            Modifier.fillMaxWidth().height(barH)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)).background(col)
                        )
                        Column(Modifier.height(labelH), horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                initials[i].toString(), fontSize = 13.sp,
                                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal
                            )
                            Box(
                                Modifier.padding(top = 1.dp).height(2.dp).width(14.dp)
                                    .background(if (isToday) Orange else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Muted(tr("La línea punteada es la meta (${fmt(lineGoal)} pasos). Verde lima: meta cumplida. Naranja: día de descanso.",
            "The dashed line is the goal (${fmt(lineGoal)} steps). Lime: goal reached. Orange: rest day."))
    }

    Block {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(tr("Promedio diario", "Daily average"), fmt(if (activeDays == 0) 0 else total / activeDays), Modifier.weight(1f))
            StatTile(tr("Mejor día", "Best day"), fmt(best), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(tr("Días con meta", "Goal days"), tr("$goalDays de 7", "$goalDays of 7"), Modifier.weight(1f))
            StatTile(tr("Distancia", "Distance"), km(total), Modifier.weight(1f))
        }
        if (restDays > 0) {
            Spacer(Modifier.height(10.dp))
            Muted(tr("Además usaste $restDays ${if (restDays == 1) "día" else "días"} de descanso.",
                "You also used $restDays rest ${if (restDays == 1) "day" else "days"}."))
        }
    }

    // Últimas 6 semanas (se puede tocar una fila para verla arriba)
    val weeks = (5 downTo 0).map { thisMon.minusWeeks(it.toLong()) }
    val totals = weeks.map { weekSteps(days, it) }
    val mxw = maxOf(totals.max(), 1)
    Block {
        H2(tr("Últimas 6 semanas", "Last 6 weeks"))
        Spacer(Modifier.height(2.dp))
        Muted(tr("Toca una semana para verla arriba.", "Tap a week to see it above."), Modifier.padding(bottom = 6.dp))
        weeks.forEachIndexed { i, w ->
            val selected = w == mon
            val wGoalDays = (0..6).count { k -> m[w.plusDays(k.toLong()).toString()]?.let { it.steps >= it.goal } == true }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { offsetRaw = (5 - i).coerceAtMost(maxOffset) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    shortDate(w), Modifier.width(60.dp), fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = ink.copy(alpha = if (selected) 1f else .7f)
                )
                Box(
                    Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.outline)
                ) {
                    if (totals[i] > 0) Box(
                        Modifier.fillMaxWidth(totals[i].toFloat() / mxw).fillMaxHeight()
                            .background(if (selected) Lime else ink.copy(alpha = .55f))
                    )
                }
                Column(Modifier.width(78.dp), horizontalAlignment = Alignment.End) {
                    Text(fmt(totals[i]), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    if (totals[i] > 0) Text("$wGoalDays/7 ${tr("metas", "goals")}", fontSize = 10.sp, color = ink.copy(alpha = .55f))
                }
            }
        }
        if (totals.all { it == 0 }) {
            Spacer(Modifier.height(6.dp))
            Muted(tr("Cuando camines, aquí verás cómo evolucionan tus semanas.",
                "Once you start walking, you'll see how your weeks evolve here."))
        }
    }

    // Mes: calendario de colores + resumen
    val ym = YearMonth.now()
    val month = days.filter { YearMonth.from(LocalDate.parse(it.date)) == ym }
    val monthTotal = month.sumOf { it.steps }
    val activeMonthDays = month.count { it.steps > 0 }
    val lead = ym.atDay(1).dayOfWeek.value - 1
    val rows = (lead + ym.lengthOfMonth() + 6) / 7
    Block {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            H2(tr("Este mes", "This month"))
            Muted(ym.month.getDisplayName(DayStyle.FULL, Lang.locale).replaceFirstChar { it.uppercase() })
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            initials.forEach { c ->
                Text(c.toString(), Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, color = ink.copy(alpha = .55f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..6) {
                        val dayNum = r * 7 + c - lead + 1
                        if (dayNum < 1 || dayNum > ym.lengthOfMonth()) {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = ym.atDay(dayNum)
                            val d = m[date.toString()]
                            val bg = when {
                                d == null -> Color.Transparent
                                d.steps >= d.goal -> Lime
                                d.rest -> Orange.copy(alpha = .7f)
                                d.steps > 0 -> ink.copy(alpha = .22f)
                                else -> Color.Transparent
                            }
                            val line = if (date == today) ink else MaterialTheme.colorScheme.outline
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(bg)
                                    .border(if (date == today) 2.dp else 1.dp, line, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "$dayNum", fontSize = 12.sp,
                                    fontWeight = if (date == today) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (d != null && d.steps >= d.goal) Color.Black
                                    else ink.copy(alpha = if (date.isAfter(today)) .3f else .85f)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Muted(tr("Lima: meta cumplida · Naranja: descanso · Gris: caminaste menos que la meta.",
            "Lime: goal reached · Orange: rest day · Grey: walked less than the goal."))
        Spacer(Modifier.height(10.dp))
        Stat(tr("Días con la meta cumplida", "Days goal reached"),
            tr("${month.count { it.steps >= it.goal }} de ${month.size}", "${month.count { it.steps >= it.goal }} of ${month.size}"))
        Stat(tr("Días de descanso usados", "Rest days used"), "${month.count { it.rest && it.steps < it.goal }}")
        Stat(tr("Promedio diario", "Daily average"),
            tr("${fmt(if (activeMonthDays == 0) 0 else monthTotal / activeMonthDays)} pasos",
                "${fmt(if (activeMonthDays == 0) 0 else monthTotal / activeMonthDays)} steps"))
        Stat(tr("Pasos del mes", "Steps this month"), fmt(monthTotal))
        Stat(tr("Distancia aproximada", "Approximate distance"), km(monthTotal))
    }
}

@Composable
fun RecordCard(
    title: String, recordText: String, whenText: String?, progress: Float,
    achieved: Boolean, message: String
) {
    Block {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                H2(title)
                if (whenText != null) Muted(whenText)
            }
            Text(recordText, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.outline)
        ) {
            if (progress > 0f) Box(
                Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight()
                    .background(if (achieved) Lime else MaterialTheme.colorScheme.primary)
            )
        }
        Spacer(Modifier.height(8.dp))
        Muted(message)
    }
}

@Composable
fun RecordsScreen(days: List<Day>, steps: Int) {
    val today = LocalDate.now()
    val thisMon = today.with(DayOfWeek.MONDAY)

    val bestDayRow = days.filter { it.steps > 0 }.maxByOrNull { it.steps }
    val bestDay = bestDayRow?.steps ?: 0
    val bestDayIsToday = bestDayRow?.date == today.toString()

    val weekStarts = days.map { LocalDate.parse(it.date).with(DayOfWeek.MONDAY) }.distinct()
    val bestWeekStart = weekStarts.maxByOrNull { weekSteps(days, it) }
    val bestWeek = bestWeekStart?.let { weekSteps(days, it) } ?: 0
    val curWeek = weekSteps(days)
    val bestWeekIsNow = bestWeek > 0 && bestWeekStart == thisMon

    val streak = currentStreak(days)
    val bestRun = bestStreak(days)

    val totalSteps = days.sumOf { it.steps }
    val goalDays = days.count { it.steps >= it.goal }
    val activeDays = days.count { it.steps > 0 }

    Title(tr("Récords", "Records"))
    Muted(tr("Tu único rival eres tú. Supera tus propias marcas.", "Your only rival is you. Beat your own marks."))
    Spacer(Modifier.height(16.dp))

    RecordCard(
        tr("Mejor día", "Best day"),
        if (bestDay == 0) "—" else tr("${fmt(bestDay)} pasos", "${fmt(bestDay)} steps"),
        bestDayRow?.let { shortDate(LocalDate.parse(it.date)) },
        if (bestDay == 0) 0f else steps / bestDay.toFloat(),
        bestDay > 0 && bestDayIsToday,
        when {
            bestDay == 0 -> tr("Aún sin marca: lo que camines hoy será la primera.", "No record yet: what you walk today will be the first.")
            bestDayIsToday -> tr("¡Hoy es tu mejor día hasta ahora!", "Today is your best day so far!")
            else -> tr("Hoy llevas ${fmt(steps)}; te faltan ${fmt(bestDay - steps + 1)} para superarlo.",
                "Today you have ${fmt(steps)}; ${fmt(bestDay - steps + 1)} more to beat it.")
        }
    )
    RecordCard(
        tr("Mejor semana", "Best week"),
        if (bestWeek == 0) "—" else tr("${fmt(bestWeek)} pasos", "${fmt(bestWeek)} steps"),
        bestWeekStart?.let { tr("Semana del ${shortDate(it)}", "Week of ${shortDate(it)}") },
        if (bestWeek == 0) 0f else curWeek / bestWeek.toFloat(),
        bestWeekIsNow,
        when {
            bestWeek == 0 -> tr("Aún sin marca: esta semana será la primera.", "No record yet: this week will be the first.")
            bestWeekIsNow -> tr("¡Esta es tu mejor semana hasta ahora!", "This is your best week so far!")
            else -> tr("Esta semana llevas ${fmt(curWeek)}; te faltan ${fmt(bestWeek - curWeek + 1)} para superarla.",
                "This week you have ${fmt(curWeek)}; ${fmt(bestWeek - curWeek + 1)} more to beat it.")
        }
    )
    RecordCard(
        tr("Racha más larga", "Longest streak"),
        if (bestRun == 0) "—" else daysText(bestRun),
        null,
        if (bestRun == 0) 0f else streak / bestRun.toFloat(),
        bestRun > 0 && streak >= bestRun,
        when {
            bestRun == 0 -> tr("Cumple tu meta hoy para empezar tu primera racha.", "Reach your goal today to start your first streak.")
            streak >= bestRun -> tr("¡Estás en tu racha más larga: ${daysText(streak)}! Cada día la alarga.",
                "You're on your longest streak: ${daysText(streak)}! Every day extends it.")
            else -> tr("Racha actual: ${daysText(streak)}. Te faltan ${daysText(bestRun - streak + 1)} para superar tu récord.",
                "Current streak: ${daysText(streak)}. ${daysText(bestRun - streak + 1)} to beat your record.")
        }
    )

    Block {
        H2(tr("Tus totales", "Your totals"))
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(tr("Pasos totales", "Total steps"), fmt(totalSteps), Modifier.weight(1f))
            StatTile(tr("Distancia", "Distance"), km(totalSteps), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(tr("Metas cumplidas", "Goals reached"), "$goalDays", Modifier.weight(1f))
            StatTile(tr("Días activos", "Active days"), "$activeDays", Modifier.weight(1f))
        }
    }
}

@Composable
fun BadgeIcon(b: Badge) {
    val fill = when (b.id) { "streak7", "streak30" -> Orange; "first", "perfect" -> Lime; else -> Color.White }
    val a = if (b.earned) 1f else .35f
    val ink = MaterialTheme.colorScheme.onSurface
    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val r = size.minDimension / 2 - 4.dp.toPx()
            val p = Path()
            for (i in 0 until 24) {
                val rr = if (i % 2 == 0) r else r * .8f
                val t = Math.PI * i / 12
                val x = c.x + (rr * sin(t)).toFloat()
                val y = c.y - (rr * cos(t)).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            translate(3.dp.toPx(), 3.dp.toPx()) { drawPath(p, ink.copy(alpha = a)) }
            drawPath(p, fill.copy(alpha = a))
            drawPath(p, Color.Black.copy(alpha = a), style = Stroke(2.5.dp.toPx()))
        }
        Text(b.glyph, color = Color.Black.copy(alpha = a), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}

@Composable
fun BadgeCard(b: Badge, modifier: Modifier) {
    Column(
        modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BadgeIcon(b)
        Spacer(Modifier.height(8.dp))
        Text(b.name, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (b.earned) 1f else .5f))
        Muted(b.desc, align = TextAlign.Center)
    }
}

@Composable
fun LangChoice(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier.height(44.dp).clip(shape).background(if (selected) Lime else Color.Transparent)
            .border(1.5.dp, if (selected) Lime else MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1,
            color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun ProfileScreen(days: List<Day>, diag: String, onDiag: () -> Unit, onWipe: () -> Unit, onLang: (String) -> Unit) {
    val appCtx = LocalContext.current
    var showPolicy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            onDiag()
            delay(2000)
        }
    }
    if (showPolicy) {
        PolicyScreen(onBack = { showPolicy = false }, onWipe = onWipe)
        return
    }
    val all = badges(days)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(Lime), contentAlignment = Alignment.Center) {
            Text(tr("Tú", "You"), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
        }
        Spacer(Modifier.height(8.dp))
        Muted(tr("Racha de ${daysText(currentStreak(days))} y ${fmt(days.sumOf { it.steps })} pasos en total",
            "${daysText(currentStreak(days))} streak and ${fmt(days.sumOf { it.steps })} steps in total"))
    }
    Spacer(Modifier.height(16.dp))
    Block {
        H2(tr("Idioma", "Language"))
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LangChoice("English", Lang.code == "en", { onLang("en") }, Modifier.weight(1f))
            LangChoice("Español", Lang.code == "es", { onLang("es") }, Modifier.weight(1f))
        }
    }
    var importText by remember { mutableStateOf("") }
    Block {
        H2(tr("Copia de seguridad", "Backup"))
        Spacer(Modifier.height(6.dp))
        Muted(tr("Tus datos viven solo en este teléfono. Si lo cambias, lo formateas o desinstalas la app, se pierden. Haz una copia de vez en cuando.",
            "Your data lives only on this phone. If you change it, reset it or uninstall the app, it is lost. Make a backup from time to time."))
        Spacer(Modifier.height(8.dp))
        Text(tr("Cómo guardarla", "How to save it"), fontWeight = FontWeight.Bold)
        Muted(tr("1. Toca «Exportar historial».\n2. Elige dónde enviarlo: tu correo, Notas o un chat contigo mismo. Es un texto largo, no un archivo.",
            "1. Tap \"Export history\".\n2. Choose where to send it: your email, Notes or a chat with yourself. It is a long text, not a file."))
        Spacer(Modifier.height(8.dp))
        Text(tr("Cómo recuperarla", "How to restore it"), fontWeight = FontWeight.Bold)
        Muted(tr("1. En el teléfono nuevo instala Pasitos y ábrelo.\n2. Abre ese correo o nota y copia TODO el texto.\n3. Pégalo en el campo de abajo y toca «Importar historial».",
            "1. On the new phone, install Pasitos and open it.\n2. Open that email or note and copy ALL the text.\n3. Paste it in the box below and tap \"Import history\"."))
        Spacer(Modifier.height(8.dp))
        Text(tr("Qué incluye", "What it includes"), fontWeight = FontWeight.Bold)
        Muted(tr("Tus pasos, tus metas y tus días de descanso de cada día. Con eso vuelven tu historial, tu racha y tus insignias. No incluye el plan de pasos, la meta propia, los colores ni el idioma: tendrás que ponerlos otra vez. Premium no se pierde: toca «Restaurar compra» en la pestaña Premium.",
            "Your steps, goals and rest days for each day. That brings back your history, streak and badges. It does not include the step plan, custom goal, colours or language: you will need to set them again. Premium is not lost: tap \"Restore purchase\" in the Premium tab."))
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = {
            DayStore.get(appCtx).flush()
            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Pasitos backup")
                .putExtra(Intent.EXTRA_TEXT, DayStore.get(appCtx).exportJson())
            runCatching {
                appCtx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }) { Text(tr("Exportar historial", "Export history")) }
        Spacer(Modifier.height(12.dp))
        androidx.compose.material3.OutlinedTextField(
            value = importText, onValueChange = { importText = it },
            label = { Text(tr("Pega aquí tu copia para importarla", "Paste your backup here to import it")) },
            modifier = Modifier.fillMaxWidth(), maxLines = 4
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            val n = DayStore.get(appCtx).importJson(importText)
            val msg = when {
                n < 0 -> tr("El texto no es una copia válida.", "That text is not a valid backup.")
                n == 0 -> tr("No había días nuevos para importar.", "There were no new days to import.")
                else -> tr("Se importaron $n días.", "Imported $n days.")
            }
            if (n >= 0) importText = ""
            Toast.makeText(appCtx, msg, Toast.LENGTH_LONG).show()
        }, enabled = importText.isNotBlank()) { Text(tr("Importar historial", "Import history")) }
    }
    Block {
        H2(tr("Declaraciones de políticas", "Policy declarations"))
        Spacer(Modifier.height(6.dp))
        Muted(tr("Privacidad, seguridad de los datos y permisos. Pasitos no recopila ni comparte tus datos.",
            "Privacy, data safety and permissions. Pasitos does not collect or share your data."))
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { showPolicy = true }) { Text(tr("Ver declaraciones", "View declarations")) }
    }
    Spacer(Modifier.height(4.dp))
    H2(tr("Insignias (${all.count { it.earned }} de ${all.size})", "Badges (${all.count { it.earned }} of ${all.size})"))
    Spacer(Modifier.height(10.dp))
    all.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { BadgeCard(it, Modifier.weight(1f)) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(6.dp))
    Block {
        H2(tr("Cuenta mejor", "Count better"))
        Spacer(Modifier.height(6.dp))
        Muted(tr("Si cuenta menos de lo normal, abre los ajustes de batería de Pasitos y elige Sin restricciones.",
            "If it counts less than normal, open Pasitos battery settings and choose Unrestricted."))
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            runCatching {
                appCtx.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + appCtx.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }) { Text(tr("Abrir ajustes de la app", "Open app settings")) }
    }

    Block {
        H2(tr("Diagnóstico del contador (soporte)", "Counter diagnostics (support)"))
        Spacer(Modifier.height(6.dp))
        Muted(diag)
    }
}

@Composable
fun PlanScreen(plan: PlanInfo?, onApply: (PlanResult) -> Unit, onReset: () -> Unit, onGoPremium: () -> Unit) {
    val ctx = LocalContext.current
    val billing = remember { BillingManager.get(ctx) }
    val premium by billing.premium.collectAsState()
    var sub by remember { mutableIntStateOf(0) }
    var taps by remember { mutableIntStateOf(0) }
    // Solo en versiones de prueba (debug): tocar 7 veces "Plan" activa o desactiva Premium para verlo.
    Box(Modifier.clickable {
        if (BuildConfig.DEBUG) {
            taps++
            if (taps >= 7) {
                taps = 0
                billing.debugTogglePremium()
                Toast.makeText(ctx, "Premium (prueba): " + if (billing.premium.value) "ON" else "OFF", Toast.LENGTH_SHORT).show()
            }
        }
    }) { Title("Plan") }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        LangChoice(tr("Pasos", "Steps"), sub == 0, { sub = 0 }, Modifier.weight(1f))
        LangChoice(tr("Comida", "Food"), sub == 1, { sub = 1 }, Modifier.weight(1f))
        LangChoice("Tips", sub == 2, { sub = 2 }, Modifier.weight(1f))
    }
    Spacer(Modifier.height(14.dp))
    when (sub) {
        0 -> StepsPlanSection(plan, onApply, onReset)
        1 -> FoodCalcScreen()
        else -> SuperPlanFreeScreen(premium) { onGoPremium() }
    }
}

private fun levelRange(l: Level): String = when (l) {
    Level.SEDENTARY -> "< 5k"
    Level.LOW -> "5k - 7.5k"
    Level.SOME -> "7.5k - 10k"
    Level.ACTIVE -> "10k - 12.5k"
    Level.VERY -> "12.5k +"
}

@Composable
private fun SliderRow(label: String, value: Float, unit: String, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = FontWeight.SemiBold)
        Text("${value.roundToInt()} $unit", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }
    Slider(value = value, onValueChange = onChange, valueRange = range)
}

@Composable
fun StepsPlanSection(plan: PlanInfo?, onApply: (PlanResult) -> Unit, onReset: () -> Unit) {
    var weight by remember { mutableFloatStateOf(70f) }
    var height by remember { mutableFloatStateOf(170f) }
    var age by remember { mutableFloatStateOf(35f) }
    var level by remember { mutableStateOf(Level.LOW) }
    var condition by remember { mutableStateOf(false) }
    val main = MaterialTheme.colorScheme.primary
    val r = makePlan(weight.roundToInt().toDouble(), height.roundToInt().toDouble(), age.roundToInt(), level, condition)

    Muted(tr("Tu meta sube poco a poco. Mueve los controles y listo.", "Your goal rises gradually. Move the sliders and you're done."))
    Spacer(Modifier.height(12.dp))

    if (plan != null) {
        Block {
            Muted(tr("Tu plan activo · semana ${plan.week}", "Your active plan · week ${plan.week}"))
            Text(tr("${fmt(plan.goal)} pasos al día", "${fmt(plan.goal)} steps a day"),
                color = main, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            val span = (plan.target - plan.baseline).coerceAtLeast(1)
            LinearProgressIndicator(
                progress = { ((plan.goal - plan.baseline).toFloat() / span).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = main, trackColor = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(6.dp))
            Muted(tr("Meta final: ${fmt(plan.target)}", "Final goal: ${fmt(plan.target)}"))
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onReset) { Text(tr("Quitar plan", "Remove plan")) }
        }
    }

    Block {
        SliderRow(tr("Peso", "Weight"), weight, "kg", 40f..150f) { weight = it }
        SliderRow(tr("Altura", "Height"), height, "cm", 140f..210f) { height = it }
        SliderRow(tr("Edad", "Age"), age, tr("años", "years"), 18f..90f) { age = it }
    }

    Block {
        H2(tr("¿Cuánto te mueves hoy?", "How active are you?"))
        Muted(tr("Pasos al día, más o menos", "Steps a day, roughly"))
        Spacer(Modifier.height(8.dp))
        Level.values().forEach { l ->
            val sel = l == level
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(shape)
                    .border(1.5.dp, if (sel) main else MaterialTheme.colorScheme.outline, shape)
                    .clickable { level = l }.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                Text(l.label, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                Muted(levelRange(l))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().clickable { condition = !condition }, verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = condition, onCheckedChange = { condition = it })
            Text(tr("Tengo una condición de salud", "I have a health condition"), Modifier.weight(1f))
        }
    }

    Block {
        if (r.weeks == 0) {
            Text(tr("¡Tu nivel ya llega! Mantén ${fmt(r.target)} pasos al día.", "Your level already gets there! Keep ${fmt(r.target)} steps a day."),
                color = main, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        } else {
            Muted(tr("Empiezas con", "You start at"))
            Text(fmt(r.firstGoal), color = main, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
            Muted(tr("pasos al día. Meta: ${fmt(r.target)} en unas ${r.weeks} semanas.",
                "steps a day. Goal: ${fmt(r.target)} in about ${r.weeks} weeks."))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("km", String.format(Locale.US, "%.1f", r.km), Modifier.weight(1f))
            StatTile("kcal", "${r.kcal}", Modifier.weight(1f))
            StatTile("min", "${r.minutes}", Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Muted(tr("Con la meta final. Guía general, no consejo médico.", "At the final goal. General guide, not medical advice."))
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onApply(r) }, modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = main, contentColor = MaterialTheme.colorScheme.onPrimary)
        ) { Text(tr("Usar este plan", "Use this plan"), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}
