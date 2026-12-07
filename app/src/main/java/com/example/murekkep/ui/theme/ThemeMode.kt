package com.example.murekkep.ui.theme

import androidx.annotation.StringRes
import com.example.murekkep.R
import com.example.murekkep.data.preferences.ThemeMode

@get:StringRes
internal val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }
