package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object FrostRadii {
    val Small = RoundedCornerShape(8.dp)
    val Medium = RoundedCornerShape(16.dp)
    val Large = RoundedCornerShape(20.dp)
    val ExtraLarge = RoundedCornerShape(24.dp)
    val Pill = CircleShape
}

val FrostShapes = Shapes(
    small = FrostRadii.Small,
    medium = FrostRadii.Medium,
    large = FrostRadii.Large,
    extraLarge = FrostRadii.ExtraLarge
)
