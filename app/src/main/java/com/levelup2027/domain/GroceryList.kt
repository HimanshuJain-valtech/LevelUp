package com.levelup2027.domain

import com.levelup2027.data.Meal
import com.levelup2027.data.MealPlan

/** [meals] is how many planned meals this week use the item. */
data class GroceryItem(val name: String, val meals: Int)

data class MealTotals(val proteinG: Int, val kcal: Int)

object GroceryList {
    private fun planned(meals: List<Meal>, plan: List<MealPlan>): List<Meal> {
        val byId = meals.filter { !it.archived }.associateBy { it.id }
        return plan.mapNotNull { byId[it.mealId] }
    }

    /** Built from the comma-separated ingredients of the week's meals. */
    fun build(meals: List<Meal>, plan: List<MealPlan>): List<GroceryItem> =
        planned(meals, plan)
            .flatMap { meal ->
                meal.ingredients.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
            }
            .groupBy { it.lowercase() }
            .map { (_, names) -> GroceryItem(names.first(), names.size) }
            .sortedBy { it.name.lowercase() }

    fun dayTotals(meals: List<Meal>, plan: List<MealPlan>, weekday: Int): MealTotals {
        val day = planned(meals, plan.filter { it.weekday == weekday })
        return MealTotals(day.sumOf { it.proteinG }, day.sumOf { it.kcal })
    }
}
