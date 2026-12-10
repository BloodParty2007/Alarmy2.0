package com.mathalarm

data class Tone(val name: String, val res: Int)

val TONES = listOf(
    Tone("Sunrise chimes", R.raw.sunrise_chimes),
    Tone("Arcade dawn", R.raw.arcade_dawn),
    Tone("Zen bowl", R.raw.zen_bowl),
    Tone("Neon pulse", R.raw.neon_pulse),
    Tone("Sonar drift", R.raw.sonar_drift)
)
