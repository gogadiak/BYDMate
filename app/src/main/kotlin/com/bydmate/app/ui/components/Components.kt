package com.bydmate.app.ui.components

import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.bydmate.app.ui.theme.*

// Единый стиль Switch по всему приложению:
// включён — зелёный track + тёмный thumb, выключен — серый track + тёмный thumb.
@Composable
fun bydSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = NavyMid,
    checkedTrackColor = AccentGreen,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = NavyMid,
    uncheckedTrackColor = TextMuted,
    uncheckedBorderColor = Color.Transparent,
)
