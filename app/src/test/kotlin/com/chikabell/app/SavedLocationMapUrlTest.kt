package com.chikabell.app

import com.chikabell.app.maps.savedLocationMapUrl
import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedLocationMapUrlTest {
    @Test fun usesOnlyTheSavedPointInAMapSearch() {
        val uri = URI(checkNotNull(savedLocationMapUrl(34.712345, 135.581234)))
        assertEquals("https", uri.scheme)
        assertEquals("www.google.com", uri.host)
        assertEquals("/maps/search/", uri.path)
        assertEquals("api=1&query=34.712345%2C135.581234", uri.rawQuery)
    }

    @Test fun preservesSignedCoordinatesAndAcceptsRangeBoundaries() {
        assertEquals("api=1&query=-33.85,-70.66", URI(checkNotNull(savedLocationMapUrl(-33.85, -70.66))).query)
        assertEquals("api=1&query=-90.0,180.0", URI(checkNotNull(savedLocationMapUrl(-90.0, 180.0))).query)
    }

    @Test fun doesNotSendInvalidCoordinatesToMaps() {
        assertNull(savedLocationMapUrl(90.01, 135.0))
        assertNull(savedLocationMapUrl(34.0, -180.01))
        assertNull(savedLocationMapUrl(Double.NaN, 135.0))
        assertNull(savedLocationMapUrl(34.0, Double.POSITIVE_INFINITY))
    }
}
