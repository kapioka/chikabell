package com.chikabell.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chikabell.app.data.database.AppDatabase
import com.chikabell.app.data.repository.LocationRepositoryImpl
import com.chikabell.app.domain.model.LocationDraft
import com.chikabell.app.ui.locations.LocationEditScreen
import com.chikabell.app.ui.locations.LocationFormState
import com.chikabell.app.ui.locations.LocationsUiState
import com.chikabell.app.ui.locations.toDraftOrNull
import com.chikabell.app.ui.theme.ChikaBellTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TagEditingDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<UiWorkflowTestActivity>()

    @Test fun savesMixedCommaTagsFromEditorWithoutPressingAdd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repository = LocationRepositoryImpl(database.locationDao(), database)
            val original = LocationFormState(
                name = "架空の地点",
                latitude = "35.0",
                longitude = "135.0",
                enabled = false,
                tags = listOf("既存"),
            )
            val location = runBlocking {
                repository.addLocation(requireNotNull(original.toDraftOrNull()))
                repository.observeLocations().first().single()
            }
            var saved: LocationDraft? = null
            compose.setContent {
                var form by remember { mutableStateOf(original) }
                ChikaBellTheme {
                    LocationEditScreen(
                        uiState = LocationsUiState(form = form, editingLocation = location),
                        onBack = {},
                        onFormChange = { form = it },
                        onApplyPreset = {},
                        onSelectSharedPlaceCandidate = {},
                        onConfirmSharedPlaceCandidateAndSave = {},
                        onOpenSharedPlaceMap = {},
                        onOpenSharedPlaceQueryMap = {},
                        onSearchAddressCandidates = {},
                        onSelectAddressCandidate = {},
                        onSave = { saved = form.toDraftOrNull() },
                        scrollToSharedPlaceOnError = false,
                        continuousProgress = null,
                    )
                }
            }

            compose.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
            compose.onNodeWithText("メモ・タグ・通知条件").performClick()
            compose.onNode(hasSetTextAction() and hasText("タグ（コンマ区切り）"))
                .performScrollTo().performTextReplacement("会社, #買い物，旅行")
            compose.onNodeWithText("例：会社, 買い物，旅行（半角・全角コンマ。#は不要）")
                .assertExists()
            compose.onNodeWithText("保存").assertIsEnabled().performClick()

            val draft = compose.runOnIdle { requireNotNull(saved) }
            // Wire the real editor's Save to the production draft mapping and repository.
            // The isolated fixture does not run geofences or access the production database.
            runBlocking {
                repository.updateLocationTags(location, draft.tags)
                val persisted = repository.observeLocations().first().single()
                assertEquals(setOf("既存", "会社", "買い物", "旅行"), persisted.tags.map { it.name }.toSet())
                assertEquals(4, persisted.tags.size)
            }
        } finally {
            database.close()
        }
    }
}
