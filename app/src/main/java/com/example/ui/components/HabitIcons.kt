package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CleanHands
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiNature
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NaturePeople
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HabitLogType
import com.example.ui.theme.IsDarkTheme
import kotlin.math.abs

@Immutable
data class CategoryColorStyle(
    val accent: Color,
    val accentSecondary: Color,
    val containerBg: Color,
    val border: Color,
    val onAccent: Color
)

data class IconCategoryGroup(
    val categoryName: String,
    val defaultIconKey: String,
    val iconKeys: List<String>
)

object HabitIcons {

    val iconGroups = listOf(
        IconCategoryGroup(
            categoryName = "Productivity",
            defaultIconKey = "code",
            iconKeys = listOf("code", "laptop", "work", "task", "rocket", "lightbulb", "alarm", "flag")
        ),
        IconCategoryGroup(
            categoryName = "Health",
            defaultIconKey = "water",
            iconKeys = listOf("water", "heart", "moon", "pharmacy", "restaurant", "spa", "clean", "sun")
        ),
        IconCategoryGroup(
            categoryName = "Learning",
            defaultIconKey = "book",
            iconKeys = listOf("book", "school", "language", "science", "psychology", "calculate", "edit", "library")
        ),
        IconCategoryGroup(
            categoryName = "Lifestyle",
            defaultIconKey = "coffee",
            iconKeys = listOf("coffee", "pets", "savings", "flight", "home", "brush", "celebration", "star")
        ),
        IconCategoryGroup(
            categoryName = "Fitness",
            defaultIconKey = "fitness",
            iconKeys = listOf("fitness", "run", "walk", "bike", "pool", "sports", "timer", "fire")
        ),
        IconCategoryGroup(
            categoryName = "Mindfulness",
            defaultIconKey = "meditation",
            iconKeys = listOf("meditation", "park", "nature", "air", "peace", "music", "draw", "night")
        ),
        IconCategoryGroup(
            categoryName = "Entertainment",
            defaultIconKey = "movie",
            iconKeys = listOf("movie", "games", "tv", "headphones", "theater", "camera", "podcasts", "audio")
        ),
        IconCategoryGroup(
            categoryName = "Spiritual",
            defaultIconKey = "spiritual",
            iconKeys = listOf("spiritual", "volunteer", "twilight", "temple", "radiance", "gratitude", "bloom", "flare")
        )
    )

    val allIconKeys: List<String> = iconGroups.flatMap { it.iconKeys }.distinct()

    private val iconKeyToCategory: Map<String, String> = buildMap {
        iconGroups.forEach { group ->
            group.iconKeys.forEach { key -> put(key.lowercase(), group.categoryName) }
        }
    }

    fun getGroupIndexForCategory(categoryName: String): Int {
        val idx = iconGroups.indexOfFirst { it.categoryName.equals(categoryName.trim(), ignoreCase = true) }
        return if (idx >= 0) idx else 0
    }

    fun getGroupIndexForIcon(iconName: String): Int {
        val clean = iconName.trim().lowercase()
        val idx = iconGroups.indexOfFirst { group -> group.iconKeys.any { it.equals(clean, ignoreCase = true) } }
        return if (idx >= 0) idx else 0
    }

    fun getDefaultIconForCategory(categoryName: String): String {
        val group = iconGroups.find { it.categoryName.equals(categoryName.trim(), ignoreCase = true) }
        return group?.defaultIconKey ?: "task"
    }

    fun getIconCategory(iconName: String): String {
        val clean = iconName.trim().lowercase()
        iconKeyToCategory[clean]?.let { return it }
        return when (clean) {
            "workout", "gym", "jog", "steps", "cycle", "swim", "yoga", "stopwatch", "streak" -> "Fitness"
            "drink", "hydrate", "health", "sleep", "bed", "vitamins", "medicine", "food", "diet", "nutrition", "relax", "hygiene", "morning" -> "Health"
            "programming", "dev", "computer", "career", "productivity", "checklist", "todo", "launch", "focus", "idea", "time", "goal" -> "Productivity"
            "read", "reading", "learning", "study", "speak", "lab", "brain", "mind", "math", "write", "journal", "courses" -> "Learning"
            "mindfulness", "breathe", "outdoors", "walk_nature", "breath", "forest", "instrument", "art", "paint", "evening" -> "Mindfulness"
            "tea", "dog", "cat", "finance", "money", "travel", "chores", "lifestyle", "creative", "social", "favorite" -> "Lifestyle"
            "cinema", "film", "gaming", "esports", "show", "podcast", "entertainment" -> "Entertainment"
            "prayer", "faith", "worship", "soul", "devotion", "spirituality" -> "Spiritual"
            else -> "Productivity"
        }
    }

