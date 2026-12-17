package com.proty.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Cream = Color(0xFFFFF5CC)
val Paper = Color(0xFFFFFBE9)
val Honey = Color(0xFFFFEFB5)
val Ink = Color(0xFF153D34)
val SecondaryInk = Color(0xFF41584E)
val Leaf = Color(0xFF11634F)
val Sun = Color(0xFFFFD54C)
val Selected = Color(0xFFFFDF72)
val Mint = Color(0xFFE3F1E4)
val Lilac = Color(0xFFE7DCFF)
val Sky = Color(0xFFCEE9FF)
val Peach = Color(0xFFFFDACA)
val Blush = Color(0xFFFFD9EB)
val Edge = Color(0xFFCADBCD)
val CardShape = RoundedCornerShape(20.dp)
val naturalColors = lightColorScheme(
    primary = Leaf, onPrimary = Color.White, primaryContainer = Sun, onPrimaryContainer = Ink,
    secondary = Color(0xFF41584E), secondaryContainer = Mint, onSecondaryContainer = Ink,
    tertiary = Color(0xFF62448D), tertiaryContainer = Lilac,
    background = Cream, onBackground = Ink, surface = Paper, onSurface = Ink,
    surfaceVariant = Honey, onSurfaceVariant = SecondaryInk, outline = Color(0xFF718878),
    outlineVariant = Edge, error = Color(0xFF944258)
)
private val naturalType = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 46.sp, letterSpacing = (-.4).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 33.sp, lineHeight = 41.sp, letterSpacing = (-.4).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 23.sp, lineHeight = 29.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 21.5.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.5.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 16.sp)
)
@Composable fun NaturalTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = naturalColors, typography = naturalType, content = content
)

@Composable fun NaturalCanvas(reduced: Boolean, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val paint = if (reduced) Modifier.background(Cream) else Modifier.drawWithCache {
        data class Wash(val x: Float, val y: Float, val radius: Float, val color: Color, val alpha: Float)
        val washes = listOf(
            Wash(0f,0f,.58f,Color(0xFFFFCC26),.56f),
            Wash(1f,0f,.44f,Color(0xFFFF91B2),.27f),
            Wash(0f,1f,.39f,Color(0xFF9FE1BF),.33f),
            Wash(1f,1f,.36f,Color(0xFFACABFF),.31f),
            Wash(1f,.52f,.38f,Color(0xFF75B9FF),.22f)
        ).map { w ->
            Brush.radialGradient(0f to w.color.copy(alpha=w.alpha), .48f to w.color.copy(alpha=w.alpha*.42f),
                1f to w.color.copy(alpha=0f), center= Offset(size.width*w.x,size.height*w.y),
                radius=(size.minDimension*w.radius).coerceAtLeast(1f))
        }
        onDrawBehind { drawRect(Cream); washes.forEach { drawRect(it) } }
    }
    Box(modifier.fillMaxSize().then(paint), content = content)
}
