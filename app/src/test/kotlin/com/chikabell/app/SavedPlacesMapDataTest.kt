package com.chikabell.app

import com.chikabell.app.domain.model.RegistrationStatus
import com.chikabell.app.domain.model.SavedLocation
import com.chikabell.app.domain.model.SourceType
import com.chikabell.app.domain.model.TransitionType
import com.chikabell.app.maps.savedPlacesMapJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedPlacesMapDataTest {
    private val first = SavedLocation(
        id = "private-id", name = "架空の店「北」 <b>", message = "private-memo", latitude = 35.0, longitude = 135.0,
        radiusMeters = 300, transitionType = TransitionType.DWELL, loiteringDelayMs = 60_000,
        cooldownMinutes = 720, enabled = true, sourceType = SourceType.MANUAL,
        sourceUrl = "https://example.com/private", sourceText = "private-text",
        createdAt = 0, updatedAt = 0, lastNotifiedAt = null, lastEventAt = null,
        registrationStatus = RegistrationStatus.REGISTERED, registrationErrorCode = null,
        registrationErrorMessage = null, lastRegisteredAt = null, sortOrder = 0,
    )

    @Test fun allValidPlacesAreIncludedAndOnlyMapFieldsAreSerialized() {
        val pins = Json.parseToJsonElement(savedPlacesMapJson(listOf(
            first, first.copy(id = "off", name = "通知オフの地点", enabled = false),
            first.copy(id = "bad", latitude = Double.NaN),
        ))).jsonArray
        assertEquals(listOf(first.name, "通知オフの地点"), pins.map { it.jsonObject.getValue("name").jsonPrimitive.content })
        pins.forEach { assertEquals(setOf("name", "lat", "lng"), it.jsonObject.keys) }
    }

    @Test fun noPlacesProduceAnEmptyArray() {
        assertEquals("[]", savedPlacesMapJson(emptyList()))
    }
}