    fun getCategoryIcon(categoryName: String): ImageVector {
        return getIconVector(getDefaultIconForCategory(categoryName))
    }

    fun getIconDisplayLabel(iconName: String): String {
        return when (iconName.trim().lowercase()) {
            "code" -> "Code"
            "laptop" -> "Laptop"
            "work" -> "Work"
            "task" -> "Checklist"
            "rocket" -> "Rocket"
            "lightbulb" -> "Idea"
            "alarm" -> "Schedule"
            "flag" -> "Goal"
            "water" -> "Hydrate"
            "heart" -> "Heart"
            "moon" -> "Sleep"
            "pharmacy" -> "Health"
            "restaurant" -> "Nutrition"
            "spa" -> "Wellness"
            "clean" -> "Care"
            "sun" -> "Morning"
            "book" -> "Reading"
            "school" -> "Study"
            "language" -> "Language"
            "science" -> "Science"
            "psychology" -> "Mind"
            "calculate" -> "Math"
            "edit" -> "Journal"
            "library" -> "Library"
            "coffee" -> "Coffee"
            "pets" -> "Pets"
            "savings" -> "Savings"
            "flight" -> "Travel"
            "home" -> "Home"
            "brush" -> "Create"
            "celebration" -> "Social"
            "star" -> "Star"
            "fitness" -> "Workout"
            "run" -> "Run"
            "walk" -> "Walk"
            "bike" -> "Cycle"
            "pool" -> "Swim"
            "sports" -> "Move"
            "timer" -> "Timer"
            "fire" -> "Energy"
            "meditation" -> "Meditate"
            "park" -> "Park"
            "nature" -> "Nature"
            "air" -> "Breathe"
            "peace" -> "Forest"
            "music" -> "Music"
            "draw" -> "Art"
            "night" -> "Evening"
            "movie" -> "Movies"
            "games" -> "Gaming"
            "tv" -> "Shows"
            "headphones" -> "Audio"
            "theater" -> "Theater"
            "camera" -> "Photo"
            "podcasts" -> "Podcasts"
            "audio" -> "Tunes"
            "spiritual" -> "Spirit"
            "volunteer" -> "Kindness"
            "twilight" -> "Dawn"
            "temple" -> "Sanctuary"
            "radiance" -> "Light"
            "gratitude" -> "Gratitude"
            "bloom" -> "Renewal"
            "flare" -> "Serenity"
            else -> iconName.replaceFirstChar { it.uppercase() }
        }
    }

