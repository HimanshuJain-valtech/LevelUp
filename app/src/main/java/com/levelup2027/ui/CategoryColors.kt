package com.levelup2027.ui

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.levelup2027.R
import com.levelup2027.domain.Category

/** [fill] with [onFill] text in both themes; [edge] is for borders and graphics only. */
data class CategoryStyle(val fill: Color, val edge: Color, val onFill: Color, @DrawableRes val icon: Int)

object CategoryColors {
    private val fitness = CategoryStyle(Color(0xFFF0997B), Color(0xFFD85A30), Color(0xFF4A1B0C), R.drawable.ic_dumbbell)
    private val mind = CategoryStyle(Color(0xFF5DCAA5), Color(0xFF1D9E75), Color(0xFF04342C), R.drawable.ic_sun)
    private val life = CategoryStyle(Color(0xFFED93B1), Color(0xFFD4537E), Color(0xFF4B1528), R.drawable.ic_heart)
    private val career = CategoryStyle(Color(0xFF85B7EB), Color(0xFF378ADD), Color(0xFF042C53), R.drawable.ic_briefcase)

    fun of(category: Category): CategoryStyle = when (category) {
        Category.FITNESS -> fitness
        Category.MIND -> mind
        Category.LIFE -> life
        Category.CAREER -> career
    }
}

/** Built-in habits have their own icon; others use the category icon. */
@DrawableRes
fun habitIcon(habitId: String, category: Category): Int = when (habitId) {
    "sleep" -> R.drawable.ic_moon
    "move" -> R.drawable.ic_run
    "kriya" -> R.drawable.ic_wind
    "breakfast" -> R.drawable.ic_bowl
    "family" -> R.drawable.ic_phone
    "fun" -> R.drawable.ic_smile
    "reading" -> R.drawable.ic_book
    "build" -> R.drawable.ic_hammer
    "home" -> R.drawable.ic_home
    "publish" -> R.drawable.ic_send
    "trip" -> R.drawable.ic_pin
    "oil" -> R.drawable.ic_drop
    "abhyanga" -> R.drawable.ic_leaf
    else -> CategoryColors.of(category).icon
}
