package com.namazlock.app

import android.content.Context
import android.graphics.Typeface

/** Fonts shipped inside the app (assets/fonts). The user can pick the app font in Settings. */
object Fonts {
    val CHOICES = linkedMapOf("poppins" to "Poppins (modern)", "amiri" to "Amiri (classic)", "system" to "Phone default")
    private val cache = HashMap<String, Typeface?>()
    private lateinit var app: Context
    fun init(c: Context) { app = c.applicationContext }

    private fun load(file: String): Typeface? = cache.getOrPut(file) { try { Typeface.createFromAsset(app.assets, "fonts/$file") } catch (_: Exception) { null } }

    fun regular(): Typeface = when (Store.uiFont) {
        "poppins" -> load("poppins_regular.ttf"); "amiri" -> load("amiri_regular.ttf"); else -> null } ?: Typeface.DEFAULT
    fun bold(): Typeface = when (Store.uiFont) {
        "poppins" -> load("poppins_semibold.ttf"); "amiri" -> load("amiri_bold.ttf"); else -> null } ?: Typeface.DEFAULT_BOLD
    /** Indo-Pak (Nastaleeq) Quran script used in South Asia. */
    fun quran(): Typeface = load("indopak.ttf") ?: Typeface.DEFAULT
    fun arabicTitle(): Typeface = load("amiri_bold.ttf") ?: Typeface.DEFAULT_BOLD
}