    fun getIconVector(iconName: String): ImageVector {
        return when (iconName.trim().lowercase()) {
            // Fitness
            "fitness", "workout", "gym" -> Icons.Default.FitnessCenter
            "run", "jog" -> Icons.Default.DirectionsRun
            "walk", "steps" -> Icons.Default.DirectionsWalk
            "bike", "cycle" -> Icons.Default.DirectionsBike
            "pool", "swim" -> Icons.Default.Pool
            "sports", "yoga" -> Icons.Default.SportsGymnastics
            "timer", "stopwatch" -> Icons.Default.Timer
            "fire", "streak" -> Icons.Default.LocalFireDepartment

            // Health
            "water", "drink", "hydrate" -> Icons.Default.WaterDrop
            "heart", "health" -> Icons.Default.Favorite
            "moon", "sleep", "bed" -> Icons.Default.Bedtime
            "pharmacy", "vitamins", "medicine" -> Icons.Default.LocalPharmacy
            "restaurant", "food", "diet", "nutrition" -> Icons.Default.Restaurant
            "spa", "relax" -> Icons.Default.Spa
            "clean", "hygiene" -> Icons.Default.CleanHands
            "sun", "morning" -> Icons.Default.WbSunny

            // Productivity
            "code", "programming", "dev" -> Icons.Default.Code
            "laptop", "computer" -> Icons.Default.Computer
            "work", "career", "productivity" -> Icons.Default.Work
            "task", "checklist", "todo" -> Icons.Default.Checklist
            "rocket", "launch", "focus" -> Icons.Default.RocketLaunch
            "lightbulb", "idea" -> Icons.Default.Lightbulb
            "alarm", "time" -> Icons.Default.AccessTime
            "flag", "goal" -> Icons.Default.Flag

            // Learning
            "book", "read", "reading" -> Icons.Default.MenuBook
            "school", "learning", "study" -> Icons.Default.School
            "language", "speak" -> Icons.Default.Language
            "science", "lab" -> Icons.Default.Science
            "psychology", "brain", "mind" -> Icons.Default.Psychology
            "calculate", "math" -> Icons.Default.Calculate
            "edit", "write", "journal" -> Icons.Default.Edit
            "library", "courses" -> Icons.Default.LocalLibrary

            // Mindfulness
            "meditation", "mindfulness", "breathe" -> Icons.Default.SelfImprovement
            "park", "outdoors" -> Icons.Default.Park
            "nature", "walk_nature" -> Icons.Default.NaturePeople
            "air", "breath" -> Icons.Default.Air
            "peace", "forest" -> Icons.Default.Forest
            "music", "instrument" -> Icons.Default.MusicNote
            "draw", "art", "paint" -> Icons.Default.Palette
            "night", "evening" -> Icons.Default.NightsStay

            // Lifestyle
            "coffee", "tea" -> Icons.Default.LocalCafe
            "pets", "dog", "cat" -> Icons.Default.Pets
            "savings", "finance", "money" -> Icons.Default.Savings
            "flight", "travel" -> Icons.Default.Flight
            "home", "chores", "lifestyle" -> Icons.Default.Home
            "brush", "creative" -> Icons.Default.Brush
            "celebration", "social" -> Icons.Default.Celebration
            "star", "favorite" -> Icons.Default.Star

            // Entertainment
            "movie", "cinema", "film", "entertainment" -> Icons.Default.Movie
            "games", "gaming", "esports" -> Icons.Default.SportsEsports
            "tv", "show" -> Icons.Default.Tv
            "headphones" -> Icons.Default.Headphones
            "theater" -> Icons.Default.TheaterComedy
            "camera", "photo" -> Icons.Default.PhotoCamera
            "podcasts", "podcast" -> Icons.Default.Podcasts
            "audio", "tunes" -> Icons.Default.Audiotrack

            // Spiritual
            "spiritual", "spirit", "spirituality" -> Icons.Default.AutoAwesome
            "volunteer", "kindness" -> Icons.Default.VolunteerActivism
            "twilight", "dawn" -> Icons.Default.WbTwilight
            "temple", "sanctuary", "prayer" -> Icons.Default.AccountBalance
            "radiance", "light" -> Icons.Default.Brightness7
            "gratitude", "devotion" -> Icons.Default.FavoriteBorder
            "bloom", "renewal" -> Icons.Default.EmojiNature
            "flare", "serenity" -> Icons.Default.Flare

            else -> Icons.Default.Checklist
        }
    }

    fun getCategoryColorStyle(category: String, isDark: Boolean): CategoryColorStyle {
        val clean = category.trim().lowercase()
        val key = when (clean) {
            "productivity", "health", "learning", "lifestyle",
            "fitness", "mindfulness", "entertainment", "spiritual" -> clean
            else -> {
                val fallbackKeys = listOf(
                    "productivity", "health", "learning", "lifestyle",
                    "fitness", "mindfulness", "entertainment", "spiritual"
                )
                fallbackKeys[abs(clean.hashCode()) % fallbackKeys.size]
            }
        }
        return if (isDark) darkStyleForKey(key) else lightStyleForKey(key)
    }

