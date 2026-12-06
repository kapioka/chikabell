package com.chikabell.app.notification

// Pass only the saved destination. Maps chooses the starting point and lets the user choose how to travel.
internal fun nearbyDirectionsUrl(latitude: Double, longitude: Double): String =
    "https://www.google.com/maps/dir/?api=1&destination=$latitude%2C$longitude"
