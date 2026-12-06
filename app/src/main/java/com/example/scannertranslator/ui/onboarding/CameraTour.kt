package com.example.scannertranslator.ui.onboarding

const val CAMERA_TOUR_HINT = "camera_tour"

enum class TourTarget {
    SHUTTER,
    GALLERY,
    FLASH,
    HISTORY
}

data class TourStep(
    val title: String,
    val text: String,
    val target: TourTarget
)
