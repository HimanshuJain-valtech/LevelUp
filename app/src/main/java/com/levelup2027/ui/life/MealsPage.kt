package com.levelup2027.ui.life

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.data.Meal
import com.levelup2027.domain.GroceryList
import com.levelup2027.domain.MealSlot
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

private fun MealSlot.labelRes(): Int = when (this) {
    MealSlot.BREAKFAST -> R.string.slot_breakfast
    MealSlot.LUNCH -> R.string.slot_lunch
    MealSlot.SNACK -> R.string.slot_snack
    MealSlot.DINNER -> R.string.slot_dinner
    MealSlot.PRE -> R.string.slot_pre
    MealSlot.POST -> R.string.slot_post
}

@Composable
fun MealsPage(state: LifeState, viewModel: LifeViewModel) {
    val plan = state.data.plan
    val settings = state.settings
    var weekday by rememberSaveable { mutableStateOf(LocalDate.ofEpochDay(state.today).dayOfWeek.value) }
    var editing by remember { mutableStateOf<Meal?>(null) }
    var targets by remember { mutableStateOf(false) }
    val locale = LocalLocale.current.platformLocale
    val meals = plan.meals.filter { !it.archived }

    Text(stringResource(R.string.approximate_note))
    ChipRow(DayOfWeek.values().map { it.value to it.getDisplayName(TextStyle.SHORT, locale) }, weekday) { weekday = it }
    val totals = GroceryList.dayTotals(plan.meals, plan.mealPlan, weekday)
    SectionCard {
        Text(stringResource(R.string.day_totals, totals.proteinG, totals.kcal))
        Text(stringResource(R.string.protein_goal, settings.proteinMinG, settings.proteinMaxG))
        Text(stringResource(R.string.surplus_goal, settings.surplusMinKcal, settings.surplusMaxKcal))
        TextButton(onClick = { targets = true }) { Text(stringResource(R.string.edit_targets)) }
    }

    val none = stringResource(R.string.no_meal)
    MealSlot.entries.forEach { slot ->
        val current = plan.mealPlan.firstOrNull { it.weekday == weekday && it.slot == slot }
        val name = meals.firstOrNull { it.id == current?.mealId }?.name ?: none
        SectionCard {
            Text(stringResource(slot.labelRes()), style = MaterialTheme.typography.titleSmall)
            // Meals of this slot first, then the rest.
            val options: List<Pair<String?, String>> =
                listOf(null to none) + meals.sortedBy { if (it.slot == slot) 0 else 1 }.map { it.id to it.name }
            DropdownPicker(name, options) { id -> viewModel.planEdit { it.setMealPlan(weekday, slot, id) } }
        }
    }

    Text(stringResource(R.string.grocery_list), style = MaterialTheme.typography.titleLarge)
    val groceries = GroceryList.build(plan.meals, plan.mealPlan)
    if (groceries.isEmpty()) {
        Text(stringResource(R.string.nothing_yet))
    } else {
        SectionCard {
            groceries.forEach { Text(stringResource(R.string.grocery_line, it.name, it.meals)) }
        }
    }

    Text(stringResource(R.string.all_meals), style = MaterialTheme.typography.titleLarge)
    OutlinedButton(onClick = {
        editing = Meal(viewModel.newId(), "", MealSlot.LUNCH, 0, 0, sort = plan.meals.size)
    }) { Text(stringResource(R.string.add_meal)) }
    plan.meals.sortedBy { it.archived }.forEach { meal ->
        SectionCard {
            Text(meal.name, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.meal_line, stringResource(meal.slot.labelRes()), meal.proteinG, meal.kcal))
            if (meal.ingredients.isNotBlank()) Text(meal.ingredients)
            ButtonRow {
                TextButton(onClick = { editing = meal }) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = { viewModel.planEdit { it.saveMeal(meal.copy(archived = !meal.archived)) } }) {
                    Text(stringResource(if (meal.archived) R.string.restore else R.string.archive))
                }
            }
        }
    }

    editing?.let { meal ->
        var name by remember(meal) { mutableStateOf(meal.name) }
        var slot by remember(meal) { mutableStateOf(meal.slot) }
        var protein by remember(meal) { mutableStateOf(meal.proteinG.toString()) }
        var kcal by remember(meal) { mutableStateOf(meal.kcal.toString()) }
        var ingredients by remember(meal) { mutableStateOf(meal.ingredients) }
        EditDialog(
            title = stringResource(R.string.meal),
            canSave = name.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = meal.copy(
                    name = name.trim(),
                    slot = slot,
                    proteinG = (protein.toIntOrNull() ?: 0).coerceIn(0, 1000),
                    kcal = (kcal.toIntOrNull() ?: 0).coerceIn(0, 10_000),
                    ingredients = ingredients.trim(),
                )
                viewModel.planEdit { it.saveMeal(saved) }
            },
        ) {
            TextEntry(stringResource(R.string.name), name) { name = it }
            ChipRow(MealSlot.entries.map { it to stringResource(it.labelRes()) }, slot) { slot = it }
            NumberEntry(stringResource(R.string.protein_g), protein) { protein = it }
            NumberEntry(stringResource(R.string.kcal), kcal) { kcal = it }
            TextEntry(stringResource(R.string.ingredients), ingredients) { ingredients = it }
        }
    }

    if (targets) {
        var proteinMin by remember { mutableStateOf(settings.proteinMinG.toString()) }
        var proteinMax by remember { mutableStateOf(settings.proteinMaxG.toString()) }
        var surplusMin by remember { mutableStateOf(settings.surplusMinKcal.toString()) }
        var surplusMax by remember { mutableStateOf(settings.surplusMaxKcal.toString()) }
        EditDialog(
            title = stringResource(R.string.edit_targets),
            canSave = true,
            onDismiss = { targets = false },
            onSave = {
                targets = false
                val low = (proteinMin.toIntOrNull() ?: settings.proteinMinG).coerceIn(0, 1000)
                val high = (proteinMax.toIntOrNull() ?: settings.proteinMaxG).coerceIn(low, 1000)
                val from = (surplusMin.toIntOrNull() ?: settings.surplusMinKcal).coerceIn(0, 5000)
                val to = (surplusMax.toIntOrNull() ?: settings.surplusMaxKcal).coerceIn(from, 5000)
                viewModel.updateSettings {
                    it.copy(proteinMinG = low, proteinMaxG = high, surplusMinKcal = from, surplusMaxKcal = to)
                }
            },
        ) {
            NumberEntry(stringResource(R.string.protein_min), proteinMin) { proteinMin = it }
            NumberEntry(stringResource(R.string.protein_max), proteinMax) { proteinMax = it }
            NumberEntry(stringResource(R.string.surplus_min), surplusMin) { surplusMin = it }
            NumberEntry(stringResource(R.string.surplus_max), surplusMax) { surplusMax = it }
        }
    }
}
