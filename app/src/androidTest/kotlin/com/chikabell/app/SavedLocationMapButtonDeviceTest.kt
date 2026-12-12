package com.chikabell.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chikabell.app.domain.model.RegistrationStatus
import com.chikabell.app.domain.model.SavedLocation
import com.chikabell.app.domain.model.SourceType
import com.chikabell.app.domain.model.TransitionType
import com.chikabell.app.ui.locations.LocationListRow
import com.chikabell.app.ui.theme.ChikaBellTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedLocationMapButtonDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<UiWorkflowTestActivity>()

    @Test fun tappingThePlaceRevealsAnIndependentMapAction() {
        var mapOpens = 0
        val location = SavedLocation(
            id = "test-store", name = "テスト店", message = "", latitude = 35.0, longitude = 135.0,
            radiusMeters = 300, transitionType = TransitionType.DWELL, loiteringDelayMs = 60_000,
            cooldownMinutes = 720, enabled = false, sourceType = SourceType.MANUAL,
            sourceUrl = null, sourceText = null, createdAt = 0, updatedAt = 0,
            lastNotifiedAt = null, lastEventAt = null, registrationStatus = RegistrationStatus.INACTIVE,
            registrationErrorCode = null, registrationErrorMessage = null, lastRegisteredAt = null, sortOrder = 0,
        )
        compose.setContent {
            var expanded by remember { mutableStateOf(false) }
            ChikaBellTheme {
                LocationListRow(
                    location = location, distanceMeters = 480f, selected = false, detailsExpanded = expanded,
                    onSelectedChange = {}, onToggleDetails = { expanded = !expanded },
                    onEnabledChange = {}, onClearSnooze = {}, onEdit = {}, onDelete = {},
                    onOpenMap = { mapOpens++ },
                )
            }
        }

        compose.onNodeWithText("マップで表示").assertDoesNotExist()
        compose.onNodeWithContentDescription("テスト店の詳細を表示").performClick()
        compose.onNodeWithText("マップで表示").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("テスト店の詳細を非表示").assertIsDisplayed().performClick()
        compose.onNodeWithText("マップで表示").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, mapOpens) }
    }
}
