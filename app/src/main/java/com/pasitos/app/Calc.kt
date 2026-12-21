package com.pasitos.app

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.roundToInt

/** Un alimento ya agregado a la comida de hoy, con sus gramos. */
data class MealItem(
    val es: String, val en: String,
    val kcal: Int, val protein: Double, val fiber: Double,   // por 100 g
    val grams: Int, val custom: Boolean = false
) {
    val name: String get() = tr(es, en)
    val totalKcal: Double get() = kcal * grams / 100.0
}

/** La comida en curso. Vive mientras la app esta abierta, asi no se pierde al cambiar de pestana. */
object Meal {
    val items = mutableStateListOf<MealItem>()
}

private val EXTRA_FOODS = listOf(
    Food("Arroz blanco cocido", "White rice, cooked", 130, 2.7, 0.4),
    Food("Pasta cocida", "Pasta, cooked", 158, 5.8, 1.8),
    Food("Papa cocida", "Potato, boiled", 87, 1.9, 1.8),
    Food("Pan blanco", "White bread", 265, 9.0, 2.7),
    Food("Tortilla de maíz", "Corn tortilla", 218, 5.7, 6.3),
    Food("Leche entera", "Whole milk", 61, 3.2, 0.0),
    Food("Queso cheddar", "Cheddar cheese", 403, 24.9, 0.0),
    Food("Mantequilla de maní", "Peanut butter", 588, 25.0, 6.0),
    Food("Papas fritas", "French fries", 312, 3.4, 3.8),
    Food("Refresco de cola", "Cola soda", 42, 0.0, 0.0),
    Food("Azúcar", "Sugar", 387, 0.0, 0.0),
)

val ALL_FOODS: List<Food> = FOODS + EXTRA_FOODS

private val QUICK = listOf(
    "Huevo cocido", "Plátano", "Manzana con piel", "Arroz blanco cocido", "Pan integral",
    "Avena (copos, en seco)", "Yogur natural entero", "Aguacate", "Papa cocida", "Leche entera"
)

/** Porcion inicial razonable al tocar un alimento. */
private fun defaultGrams(f: Food): Int = when (f.es) {
    "Huevo cocido" -> 50
    "Aceite de oliva", "Azúcar" -> 10
    "Almendras", "Nueces" -> 30
    "Mantequilla de maní" -> 15
    "Plátano", "Manzana con piel", "Naranja" -> 120
    else -> 100
}

@Composable
private fun RoundBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Chip(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = Modifier.clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    )
}

