package com.hidespace.app

import android.graphics.drawable.Drawable

data class AppInfo(
    val name: String,
    val packageName: String,
    val component: String, // "pkg/class"
    val icon: Drawable
)
