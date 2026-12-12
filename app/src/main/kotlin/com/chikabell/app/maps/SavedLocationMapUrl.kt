package com.chikabell.app.maps

/** Open a pin for the saved point only, not directions or a fresh name search. */
internal fun savedLocationMapUrl(latitude: Double, longitude: Double): String? {
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
    return "https://www.google.com/maps/search/?api=1&query=$latitude%2C$longitude"
}
