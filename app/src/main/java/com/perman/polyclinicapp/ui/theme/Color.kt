package com.perman.polyclinicapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Scheme — Clinical Teal & Nordic Porcelain
val TealPrimaryLight = Color(0xFF0B6E75)
val OnTealPrimaryLight = Color(0xFFFFFFFF)
val TealContainerLight = Color(0xFFBCEBF0)
val OnTealContainerLight = Color(0xFF002022)

val SlateSecondaryLight = Color(0xFF4A6267)
val OnSlateSecondaryLight = Color(0xFFFFFFFF)
val SlateContainerLight = Color(0xFFCDE7EC)
val OnSlateContainerLight = Color(0xFF051F23)

val CoralTertiaryLight = Color(0xFFE06D53)
val OnCoralTertiaryLight = Color(0xFFFFFFFF)
val CoralContainerLight = Color(0xFFFFDAD2)
val OnCoralContainerLight = Color(0xFF3E0500)

val NordicBackgroundLight = Color(0xFFF5F8F9)
val PureSurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFDBE4E6)
val OnSurfaceLight = Color(0xFF171D1E)
val OnSurfaceVariantLight = Color(0xFF3F484A)
val OutlineLight = Color(0xFF6F797B)

// Dark Scheme — Deep Graphite & Aquamarine
val TealPrimaryDark = Color(0xFF72D6DD)
val OnTealPrimaryDark = Color(0xFF00363A)
val TealContainerDark = Color(0xFF004F54)
val OnTealContainerDark = Color(0xFFBCEBF0)

val SlateSecondaryDark = Color(0xFFB1CBD0)
val OnSlateSecondaryDark = Color(0xFF1C3438)
val SlateContainerDark = Color(0xFF334B4F)
val OnSlateContainerDark = Color(0xFFCDE7EC)

val CoralTertiaryDark = Color(0xFFFFB4A3)
val OnCoralTertiaryDark = Color(0xFF561E11)
val CoralContainerDark = Color(0xFF733425)
val OnCoralContainerDark = Color(0xFFFFDAD2)

val GraphiteBackgroundDark = Color(0xFF0E1618)
val GraphiteSurfaceDark = Color(0xFF162124)
val SurfaceVariantDark = Color(0xFF3F484A)
val OnSurfaceDark = Color(0xFFDEE3E5)
val OnSurfaceVariantDark = Color(0xFFBFC8CA)
val OutlineDark = Color(0xFF899294)

// Семантические цвета статусов медицинского талона
@Immutable
data class StatusColorPair(
    val content: Color,
    val container: Color
)

@Immutable
data class ExtendedPolyclinicColors(
    val statusActive: StatusColorPair,     // Янтарный (Активна)
    val statusConfirmed: StatusColorPair,  // Изумрудный (Подтверждена)
    val statusCompleted: StatusColorPair,  // Серо-сланцевый (Завершена)
    val statusCancelled: StatusColorPair   // Мягкий красный (Отменена)
)

val LightExtendedColors = ExtendedPolyclinicColors(
    statusActive = StatusColorPair(
        content = Color(0xFFB45309),
        container = Color(0xFFFEF3C7)
    ),
    statusConfirmed = StatusColorPair(
        content = Color(0xFF047857),
        container = Color(0xFFD1FAE5)
    ),
    statusCompleted = StatusColorPair(
        content = Color(0xFF475569),
        container = Color(0xFFE2E8F0)
    ),
    statusCancelled = StatusColorPair(
        content = Color(0xFFB91C1C),
        container = Color(0xFFFEE2E2)
    )
)

val DarkExtendedColors = ExtendedPolyclinicColors(
    statusActive = StatusColorPair(
        content = Color(0xFFFBBF24),
        container = Color(0xFF451A03)
    ),
    statusConfirmed = StatusColorPair(
        content = Color(0xFF34D399),
        container = Color(0xFF064E3B)
    ),
    statusCompleted = StatusColorPair(
        content = Color(0xFF94A3B8),
        container = Color(0xFF1E293B)
    ),
    statusCancelled = StatusColorPair(
        content = Color(0xFFF87171),
        container = Color(0xFF450A0A)
    )
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }