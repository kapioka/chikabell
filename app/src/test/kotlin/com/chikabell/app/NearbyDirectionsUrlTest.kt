package com.chikabell.app

import com.chikabell.app.notification.nearbyDirectionsUrl
import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Test

class NearbyDirectionsUrlTest {
    @Test
    fun opensDirectionsWithTheSavedDestinationOnly() {
        val url = URI(nearbyDirectionsUrl(34.7123, 135.5812))

        assertEquals("https", url.scheme)
        assertEquals("www.google.com", url.host)
        assertEquals("/maps/dir/", url.path)
        assertEquals("api=1&destination=34.7123%2C135.5812", url.rawQuery)
    }

    @Test
    fun preservesNegativeCoordinates() {
        val url = URI(nearbyDirectionsUrl(-33.85, -70.66))

        assertEquals("api=1&destination=-33.85,-70.66", url.query)
    }
}