/** Calculadora de comida: suma calorias, proteina y fibra de lo que vas a comer. */
@Composable
fun FoodCalcScreen() {
    val items = Meal.items
    val act = LocalContext.current.findActivity()
    var query by remember { mutableStateOf("") }
    var showCustom by remember { mutableStateOf(false) }
    var cName by remember { mutableStateOf("") }
    var cKcal by remember { mutableStateOf("") }
    var cGrams by remember { mutableStateOf("") }

    val totalKcal = items.sumOf { it.totalKcal }
    val totalP = items.filter { !it.custom }.sumOf { it.protein * it.grams / 100.0 }
    val totalF = items.filter { !it.custom }.sumOf { it.fiber * it.grams / 100.0 }
    val q = query.trim().lowercase()

    fun add(f: Food) {
        val g = defaultGrams(f)
        val i = items.indexOfFirst { !it.custom && it.es == f.es }
        if (i >= 0) items[i] = items[i].copy(grams = items[i].grams + g)
        else items.add(MealItem(f.es, f.en, f.kcal, f.protein, f.fiber, g))
        query = ""
    }

    Muted(tr("Toca un alimento para sumarlo a tu comida.", "Tap a food to add it to your meal."))
    Spacer(Modifier.height(12.dp))

    // ---- Total ----
    Block {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(fmt(totalKcal.roundToInt()), fontSize = 52.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(8.dp))
            Text("kcal", fontSize = 20.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(tr("proteína (g)", "protein (g)"), n1(totalP), Modifier.weight(1f))
            StatTile(tr("fibra (g)", "fibre (g)"), n1(totalF), Modifier.weight(1f))
        }
        if (items.any { it.custom }) {
            Spacer(Modifier.height(8.dp))
            Muted(tr("Tus alimentos propios suman solo calorías.", "Your own foods add calories only."))
        }
    }

    // ---- Buscar ----
    OutlinedTextField(
        value = query, onValueChange = { query = it }, singleLine = true,
        label = { Text(tr("Buscar alimento", "Search food")) },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(10.dp))
    if (q.isEmpty()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ALL_FOODS.filter { it.es in QUICK }.forEach { f -> Chip(tr(f.es, f.en)) { add(f) } }
        }
    } else {
        val matches = ALL_FOODS.filter { it.es.lowercase().contains(q) || it.en.lowercase().contains(q) }.take(8)
        if (matches.isEmpty()) {
            Muted(tr("No lo encontré. Puedes agregarlo abajo como alimento propio.", "Not found. You can add it below as your own food."))
        }
        matches.forEach { f ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { add(f) }.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(tr(f.es, f.en), fontWeight = FontWeight.SemiBold)
                    Muted("${f.kcal} kcal / 100 g")
                }
                Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    // ---- Lo que llevas ----
    if (items.isEmpty()) {
        Muted(tr("Aún no agregas nada.", "Nothing added yet."), Modifier.fillMaxWidth(), TextAlign.Center)
    } else {
        Block {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                H2(tr("Tu comida", "Your meal"))
                TextButton(onClick = {
                    // Pausa natural: solo si ya habias armado una comida (3 o mas alimentos)
                    val finished = items.size >= 3
                    items.clear()
                    if (finished) act?.let { Ads.maybeShowInterstitial(it, 0.30) }
                }) { Text(tr("Vaciar", "Clear")) }
            }
            items.forEachIndexed { i, m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(m.name, fontWeight = FontWeight.SemiBold)
                        Muted("${m.totalKcal.roundToInt()} kcal")
                    }
                    RoundBtn("−") {
                        val s = if (m.grams <= 30) 5 else 25
                        items[i] = m.copy(grams = max(5, m.grams - s))
                    }
                    Text("${m.grams} g", Modifier.width(60.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    RoundBtn("+") {
                        val s = if (m.grams < 30) 5 else 25
                        items[i] = m.copy(grams = minOf(2000, m.grams + s))
                    }
                    Spacer(Modifier.width(8.dp))
                    RoundBtn("✕") { items.removeAt(i) }
                }
            }
        }
    }

    // ---- Alimento propio ----
    OutlinedButton(onClick = { showCustom = !showCustom }, modifier = Modifier.fillMaxWidth()) {
        Text(if (showCustom) tr("Cerrar", "Close") else tr("+ Alimento propio", "+ My own food"))
    }
    if (showCustom) {
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = cName, onValueChange = { cName = it }, singleLine = true,
            label = { Text(tr("Nombre", "Name")) }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = cKcal, onValueChange = { cKcal = it }, singleLine = true,
                label = { Text(tr("kcal por 100 g", "kcal per 100 g")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = cGrams, onValueChange = { cGrams = it }, singleLine = true,
                label = { Text(tr("Gramos", "Grams")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            val k = cKcal.replace(',', '.').toDoubleOrNull()?.roundToInt()
            val g = cGrams.toIntOrNull() ?: 100
            if (k != null && k in 0..1000) {
                val n = cName.trim().ifEmpty { tr("Mi alimento", "My food") }
                items.add(MealItem(n, n, k, 0.0, 0.0, g.coerceIn(5, 2000), true))
                cName = ""; cKcal = ""; cGrams = ""; showCustom = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(tr("Agregar", "Add")) }
    }

    Spacer(Modifier.height(14.dp))
    Muted(tr("Valores aproximados (USDA). Solo informativo, no es consejo médico. Si tienes o has tenido un trastorno de la conducta alimentaria, no uses contadores de calorías sin acompañamiento profesional.",
        "Approximate values (USDA). For information only, not medical advice. If you have or have had an eating disorder, don't use calorie counters without professional support."))
}
