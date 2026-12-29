package com.ledger.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val isNight: Boolean
    @Composable get() = MaterialTheme.colorScheme.surface.luminance() < .4f

val OwesMeGreen: Color
    @Composable get() = if (isNight) Color(0xFF72E2BA) else Color(0xFF007655)

val IOweRed: Color
    @Composable get() = MaterialTheme.colorScheme.error

val SettledGray: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