    private fun lightStyleForKey(key: String): CategoryColorStyle = when (key) {
        "productivity" -> CategoryColorStyle(
            accent = Color(0xFF4F46E5),
            accentSecondary = Color(0xFF6366F1),
            containerBg = Color(0xFFEEF2FF),
            border = Color(0xFFC7D2FE),
            onAccent = Color.White
        )
        "health" -> CategoryColorStyle(
            accent = Color(0xFF059669),
            accentSecondary = Color(0xFF10B981),
            containerBg = Color(0xFFECFDF5),
            border = Color(0xFFA7F3D0),
            onAccent = Color.White
        )
        "learning" -> CategoryColorStyle(
            accent = Color(0xFFD97706),
            accentSecondary = Color(0xFFF59E0B),
            containerBg = Color(0xFFFFFBEB),
            border = Color(0xFFFDE68A),
            onAccent = Color.White
        )
        "lifestyle" -> CategoryColorStyle(
            accent = Color(0xFFE11D48),
            accentSecondary = Color(0xFFF43F5E),
            containerBg = Color(0xFFFFF1F2),
            border = Color(0xFFFECDD3),
            onAccent = Color.White
        )
        "fitness" -> CategoryColorStyle(
            accent = Color(0xFFEA580C),
            accentSecondary = Color(0xFFF97316),
            containerBg = Color(0xFFFFF7ED),
            border = Color(0xFFFED7AA),
            onAccent = Color.White
        )
        "mindfulness" -> CategoryColorStyle(
            accent = Color(0xFF0891B2),
            accentSecondary = Color(0xFF06B6D4),
            containerBg = Color(0xFFECFEFF),
            border = Color(0xFFA5F3FC),
            onAccent = Color.White
        )
        "entertainment" -> CategoryColorStyle(
            accent = Color(0xFFC026D3),
            accentSecondary = Color(0xFFD946EF),
            containerBg = Color(0xFFFDF4FF),
            border = Color(0xFFF5D0FE),
            onAccent = Color.White
        )
        else -> CategoryColorStyle( // spiritual
            accent = Color(0xFF7C3AED),
            accentSecondary = Color(0xFF8B5CF6),
            containerBg = Color(0xFFF5F3FF),
            border = Color(0xFFDDD6FE),
            onAccent = Color.White
        )
    }

    private fun darkStyleForKey(key: String): CategoryColorStyle = when (key) {
        "productivity" -> CategoryColorStyle(
            accent = Color(0xFF818CF8),
            accentSecondary = Color(0xFF6366F1),
            containerBg = Color(0xFF1E1E3F),
            border = Color(0xFF3730A3),
            onAccent = Color(0xFF0B0B14)
        )
        "health" -> CategoryColorStyle(
            accent = Color(0xFF34D399),
            accentSecondary = Color(0xFF10B981),
            containerBg = Color(0xFF0E2F26),
            border = Color(0xFF065F46),
            onAccent = Color(0xFF052016)
        )
        "learning" -> CategoryColorStyle(
            accent = Color(0xFFFBBF24),
            accentSecondary = Color(0xFFF59E0B),
            containerBg = Color(0xFF33240B),
            border = Color(0xFF92400E),
            onAccent = Color(0xFF1F1403)
        )
        "lifestyle" -> CategoryColorStyle(
            accent = Color(0xFFFB7185),
            accentSecondary = Color(0xFFF43F5E),
            containerBg = Color(0xFF36121C),
            border = Color(0xFF9F1239),
            onAccent = Color(0xFF1E060C)
        )
        "fitness" -> CategoryColorStyle(
            accent = Color(0xFFFB923C),
            accentSecondary = Color(0xFFF97316),
            containerBg = Color(0xFF351B0C),
            border = Color(0xFF9A3412),
            onAccent = Color(0xFF1F0E04)
        )
        "mindfulness" -> CategoryColorStyle(
            accent = Color(0xFF22D3EE),
            accentSecondary = Color(0xFF06B6D4),
            containerBg = Color(0xFF0C2B35),
            border = Color(0xFF155E75),
            onAccent = Color(0xFF041A21)
        )
        "entertainment" -> CategoryColorStyle(
            accent = Color(0xFFE879F9),
            accentSecondary = Color(0xFFD946EF),
            containerBg = Color(0xFF32133B),
            border = Color(0xFF86198F),
            onAccent = Color(0xFF1D0724)
        )
        else -> CategoryColorStyle( // spiritual
            accent = Color(0xFFA78BFA),
            accentSecondary = Color(0xFF8B5CF6),
            containerBg = Color(0xFF231742),
            border = Color(0xFF5B21B6),
            onAccent = Color(0xFF120A26)
        )
    }

    @Composable
    fun getCategoryColors(category: String): Pair<Color, Color> {
        val style = getCategoryColorStyle(category, IsDarkTheme)
        return Pair(style.containerBg, style.accent)
    }

