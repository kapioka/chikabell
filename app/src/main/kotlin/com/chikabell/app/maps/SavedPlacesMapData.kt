package com.chikabell.app.maps

import com.chikabell.app.domain.model.SavedLocation
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal fun SavedLocation.canShowOnPlacesMap(): Boolean =
    latitude in -90.0..90.0 && longitude in -180.0..180.0

/** The local map document never receives a memo, location ID, source link or the device location. */
internal fun savedPlacesMapJson(locations: List<SavedLocation>): String = buildJsonArray {
    locations.filter(SavedLocation::canShowOnPlacesMap).forEach { place ->
        add(buildJsonObject {
            put("name", place.name)
            put("lat", place.latitude)
            put("lng", place.longitude)
        })
    }
}.toString()
