package com.pasitos.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Aviso educativo que acompana a todo el contenido de nutricion. */
fun eduDisclaimer(): String = tr(
    "Contenido solo educativo e informativo. No es consejo médico, nutricional ni dietético, no crea una relación con ningún profesional y no sustituye la consulta con uno. Úsalo bajo tu propia responsabilidad: ${PolicyInfo.DEVELOPER} no se hace responsable de decisiones tomadas a partir de este contenido, dentro de lo permitido por la ley.",
    "Educational and informational content only. It is not medical, nutritional or dietary advice, does not create a relationship with any professional and does not replace consulting one. Use it at your own responsibility: ${PolicyInfo.DEVELOPER} is not liable for decisions made based on this content, to the extent permitted by law."
)

@Composable
private fun Bullet(t: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text("•  ")
        Text(t, Modifier.weight(1f))
    }
}

/** Bloque que se abre y se cierra al tocarlo: menos texto a la vista. */
@Composable
fun Collapsible(title: String, content: @Composable ColumnScope.() -> Unit) {
    var open by remember { mutableStateOf(false) }
    Block {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            H2(title)
            Text(if (open) "−" else "+", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        if (open) {
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun Section(title: String, vararg items: String) {
    Collapsible(title) { items.forEach { Bullet(it) } }
}

@Composable
fun DisclaimerCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = Color.Transparent
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(tr("Solo con fines educativos", "For educational purposes only"), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Muted(tr("No es consejo médico ni nutricional. Detalles en Perfil, Declaraciones de políticas.", "Not medical or nutritional advice. Details in Profile, Policy declarations."))
        }
    }
}

// ------------------------------------------------------------------------------------------
// SUPER PLAN FREE
// ------------------------------------------------------------------------------------------
@Composable
fun SuperPlanFreeScreen(premium: Boolean, onPremium: () -> Unit) {
    Muted(tr("Toca un tema para abrirlo.", "Tap a topic to open it."))
    Spacer(Modifier.height(12.dp))
    DisclaimerCard()
    Spacer(Modifier.height(12.dp))

    Section(
        tr("Ciencia: por qué caminar", "Science: why walking matters"),
        tr("Más pasos, menos riesgo: un metaanálisis (Paluch y colegas, Lancet Public Health, 2022) vio que el riesgo de muerte baja al subir los pasos y se aplana hacia 6.000-8.000 al día en mayores de 60 y 8.000-10.000 en menores de 60.",
            "More steps, lower risk: a meta-analysis (Paluch and colleagues, Lancet Public Health, 2022) found that mortality risk falls as steps rise and levels off around 6,000-8,000 a day in people 60 and over and 8,000-10,000 in younger adults."),
        tr("No hace falta correr: las guías de la OMS (2020) recomiendan para adultos 150 a 300 minutos por semana de actividad moderada, y caminar a paso ligero cuenta. Añade fuerza muscular 2 o más días por semana.",
            "No need to run: WHO guidelines (2020) recommend 150 to 300 minutes a week of moderate activity for adults, and brisk walking counts. Add muscle-strengthening 2 or more days a week."),
        tr("Caminar tras comer: una revisión (Buffey y colegas, Sports Medicine, 2022) encontró que paseos suaves después de comer reducen la glucosa en sangre más que quedarse sentado. Son estudios pequeños, pero la idea es sencilla de probar.",
            "Walking after meals: a review (Buffey and colleagues, Sports Medicine, 2022) found that light walks after eating lower blood glucose more than sitting. The studies are small, but the idea is easy to try."),
        tr("Patrón mediterráneo: en el ensayo PREDIMED (NEJM, 2013, corregido en 2018), adultos con riesgo cardiovascular alto que siguieron una dieta mediterránea con aceite de oliva o frutos secos tuvieron alrededor de un 30 % menos eventos cardiovasculares graves.",
            "Mediterranean pattern: in the PREDIMED trial (NEJM, 2013, corrected in 2018), adults at high cardiovascular risk who followed a Mediterranean diet with olive oil or nuts had about 30% fewer major cardiovascular events.")
    )

    Block {
        H2(tr("Metas de referencia de la OMS", "WHO reference targets"))
        Spacer(Modifier.height(8.dp))
        Stat(tr("Frutas y verduras", "Fruit and vegetables"), tr("400 g o más al día", "400 g or more a day"))
        Stat(tr("Azúcares libres", "Free sugars"), tr("menos del 10 % de la energía", "under 10% of energy"))
        Stat(tr("Sal", "Salt"), tr("menos de 5 g al día", "under 5 g a day"))
        Stat(tr("Fibra", "Fibre"), tr("25 g o más al día", "25 g or more a day"))
        Stat(tr("Actividad moderada", "Moderate activity"), tr("150-300 min por semana", "150-300 min a week"))
        Spacer(Modifier.height(6.dp))
        Muted(tr("Son referencias generales para adultos sanos, no metas personales ni una dieta.",
            "These are general references for healthy adults, not personal targets or a diet."))
    }

    Section(
        tr("Tu plato (método del plato)", "Your plate (plate method)"),
        tr("La mitad del plato: verduras y frutas, de varios colores.", "Half the plate: vegetables and fruit, in different colours."),
        tr("Un cuarto: cereales integrales (avena, arroz integral, pan integral, quinoa).", "A quarter: whole grains (oats, brown rice, whole-grain bread, quinoa)."),
        tr("Un cuarto: proteína (legumbres, pescado, huevo, aves, lácteos naturales o tofu).", "A quarter: protein (legumes, fish, eggs, poultry, plain dairy or tofu)."),
        tr("Un chorrito de aceite de oliva y agua como bebida principal.", "A drizzle of olive oil and water as the main drink.")
    )

    Section(
        tr("Alimentos que suman", "Foods that add up"),
        tr("Verduras y frutas: espinaca, brócoli, zanahoria, tomate, manzana, naranja, frutos rojos.", "Vegetables and fruit: spinach, broccoli, carrot, tomato, apple, orange, berries."),
        tr("Legumbres: lentejas, garbanzos, frijoles. Fibra y proteína a buen precio.", "Legumes: lentils, chickpeas, beans. Fibre and protein at a good price."),
        tr("Cereales integrales: avena, arroz integral, quinoa, pan integral.", "Whole grains: oats, brown rice, quinoa, whole-grain bread."),
        tr("Frutos secos y semillas: un puñado al día (nueces, almendras).", "Nuts and seeds: a handful a day (walnuts, almonds)."),
        tr("Proteínas: pescado (también azul), huevo, aves, yogur natural, tofu.", "Proteins: fish (including oily fish), eggs, poultry, plain yogurt, tofu."),
        tr("Grasas buenas: aceite de oliva, aguacate.", "Good fats: olive oil, avocado.")
    )

    Section(
        tr("Para tomar con moderación", "To enjoy in moderation"),
        tr("Ultraprocesados, bollería y snacks salados.", "Ultra-processed foods, pastries and salty snacks."),
        tr("Bebidas azucaradas y jugos en exceso.", "Sugary drinks and too much juice."),
        tr("Embutidos y exceso de sal.", "Processed meats and too much salt."),
        tr("Alcohol: cuanto menos, mejor.", "Alcohol: the less, the better.")
    )

    Section(
        tr("Hidratación", "Hydration"),
        tr("La EFSA estima una ingesta adecuada de agua total (bebidas y alimentos) de unos 2,0 litros al día en mujeres y 2,5 en hombres adultos. Con calor o paseos largos necesitas más.",
            "EFSA estimates an adequate total water intake (drinks and food) of about 2.0 litres a day for adult women and 2.5 for men. You need more in the heat or on long walks."),
        tr("El agua es la mejor bebida de base. Hazle caso a la sed.", "Water is the best base drink. Listen to your thirst.")
    )

    Section(
        tr("Antes y después de caminar", "Before and after walking"),
        tr("Paseos de menos de una hora normalmente no necesitan comida extra. Lleva agua.", "Walks under an hour usually don't need extra food. Bring water."),
        tr("Si te mareas con el estómago vacío, toma antes algo ligero: una fruta o yogur.", "If you feel dizzy on an empty stomach, have something light first: a fruit or yogurt."),
        tr("Después, una comida normal con proteína y verduras está bien. No hace falta \"ganarse\" la comida: las calorías de la app son aproximadas.",
            "Afterwards, a regular meal with protein and vegetables is fine. You don't need to \"earn\" food: the calories in the app are approximate.")
    )

    Section(
        tr("Un día de ejemplo", "A sample day"),
        tr("Desayuno: avena con yogur natural y fruta.", "Breakfast: oats with plain yogurt and fruit."),
        tr("Comida: lentejas con verduras y arroz integral.", "Lunch: lentils with vegetables and brown rice."),
        tr("Merienda: una fruta y un puñado de nueces.", "Snack: a piece of fruit and a handful of walnuts."),
        tr("Cena: pescado o huevos con ensalada y pan integral.", "Dinner: fish or eggs with salad and whole-grain bread."),
        tr("Es solo un ejemplo. Adáptalo a tus gustos, tu cultura, alergias y necesidades.", "This is only an example. Adapt it to your tastes, culture, allergies and needs.")
    )

    Section(
        tr("Cuándo hablar con un profesional", "When to talk to a professional"),
        tr("Embarazo o lactancia, diabetes, enfermedad renal o cardíaca, hipertensión, alergias o intolerancias, o si tomas medicamentos.", "Pregnancy or breastfeeding, diabetes, kidney or heart disease, high blood pressure, allergies or intolerances, or if you take medication."),
        tr("Si pensar en comida o en pasos te genera ansiedad o culpa, o has tenido un trastorno de la conducta alimentaria, no sigas planes de comida por tu cuenta: busca acompañamiento profesional.",
            "If thinking about food or steps causes you anxiety or guilt, or you have had an eating disorder, don't follow meal plans on your own: seek professional support.")
    )

    Section(
        tr("Fuentes", "Sources"),
        "Paluch AE et al. Lancet Public Health 2022.",
        "WHO Guidelines on physical activity and sedentary behaviour, 2020.",
        "WHO Healthy diet fact sheet; WHO carbohydrate intake guideline, 2023.",
        "Estruch R et al. PREDIMED. N Engl J Med 2013 (2018).",
        "Buffey AJ et al. Sports Med 2022.",
        "EFSA Panel on Dietetic Products. Scientific Opinion on Dietary Reference Values for water, 2010."
    )

    if (!premium) {
        Block {
            H2(tr("¿Quieres más?", "Want more?"))
            Spacer(Modifier.height(6.dp))
            Muted(tr("Premium añade menú de 7 días, lista de compras, reto de 4 semanas y quita los anuncios.",
                "Premium adds a 7-day menu, a shopping list, a 4-week challenge and removes ads."))
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onPremium) { Text(tr("Ver Premium", "See Premium")) }
        }
    }
}

// ------------------------------------------------------------------------------------------
// PREMIUM
// ------------------------------------------------------------------------------------------
data class Food(val es: String, val en: String, val kcal: Int, val protein: Double, val fiber: Double)

/** Valores aproximados por 100 g (USDA FoodData Central). Varian segun marca y preparacion. */
val FOODS = listOf(
    Food("Lentejas cocidas", "Lentils, cooked", 116, 9.0, 7.9),
    Food("Garbanzos cocidos", "Chickpeas, cooked", 164, 8.9, 7.6),
    Food("Frijoles negros cocidos", "Black beans, cooked", 132, 8.9, 8.7),
    Food("Tofu firme", "Firm tofu", 144, 17.3, 2.3),
    Food("Avena (copos, en seco)", "Oats (dry flakes)", 389, 16.9, 10.6),
    Food("Arroz integral cocido", "Brown rice, cooked", 123, 2.7, 1.6),
    Food("Quinoa cocida", "Quinoa, cooked", 120, 4.4, 2.8),
    Food("Pan integral", "Whole-wheat bread", 247, 13.0, 6.8),
    Food("Brócoli crudo", "Broccoli, raw", 34, 2.8, 2.6),
    Food("Espinaca cruda", "Spinach, raw", 23, 2.9, 2.2),
    Food("Zanahoria cruda", "Carrot, raw", 41, 0.9, 2.8),
    Food("Tomate", "Tomato", 18, 0.9, 1.2),
    Food("Batata (camote) al horno", "Sweet potato, baked", 90, 2.0, 3.3),
    Food("Manzana con piel", "Apple with skin", 52, 0.3, 2.4),
    Food("Plátano", "Banana", 89, 1.1, 2.6),
    Food("Naranja", "Orange", 47, 0.9, 2.4),
    Food("Arándanos", "Blueberries", 57, 0.7, 2.4),
    Food("Aguacate", "Avocado", 160, 2.0, 6.7),
    Food("Almendras", "Almonds", 579, 21.2, 12.5),
    Food("Nueces", "Walnuts", 654, 15.2, 6.7),
    Food("Huevo cocido", "Egg, boiled", 155, 12.6, 0.0),
    Food("Yogur natural entero", "Plain whole-milk yogurt", 61, 3.5, 0.0),
    Food("Pechuga de pollo cocida (sin piel)", "Chicken breast, cooked (skinless)", 165, 31.0, 0.0),
    Food("Salmón cocido", "Salmon, cooked", 206, 22.1, 0.0),
    Food("Atún en agua (escurrido)", "Tuna in water (drained)", 116, 25.5, 0.0),
    Food("Aceite de oliva", "Olive oil", 884, 0.0, 0.0),
)

fun n1(v: Double): String = String.format(Locale.US, "%.1f", v).let { if (Lang.code == "es") it.replace('.', ',') else it }

val MENU = listOf(
    Triple(Pair("Lunes", "Monday"),
        Pair("Avena con yogur y manzana", "Oats with yogurt and apple"),
        Pair("Lentejas con verduras y arroz integral", "Lentils with vegetables and brown rice")),
    Triple(Pair("Martes", "Tuesday"),
        Pair("Pan integral con aguacate y huevo", "Whole-grain toast with avocado and egg"),
        Pair("Ensalada de garbanzos, tomate y atún", "Chickpea, tomato and tuna salad")),
    Triple(Pair("Miércoles", "Wednesday"),
        Pair("Yogur con nueces y arándanos", "Yogurt with walnuts and blueberries"),
        Pair("Pollo al horno con batata y brócoli", "Baked chicken with sweet potato and broccoli")),
    Triple(Pair("Jueves", "Thursday"),
        Pair("Avena con plátano y canela", "Oats with banana and cinnamon"),
        Pair("Frijoles negros con quinoa y verduras", "Black beans with quinoa and vegetables")),
    Triple(Pair("Viernes", "Friday"),
        Pair("Tortilla de espinacas y pan integral", "Spinach omelette with whole-grain bread"),
        Pair("Salmón con ensalada y arroz integral", "Salmon with salad and brown rice")),
    Triple(Pair("Sábado", "Saturday"),
        Pair("Yogur con avena y naranja", "Yogurt with oats and orange"),
        Pair("Tofu salteado con verduras y quinoa", "Stir-fried tofu with vegetables and quinoa")),
    Triple(Pair("Domingo", "Sunday"),
        Pair("Pan integral con tomate y aceite de oliva", "Whole-grain toast with tomato and olive oil"),
        Pair("Guiso de garbanzos con espinaca", "Chickpea and spinach stew")),
)