    fun getLogTypeIcon(logType: HabitLogType): ImageVector = when (logType) {
        HabitLogType.CHECK -> Icons.Default.CheckCircle
        HabitLogType.MINUTES -> Icons.Default.Timer
        HabitLogType.POINTS -> Icons.Default.Stars
        HabitLogType.CHAPTERS -> Icons.Default.MenuBook
        HabitLogType.DONE_MISSED -> Icons.Default.Rule
        HabitLogType.IDEAS -> Icons.Default.Lightbulb
        HabitLogType.PROBLEMS -> Icons.Default.Extension
    }

    fun getLogTypeColorStyle(logType: HabitLogType, isDark: Boolean): CategoryColorStyle = when (logType) {
        HabitLogType.CHECK -> getCategoryColorStyle("health", isDark)
        HabitLogType.MINUTES -> getCategoryColorStyle("mindfulness", isDark)
        HabitLogType.POINTS -> getCategoryColorStyle("learning", isDark)
        HabitLogType.CHAPTERS -> getCategoryColorStyle("productivity", isDark)
        HabitLogType.DONE_MISSED -> getCategoryColorStyle("lifestyle", isDark)
        HabitLogType.IDEAS -> getCategoryColorStyle("fitness", isDark)
        HabitLogType.PROBLEMS -> getCategoryColorStyle("spiritual", isDark)
    }
}

@Composable
fun HabitIconBadge(
    iconName: String,
    modifier: Modifier = Modifier,
    category: String? = null,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    backgroundColor: Color? = null,
    iconTint: Color? = null,
    isRoundedRect: Boolean = false,
    isSelected: Boolean = false,
    animate: Boolean = false
) {
    val resolvedCategory = category?.takeIf { it.isNotBlank() } ?: HabitIcons.getIconCategory(iconName)
    val style = HabitIcons.getCategoryColorStyle(resolvedCategory, IsDarkTheme)
    val shape = if (isRoundedRect) RoundedCornerShape(14.dp) else CircleShape

    val targetBg = when {
        isSelected -> style.accent
        backgroundColor != null -> backgroundColor
        else -> style.containerBg
    }
    val targetTint = when {
        isSelected -> style.onAccent
        iconTint != null -> iconTint
        else -> style.accent
    }
    val targetBorder = if (isSelected) style.accent else style.border

    val resolvedBg = if (animate) {
        animateColorAsState(
            targetValue = targetBg,
            animationSpec = tween(durationMillis = 180),
            label = "habit_icon_bg"
        ).value
    } else {
        targetBg
    }
    val resolvedTint = if (animate) {
        animateColorAsState(
            targetValue = targetTint,
            animationSpec = tween(durationMillis = 180),
            label = "habit_icon_tint"
        ).value
    } else {
        targetTint
    }
    val resolvedBorder = if (animate) {
        animateColorAsState(
            targetValue = targetBorder,
            animationSpec = tween(durationMillis = 180),
            label = "habit_icon_border"
        ).value
    } else {
        targetBorder
    }
    val resolvedScale = if (animate) {
        animateFloatAsState(
            targetValue = if (isSelected) 1.04f else 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "habit_icon_scale"
        ).value
    } else {
        1f
    }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (animate) {
                    Modifier.graphicsLayer {
                        scaleX = resolvedScale
                        scaleY = resolvedScale
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(resolvedBg)
            .border(BorderStroke(if (isSelected) 1.5.dp else 1.dp, resolvedBorder), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = HabitIcons.getIconVector(iconName),
            contentDescription = HabitIcons.getIconDisplayLabel(iconName),
            modifier = Modifier.size(iconSize),
            tint = resolvedTint
        )
    }
}

@Composable
fun CategoryTagPill(
    category: String,
    modifier: Modifier = Modifier
) {
    val style = HabitIcons.getCategoryColorStyle(category, IsDarkTheme)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(style.containerBg)
            .border(BorderStroke(1.dp, style.border), RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = HabitIcons.getCategoryIcon(category),
            contentDescription = null,
            tint = style.accent,
            modifier = Modifier.size(11.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = category,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = style.accent
        )
    }
}

@Composable
fun LogTypeTagPill(
    logType: HabitLogType,
    textOverride: String? = null,
    modifier: Modifier = Modifier
) {
    val style = HabitIcons.getLogTypeColorStyle(logType, IsDarkTheme)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(style.containerBg)
            .border(BorderStroke(1.dp, style.border), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = HabitIcons.getLogTypeIcon(logType),
            contentDescription = null,
            tint = style.accent,
            modifier = Modifier.size(11.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = textOverride ?: logType.label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = style.accent
        )
    }
}
