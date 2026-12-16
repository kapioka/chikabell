@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.chikabell.app.ui.locations

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.chikabell.app.ui.components.WorkflowScaffold
import com.chikabell.app.BuildConfig
import com.chikabell.app.R
import com.chikabell.app.domain.model.DeliveryStatus
import com.chikabell.app.domain.model.NotificationHistory
import com.chikabell.app.domain.model.HistoryFilter
import com.chikabell.app.domain.model.HistoryPeriod
import com.chikabell.app.domain.model.RegistrationStatus
import com.chikabell.app.domain.model.RestoreAttemptResult
import com.chikabell.app.domain.model.RestoreTrigger
import com.chikabell.app.domain.model.SavedLocation
import com.chikabell.app.domain.model.NotificationPeriod
import com.chikabell.app.domain.model.hasExpired
import com.chikabell.app.domain.model.isWithinNotificationPeriod
import com.chikabell.app.domain.model.NearbyState
import com.chikabell.app.domain.model.SourceType
import com.chikabell.app.domain.model.TagRules
import com.chikabell.app.geofence.NearbyDistanceFilter
import com.chikabell.app.geofence.NearbySavedLocationCandidate
import com.chikabell.app.geofence.formatApproxStraightLineDistance
import com.chikabell.app.geofence.selectNearbyCandidates
import com.chikabell.app.share.SharedPlaceConfidence
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppScreen { LOCATIONS, SAVED_PLACES_MAP, HISTORY, SETTINGS, NOTIFICATIONS, DEVICE_STATUS, LOCATION_EDIT, PRESETS, DATA }

internal enum class LocationSortMode(val label: String) {
    REGISTRATION("登録順"),
    RECENTLY_UPDATED("最近更新順"),
    DISTANCE("距離順"),
    ;

    fun next(): LocationSortMode = entries[(ordinal + 1) % entries.size]
}

internal fun shouldUseSingleRowNotificationSettings(
    availableWidthDp: Float,
    fontScale: Float,
): Boolean = availableWidthDp >= 320f && fontScale <= 1.3f

internal fun shouldStackCoordinateFields(
    availableWidthDp: Float,
    fontScale: Float,
): Boolean = availableWidthDp < 600f || fontScale > 1.3f

internal fun sharedPlaceReviewTitle(
    confidence: SharedPlaceConfidence,
    addressCandidateCount: Int,
    isAddressSearching: Boolean,
    candidateConfirmed: Boolean,
    coordinatesManuallyEdited: Boolean,
): String = when {
    isAddressSearching -> "位置候補を検索中"
    candidateConfirmed || coordinatesManuallyEdited -> "位置を確認しました"
    confidence == SharedPlaceConfidence.RESOLVING -> "共有リンクを確認中"
    confidence == SharedPlaceConfidence.HIGH_CONFIDENCE -> "位置を取得しました"
    confidence == SharedPlaceConfidence.NEEDS_CONFIRMATION -> "位置候補の確認が必要です"
    confidence == SharedPlaceConfidence.UNRESOLVED && addressCandidateCount > 0 ->
        "位置候補が${addressCandidateCount}件見つかりました"
    confidence == SharedPlaceConfidence.UNRESOLVED -> "位置を設定できませんでした"
    else -> "共有リンクを確認できませんでした"
}

internal fun locationSaveGuidance(blockReason: LocationSaveBlockReason): String = when (blockReason) {
    LocationSaveBlockReason.MISSING_COORDINATES -> "保存するには位置を設定してください"
    LocationSaveBlockReason.INVALID_COORDINATES -> "緯度・経度の入力を確認してください"
    LocationSaveBlockReason.CANDIDATE_CONFIRMATION_REQUIRED -> "保存するには位置を確定してください"
}

internal fun sortSavedLocations(
    locations: List<SavedLocation>,
    mode: LocationSortMode,
    distancesByLocationId: Map<String, Float> = emptyMap(),
): List<SavedLocation> = when (mode) {
    LocationSortMode.REGISTRATION -> locations.sortedBy(SavedLocation::sortOrder)
    LocationSortMode.RECENTLY_UPDATED -> locations.sortedByDescending(SavedLocation::updatedAt)
    LocationSortMode.DISTANCE -> locations.sortedWith(
        compareBy<SavedLocation> { distancesByLocationId[it.id] ?: Float.POSITIVE_INFINITY }
            .thenBy(SavedLocation::sortOrder),
    )
}

internal fun toggleLocationDetailsExpansion(
    expandedLocationIds: Set<String>,
    locationId: String,
): Set<String> = if (locationId in expandedLocationIds) {
    expandedLocationIds - locationId
} else {
    expandedLocationIds + locationId
}

internal fun retainExistingLocationDetailsExpansion(
    expandedLocationIds: Set<String>,
    existingLocationIds: Set<String>,
): Set<String> = expandedLocationIds.intersect(existingLocationIds)

@Composable
fun LocationsScreen(
    homeRequest: Int = 0,
    uiState: LocationsUiState,
    onFormChange: (LocationFormState) -> Unit,
    onApplyPreset: (String) -> Unit,
    onSavePreset: (String) -> Unit,
    onResetPreset: () -> Unit,
    onSave: () -> Unit,
    onEdit: (SavedLocation) -> Unit,
    onDelete: (SavedLocation) -> Unit,
    onDeleteSelected: (Set<String>) -> Unit,
    onSetLocationsEnabled: (Set<String>, Boolean) -> Unit,
    onClearSnooze: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onPermissionSettingsAction: (PermissionSettingsAction) -> Unit,
    onRegisterGeofences: () -> Unit,
    onRestoreGeofences: () -> Unit,
    onSendTestEnterEvent: () -> Unit,
    onFindNearbySavedLocations: () -> Unit,
    onCloseNearbySavedLocations: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
    onHistoryFilterChange: (HistoryFilter) -> Unit,
    onDeleteAllHistory: () -> Unit,
    onSelectSharedPlaceCandidate: (Int) -> Unit,
    onConfirmSharedPlaceCandidateAndSave: () -> Unit,
    onOpenSavedLocationMap: (SavedLocation) -> Unit,
    onOpenSharedPlaceMap: () -> Unit,
    onOpenSharedPlaceQueryMap: () -> Unit,
    onSearchAddressCandidates: () -> Unit,
    onSelectAddressCandidate: (Int) -> Unit,
    onMergePendingSharedPlace: () -> Unit,
    onStartNewFromPendingSharedPlace: () -> Unit,
    onDismissStartNewRegistration: () -> Unit,
    onConfirmStartNewFromPendingSharedPlace: () -> Unit,
    onDismissPendingSharedPlace: () -> Unit,
    onDismissDiscardRegistration: () -> Unit,
    onDiscardRegistration: () -> Unit,
    onToggleImportCandidate: (Int) -> Unit = {},
    onSetAllImportCandidates: (Boolean) -> Unit = {},
    mapOnly: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var screenName by rememberSaveable { mutableStateOf(AppScreen.LOCATIONS.name) }
    // The list leaves composition when editing or switching screens; keep its state at the route.
    var locationQuery by rememberSaveable { mutableStateOf("") }
    var locationSortName by rememberSaveable { mutableStateOf(LocationSortMode.REGISTRATION.name) }
    val locationListState = rememberLazyListState()
    var showExpiredLocations by rememberSaveable { mutableStateOf(false) }
    var expandedLocationIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    LaunchedEffect(homeRequest) { if (homeRequest > 0) screenName = AppScreen.LOCATIONS.name }
    val screen = AppScreen.valueOf(screenName)
    LaunchedEffect(uiState.importPreview) {
        if (uiState.importPreview != null) screenName = AppScreen.DATA.name
    }
    var saveRequestBaseline by rememberSaveable { mutableStateOf<Long?>(null) }
    var showRepairDialog by rememberSaveable { mutableStateOf(false) }
    var continuousEditIds by remember { mutableStateOf(emptyList<String>()) }
    var continuousEditIndex by rememberSaveable { mutableStateOf(0) }

    var deviceStatusReturn by rememberSaveable { mutableStateOf(AppScreen.SETTINGS.name) }
    fun navigate(next: AppScreen) {
        if (next == AppScreen.DEVICE_STATUS) {
            deviceStatusReturn = if (screen == AppScreen.LOCATIONS) AppScreen.LOCATIONS.name else AppScreen.SETTINGS.name
        }
        screenName = next.name
    }
    fun backFromDeviceStatus() { screenName = deviceStatusReturn }
    fun navigateHome() {
        saveRequestBaseline = null
        onCancelEdit()
        if (uiState.sharedRegistrationSession == null) {
            screenName = AppScreen.LOCATIONS.name
        }
    }

    BackHandler(enabled = screen !in listOf(AppScreen.LOCATIONS, AppScreen.HISTORY, AppScreen.SETTINGS)) {
        when (screen) {
            AppScreen.DATA, AppScreen.NOTIFICATIONS -> navigate(AppScreen.SETTINGS)
            AppScreen.PRESETS -> navigate(AppScreen.NOTIFICATIONS)
            AppScreen.DEVICE_STATUS -> backFromDeviceStatus()
            AppScreen.SAVED_PLACES_MAP -> navigate(AppScreen.LOCATIONS)
            AppScreen.LOCATION_EDIT -> navigateHome()
            else -> navigateHome()
        }
    }

    LaunchedEffect(
        uiState.form.sourceType,
        uiState.form.sourceUrl,
        uiState.sharedPlace,
        uiState.sharedRegistrationSession,
    ) {
        if (uiState.form.sourceType == SourceType.MAP_SHARE &&
            uiState.sharedPlace != null
        ) {
            navigate(AppScreen.LOCATION_EDIT)
        }
    }

    uiState.sharedRegistrationSession?.pendingIncomingShare
        ?.takeUnless { uiState.showStartNewRegistrationDialog }
        ?.let { pending ->
        AlertDialog(
            onDismissRequest = onDismissPendingSharedPlace,
            title = { Text("登録途中の地点があります") },
            text = {
                Text(
                    "今回共有された「${sharedPlaceDraftLabel(pending.place).ifBlank { "位置情報" }}」を、" +
                        "現在の登録へ追加しますか？",
                )
            },
            confirmButton = {
                Button(onClick = onMergePendingSharedPlace) {
                    Text("現在の登録に追加")
                }
            },
            dismissButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = onStartNewFromPendingSharedPlace) {
                        Text("新しい地点として登録")
                    }
                    TextButton(onClick = onDismissPendingSharedPlace) {
                        Text("キャンセル")
                    }
                }
            },
        )
    }

    if (uiState.showStartNewRegistrationDialog) {
        AlertDialog(
            onDismissRequest = onDismissStartNewRegistration,
            title = { Text("現在の入力を破棄しますか？") },
            text = { Text("現在編集中の名前、メモ、タグ、通知設定、位置候補を破棄し、今回共有された地点を新しく登録します。") },
            confirmButton = {
                Button(onClick = onConfirmStartNewFromPendingSharedPlace) {
                    Text("破棄して新規登録")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissStartNewRegistration) {
                    Text("戻る")
                }
            },
        )
    }

    if (uiState.showDiscardRegistrationDialog) {
        AlertDialog(
            onDismissRequest = onDismissDiscardRegistration,
            title = { Text("登録を中止しますか？") },
            text = { Text("入力した名前、メモ、タグ、通知設定、位置候補は破棄されます。") },
            confirmButton = {
                Button(
                    onClick = {
                        onDiscardRegistration()
                        screenName = AppScreen.LOCATIONS.name
                    },
                ) {
                    Text("破棄する")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscardRegistration) {
                    Text("登録を続ける")
                }
            },
        )
    }
    LaunchedEffect(uiState.saveSuccessId) {
        val baseline = saveRequestBaseline
        if (baseline != null && uiState.saveSuccessId > baseline) {
            saveRequestBaseline = null
            if (uiState.form.hasUserAuthoredLocationDraft() || uiState.sharedRegistrationSession != null) {
                return@LaunchedEffect
            }
            val nextIndex = continuousEditIndex + 1
            val next = continuousEditIds.getOrNull(nextIndex)?.let { id -> uiState.locations.firstOrNull { it.id == id } }
            if (next != null) {
                continuousEditIndex = nextIndex
                onEdit(next)
                navigate(AppScreen.LOCATION_EDIT)
            } else {
                continuousEditIds = emptyList()
                continuousEditIndex = 0
                navigate(AppScreen.LOCATIONS)
            }
        }
    }

    if (showRepairDialog) {
        AlertDialog(
            onDismissRequest = { showRepairDialog = false },
            title = { Text("監視を修復しますか？") },
            text = {
                Text("地点や履歴は削除されません。有効地点の監視を登録し直すため、滞在時間の判定は再び最初から始まる場合があります。")
            },
            confirmButton = {
                Button(onClick = {
                    showRepairDialog = false
                    onRestoreGeofences()
                }) { Text("修復する") }
            },
            dismissButton = { TextButton(onClick = { showRepairDialog = false }) { Text("キャンセル") } },
        )
    }

    when (screen) {
        AppScreen.LOCATIONS -> LocationsHomeScreen(
            uiState = uiState,
            query = locationQuery,
            onQueryChange = { locationQuery = it },
            sortMode = LocationSortMode.valueOf(locationSortName),
            onSortModeChange = { locationSortName = it.name },
            listState = locationListState,
            showExpired = showExpiredLocations,
            onShowExpiredChange = { showExpiredLocations = it },
            expandedLocationIds = expandedLocationIds.toSet(),
            onExpandedLocationIdsChange = { expandedLocationIds = ArrayList(it) },
            onNavigate = ::navigate,
            onEdit = {
                onEdit(it)
                navigate(AppScreen.LOCATION_EDIT)
            },
            onDelete = onDelete,
            onDeleteSelected = onDeleteSelected,
            onSetLocationsEnabled = onSetLocationsEnabled,
            onClearSnooze = onClearSnooze,
            onStartContinuousEdit = { locations ->
                if (locations.isNotEmpty()) {
                    continuousEditIds = locations.map(SavedLocation::id)
                    continuousEditIndex = 0
                    onEdit(locations.first())
                    navigate(AppScreen.LOCATION_EDIT)
                }
            },
            onFormChange = onFormChange,
            onFindNearbySavedLocations = onFindNearbySavedLocations,
            onCloseNearbySavedLocations = onCloseNearbySavedLocations,
            onOpenSavedLocationMap = onOpenSavedLocationMap,
            mapOnly = mapOnly,
            modifier = modifier,
        )
        AppScreen.SAVED_PLACES_MAP -> SavedPlacesMapScreen(
            locations = uiState.locations.filterNot { it.hasExpired(uiState.periodClock) },
            onBack = { navigate(AppScreen.LOCATIONS) },
            modifier = modifier,
        )
        AppScreen.HISTORY -> MainScaffold(
            selected = AppScreen.HISTORY,
            onNavigate = ::navigate,
            modifier = modifier,
        ) { padding ->
            HistoryScreen(
                histories = uiState.histories,
                filter = uiState.historyFilter,
                onFilterChange = onHistoryFilterChange,
                onDeleteAllHistory = onDeleteAllHistory,
                modifier = Modifier.padding(padding),
            )
        }
        AppScreen.SETTINGS -> MainScaffold(
            selected = AppScreen.SETTINGS,
            onNavigate = ::navigate,
            modifier = modifier,
        ) { padding ->
            SettingsScreen(
                uiState = uiState,
                mapOnly = mapOnly,
                onNavigate = ::navigate,
                modifier = Modifier.padding(padding),
            )
        }
        AppScreen.NOTIFICATIONS -> NotificationSettingsScreen(
            uiState = uiState,
            mapOnly = mapOnly,
            onOpenPresets = { navigate(AppScreen.PRESETS) },
            onSendTestEnterEvent = onSendTestEnterEvent,
            onBack = { navigate(AppScreen.SETTINGS) },
            modifier = modifier,
        )
        AppScreen.DEVICE_STATUS -> DeviceStatusScreen(
            uiState = uiState,
            mapOnly = mapOnly,
            onRefreshPermissions = onRefreshPermissions,
            onPermissionSettingsAction = onPermissionSettingsAction,
            onRegisterGeofences = onRegisterGeofences,
            onRepair = { showRepairDialog = true },
            onBack = ::backFromDeviceStatus,
            modifier = modifier,
        )
        AppScreen.LOCATION_EDIT -> LocationEditScreen(
            uiState = uiState,
            onBack = ::navigateHome,
            onFormChange = onFormChange,
            onApplyPreset = onApplyPreset,
            onSelectSharedPlaceCandidate = onSelectSharedPlaceCandidate,
            onConfirmSharedPlaceCandidateAndSave = {
                saveRequestBaseline = uiState.saveSuccessId
                onConfirmSharedPlaceCandidateAndSave()
            },
            onOpenSharedPlaceMap = onOpenSharedPlaceMap,
            onOpenSharedPlaceQueryMap = onOpenSharedPlaceQueryMap,
            onSearchAddressCandidates = onSearchAddressCandidates,
            onSelectAddressCandidate = onSelectAddressCandidate,
            onSave = {
                saveRequestBaseline = uiState.saveSuccessId
                onSave()
            },
            scrollToSharedPlaceOnError = saveRequestBaseline != null,
            continuousProgress = continuousEditIds.takeIf { it.isNotEmpty() }?.let { continuousEditIndex + 1 to it.size },
            modifier = modifier,
        )
        AppScreen.PRESETS -> PresetSettingsScreen(
            uiState = uiState,
            onBack = { navigate(AppScreen.NOTIFICATIONS) },
            onFormChange = onFormChange,
            onApplyPreset = onApplyPreset,
            onSavePreset = onSavePreset,
            onResetPreset = onResetPreset,
            modifier = modifier,
        )
        AppScreen.DATA -> DataManagementScreen(
            uiState = uiState,
            onBack = { navigate(AppScreen.SETTINGS) },
            onExportJson = onExportJson,
            onExportCsv = onExportCsv,
            onConfirmImport = onConfirmImport,
            onToggleImportCandidate = onToggleImportCandidate,
            onSetAllImportCandidates = onSetAllImportCandidates,
            onCancelImport = onCancelImport,
            modifier = modifier,
        )
    }
}

@Composable
private fun MainScaffold(
    selected: AppScreen,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        bottomBar = { BottomNavigation(selected, onNavigate) },
        content = content,
    )
}

@Composable
private fun BottomNavigation(selected: AppScreen, onNavigate: (AppScreen) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        listOf(
            Triple(AppScreen.LOCATIONS, "地点", Icons.Default.LocationOn),
            Triple(AppScreen.HISTORY, "履歴", Icons.Default.DateRange),
            Triple(AppScreen.SETTINGS, "設定", Icons.Default.Settings),
        ).forEach { (screen, label, icon) ->
            NavigationBarItem(
                selected = selected == screen,
                onClick = { onNavigate(screen) },
                icon = { Icon(icon, contentDescription = null) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun LocationsHomeScreen(
    uiState: LocationsUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    sortMode: LocationSortMode,
    onSortModeChange: (LocationSortMode) -> Unit,
    listState: LazyListState,
    showExpired: Boolean,
    onShowExpiredChange: (Boolean) -> Unit,
    expandedLocationIds: Set<String>,
    onExpandedLocationIdsChange: (Set<String>) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onEdit: (SavedLocation) -> Unit,
    onDelete: (SavedLocation) -> Unit,
    onDeleteSelected: (Set<String>) -> Unit,
    onSetLocationsEnabled: (Set<String>, Boolean) -> Unit,
    onClearSnooze: (String) -> Unit,
    onStartContinuousEdit: (List<SavedLocation>) -> Unit,
    onFormChange: (LocationFormState) -> Unit,
    onFindNearbySavedLocations: () -> Unit,
    onCloseNearbySavedLocations: () -> Unit,
    onOpenSavedLocationMap: (SavedLocation) -> Unit,
    mapOnly: Boolean,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<SavedLocation?>(null) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showBatchDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showAddMethods by rememberSaveable { mutableStateOf(false) }
    val addContext = androidx.compose.ui.platform.LocalContext.current
    val distancesByLocationId = remember(uiState.nearbySearch, uiState.locations) {
        val result = (uiState.nearbySearch as? NearbySearchUiState.Results)?.result
        if (result == null) {
            emptyMap()
        } else {
            val candidatesById = result.candidates.associateBy { it.location.id }
            val origin = result.currentLocation
            uiState.locations.associate { location ->
                val cached = candidatesById[location.id]
                val distance = if (cached != null &&
                    cached.location.latitude == location.latitude &&
                    cached.location.longitude == location.longitude
                ) {
                    cached.distanceMeters
                } else {
                    com.chikabell.app.geofence.DistanceCalculator.distanceMeters(
                        origin.latitude, origin.longitude, location.latitude, location.longitude,
                    )
                }
                location.id to distance
            }
        }
    }
    val expiredCount = uiState.locations.count { it.hasExpired(uiState.periodClock) }
    val filtered = remember(uiState.locations, query, sortMode, distancesByLocationId, showExpired, uiState.periodClock) {
        val normalizedQuery = TagRules.normalize(query)
        val tagOnly = query.trim().startsWith("#")
        val matchingLocations = uiState.locations
            .filter { it.hasExpired(uiState.periodClock) == showExpired }
            .filter { location ->
                query.isBlank() ||
                    if (tagOnly) {
                        location.tags.any { tag -> tag.normalizedName.contains(normalizedQuery) }
                    } else {
                        location.name.contains(query, true) ||
                            location.message.contains(query, true) ||
                            location.tags.any { tag -> tag.normalizedName.contains(normalizedQuery) || tag.name.contains(query, true) }
                    }
            }
        sortSavedLocations(matchingLocations, sortMode, distancesByLocationId)
    }
    val tagSuggestions = remember(uiState.tags, query) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            emptyList()
        } else {
            val normalizedQuery = TagRules.normalize(trimmed)
            uiState.tags
                .filter { tag -> trimmed == "#" || tag.normalizedName.contains(normalizedQuery) || tag.name.contains(trimmed.removePrefix("#"), true) }
                .take(8)
        }
    }
    val existingLocationIds = remember(uiState.locations) { uiState.locations.mapTo(mutableSetOf(), SavedLocation::id) }
    LaunchedEffect(existingLocationIds) {
        val retained = retainExistingLocationDetailsExpansion(expandedLocationIds, existingLocationIds)
        if (retained != expandedLocationIds) onExpandedLocationIdsChange(retained)
    }

    pendingDelete?.let { location ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("「${location.name}」を削除しますか？") },
            text = { Text("地点は一覧と監視対象から削除されます。保存済みの通知履歴は残ります。") },
            confirmButton = {
                Button(onClick = {
                    pendingDelete = null
                    onDelete(location)
                }) { Text("削除") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("キャンセル") } },
        )
    }
    if (showBatchDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteDialog = false },
            title = { Text("${selectedIds.size}件を削除しますか？") },
            text = { Text("選択した地点は一覧と監視対象から削除されます。通知履歴は残ります。") },
            confirmButton = {
                Button(onClick = {
                    showBatchDeleteDialog = false
                    onDeleteSelected(selectedIds)
                    selectedIds = emptySet()
                }) { Text("まとめて削除") }
            },
            dismissButton = { TextButton(onClick = { showBatchDeleteDialog = false }) { Text("キャンセル") } },
        )
    }
    if (showAddMethods) AddLocationMethodsSheet(
        onDismiss = { showAddMethods = false },
        onAi = {
            showAddMethods = false
            addContext.startActivity(android.content.Intent(addContext, com.chikabell.app.ai.AiSearchActivity::class.java))
        },
        onManual = {
            showAddMethods = false
            onFormChange(LocationFormState())
            onNavigate(AppScreen.LOCATION_EDIT)
        },
        onImport = {
            showAddMethods = false
            com.chikabell.app.importexport.LocationImportActivity.open(addContext)
        },
    )
    Scaffold(
        modifier = modifier,
        bottomBar = { BottomNavigation(AppScreen.LOCATIONS, onNavigate) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                modifier = Modifier.semantics { contentDescription = "地点を追加" },
                onClick = { showAddMethods = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("地点を追加") },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    if (selectedIds.isEmpty()) "登録地点" else "${selectedIds.size}件を選択中",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (selectedIds.isEmpty()) {
                    if (!mapOnly) MonitoringSummary(uiState, onOpenSettings = { onNavigate(AppScreen.DEVICE_STATUS) })
                    IconButton(onClick = { onNavigate(AppScreen.SETTINGS) }) {
                        Icon(Icons.Default.Settings, contentDescription = "設定")
                    }
                } else {
                    TextButton(onClick = { selectedIds = emptySet() }) { Text("解除") }
                }
            }
            if (selectedIds.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!mapOnly) OutlinedButton(onClick = { onSetLocationsEnabled(selectedIds, true); selectedIds = emptySet() }) { Text("有効にする") }
                    if (!mapOnly) OutlinedButton(onClick = { onSetLocationsEnabled(selectedIds, false); selectedIds = emptySet() }) { Text("無効にする") }
                    OutlinedButton(onClick = {
                        onStartContinuousEdit(uiState.locations.filter { it.id in selectedIds })
                        selectedIds = emptySet()
                    }) { Text("連続編集") }
                    OutlinedButton(onClick = { showBatchDeleteDialog = true }) { Text("削除") }
                }
            }
            uiState.registrationMessage?.let { message -> FeedbackText(message) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        modifier = Modifier.weight(1f),
                        value = query,
                        onValueChange = onQueryChange,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        label = { Text("地点名・メモ・タグで検索") },
                        singleLine = true,
                    )
                    OutlinedButton(
                        onClick = {
                            val nextMode = sortMode.next().let { if (mapOnly && it == LocationSortMode.DISTANCE) it.next() else it }
                            onSortModeChange(nextMode)
                            if (nextMode == LocationSortMode.DISTANCE) {
                                onFindNearbySavedLocations()
                            } else if (sortMode == LocationSortMode.DISTANCE) {
                                onCloseNearbySavedLocations()
                            }
                        },
                    ) {
                        Text(
                            if (sortMode == LocationSortMode.DISTANCE && uiState.nearbySearch is NearbySearchUiState.Loading) {
                                "距離取得中"
                            } else {
                                sortMode.label
                            },
                        )
                    }
                }
                if (tagSuggestions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tagSuggestions.forEach { tag ->
                            AssistChip(
                                onClick = { onQueryChange("#${tag.name}") },
                                label = { Text("#${tag.name} ${tag.usageCount}件") },
                            )
                        }
                    }
                }
            }
            if ((expiredCount > 0 || showExpired) && selectedIds.isEmpty()) {
                TextButton(onClick = { onShowExpiredChange(!showExpired); onExpandedLocationIdsChange(emptySet()) }) {
                    Text(if (showExpired) "通常の地点に戻る" else "終了した地点（${expiredCount}件）")
                }
            }
            if (!showExpired && uiState.locations.any { !it.hasExpired(uiState.periodClock) } && selectedIds.isEmpty()) {
                TextButton(onClick = { onNavigate(AppScreen.SAVED_PLACES_MAP) }) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.saved_places_map_open))
                }
            }
            if (sortMode == LocationSortMode.DISTANCE) {
                when (val nearbySearch = uiState.nearbySearch) {
                    NearbySearchUiState.Hidden,
                    NearbySearchUiState.Loading,
                    -> Unit
                    NearbySearchUiState.PermissionRequired -> FeedbackText("距離順には位置情報の権限が必要です")
                    NearbySearchUiState.LocationServicesDisabled -> FeedbackText("距離順には端末の位置情報をONにしてください")
                    NearbySearchUiState.LocationUnavailable -> FeedbackText("現在地を取得できませんでした。再度、距離順を選び直してください")
                    NearbySearchUiState.NoSavedLocations -> Unit
                    is NearbySearchUiState.Results -> {
                        Text(
                            if (nearbySearch.result.lowAccuracy) {
                                "現在地の精度が低いため、直線距離は大まかな目安です"
                            } else {
                                "現在地からの概算直線距離で並べています"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            if (showExpired) "表示する終了地点はありません" else if (uiState.locations.isEmpty()) "地点はまだ登録されていません" else "表示する地点はありません",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(vertical = 32.dp),
                        )
                    }
                } else {
                    items(filtered, key = SavedLocation::id) { location ->
                        LocationListRow(
                            location = location,
                            distanceMeters = if (sortMode == LocationSortMode.DISTANCE) distancesByLocationId[location.id] else null,
                            selected = location.id in selectedIds,
                            detailsExpanded = location.id in expandedLocationIds,
                            onSelectedChange = { selected ->
                                selectedIds = if (selected) selectedIds + location.id else selectedIds - location.id
                            },
                            onToggleDetails = {
                                onExpandedLocationIdsChange(toggleLocationDetailsExpansion(expandedLocationIds, location.id))
                            },
                            onEnabledChange = { enabled -> onSetLocationsEnabled(setOf(location.id), enabled) },
                            onClearSnooze = { onClearSnooze(location.id) },
                            onEdit = { onEdit(location) },
                            onDelete = { pendingDelete = location },
                            onOpenMap = { onOpenSavedLocationMap(location) },
                            showMonitoring = !mapOnly,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AddLocationMethodsSheet(onDismiss: () -> Unit, onAi: () -> Unit, onManual: () -> Unit, onImport: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("地点の追加方法", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            AddLocationMethod("AIで探す", "探したい場所や条件から候補を見つけます", onAi)
            AddLocationMethod("自分で入力する", "場所の名前・住所・位置を入力して追加します", onManual)
            AddLocationMethod("JSON・CSVから追加", "コピーしたJSONや地点ファイルを取り込みます", onImport)
        }
    }
}

@Composable
private fun AddLocationMethod(title: String, description: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NearbySavedLocationsSheet(
    searchState: NearbySearchUiState,
    selectedFilter: NearbyDistanceFilter,
    onFilterChange: (NearbyDistanceFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("近くの登録地点", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("現在地からの概算直線距離です。経路距離や移動時間ではありません。")
            when (searchState) {
                NearbySearchUiState.Hidden -> Unit
                NearbySearchUiState.Loading -> Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("現在地を取得中です")
                }
                NearbySearchUiState.PermissionRequired -> NearbySearchMessage(
                    "正確な位置情報の権限が必要です。設定画面から許可してください。",
                )
                NearbySearchUiState.LocationServicesDisabled -> NearbySearchMessage(
                    "端末の位置情報サービスがOFFです。ONにしてからもう一度お試しください。",
                )
                NearbySearchUiState.LocationUnavailable -> NearbySearchMessage(
                    "有効な現在地を取得できませんでした。屋外などで再度お試しください。",
                )
                NearbySearchUiState.NoSavedLocations -> NearbySearchMessage("登録地点がありません。")
                is NearbySearchUiState.Results -> {
                    if (searchState.result.lowAccuracy) {
                        Text(
                            "位置精度が低いため、距離は大まかな目安です。",
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            NearbyDistanceFilter.WITHIN_1_KM to "1km以内",
                            NearbyDistanceFilter.WITHIN_5_KM to "5km以内",
                            NearbyDistanceFilter.ALL to "すべて",
                        ).forEach { (filter, label) ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { onFilterChange(filter) },
                                label = { Text(label) },
                            )
                        }
                    }
                    val selection = selectNearbyCandidates(searchState.result.candidates, selectedFilter)
                    if (selection.showingFarFallback) {
                        Text("5km以内に候補がないため、5kmより遠い最寄り地点を表示します。")
                    } else if (selection.candidates.isEmpty()) {
                        NearbySearchMessage("指定した距離内に登録地点がありません。")
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(selection.candidates, key = { it.location.id }) { candidate ->
                            NearbySavedLocationRow(candidate)
                        }
                    }
                }
            }
            TextButton(modifier = Modifier.align(Alignment.End), onClick = onDismiss) { Text("閉じる") }
        }
    }
}

@Composable
private fun NearbySearchMessage(message: String) {
    Text(message, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
}

@Composable
private fun NearbySavedLocationRow(candidate: NearbySavedLocationCandidate) {
    val location = candidate.location
    val status = when {
        !location.enabled -> "通知オフ"
        location.registrationStatus == RegistrationStatus.ERROR -> "監視登録エラー"
        location.registrationStatus == RegistrationStatus.REGISTERED -> "通知有効"
        else -> "監視準備中"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    location.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(12.dp))
                Text(formatApproxStraightLineDistance(candidate.distanceMeters), fontWeight = FontWeight.Bold)
            }
            if (location.message.isNotBlank()) {
                Text(location.message, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (location.tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    location.tags.forEach { tag -> Text("#${tag.name}", style = MaterialTheme.typography.labelMedium) }
                }
            }
            Text("$status ・ 通知半径 ${location.radiusMeters}m ・ 直線距離", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MonitoringSummary(uiState: LocationsUiState, onOpenSettings: () -> Unit) {
    val enabled = uiState.locations.count { it.enabled && it.isWithinNotificationPeriod(uiState.periodClock) }
    val registered = uiState.locations.count { it.enabled && it.isWithinNotificationPeriod(uiState.periodClock) && it.registrationStatus == RegistrationStatus.REGISTERED }
    val hasError = uiState.locations.any { it.enabled && it.isWithinNotificationPeriod(uiState.periodClock) && it.registrationStatus == RegistrationStatus.ERROR }
    if (enabled == 0) return
    val required = uiState.permissionSnapshot?.let {
        permissionSettingsPresentation(it, uiState.backgroundRestriction)
            .items.firstOrNull { item -> item.health == PermissionSettingHealth.ACTION_REQUIRED }
    }
    val label = when {
        required != null -> "${required.title}：要確認"
        hasError -> "監視エラー：詳細"
        registered < enabled -> "監視準備 $registered/$enabled 件"
        else -> "監視中 $registered 件"
    }
    TextButton(onClick = onOpenSettings) {
        Text(
            label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (hasError || required != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
@Composable
internal fun LocationListRow(
    location: SavedLocation,
    distanceMeters: Float?,
    selected: Boolean,
    detailsExpanded: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    onToggleDetails: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onClearSnooze: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenMap: () -> Unit,
    showMonitoring: Boolean = true,
) {
    var menuOpen by rememberSaveable(location.id) { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = onSelectedChange,
                modifier = Modifier.padding(end = 4.dp).semantics { contentDescription = "${location.name}を選択" },
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(
                            onClickLabel = if (detailsExpanded) "詳細を非表示" else "詳細を表示",
                            onClick = onToggleDetails,
                        )
                        .semantics(mergeDescendants = true) {
                            contentDescription = if (detailsExpanded) {
                                "${location.name}の詳細を非表示"
                            } else {
                                "${location.name}の詳細を表示"
                            }
                            stateDescription = if (detailsExpanded) "展開中" else "折りたたみ中"
                        }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            location.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (showMonitoring && !location.enabled) {
                            Text(
                                "通知オフ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = if (detailsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                        )
                    }
                    NotificationPeriod.parse(location.periodSpec)?.let { period ->
                        val now = System.currentTimeMillis()
                        val state = when {
                            now < period.start -> "開始前"
                            now >= period.endExclusive -> "終了"
                            else -> "期間限定"
                        }
                        Text("$state：${period.first} ～ ${period.last}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (location.message.isNotBlank()) {
                        Text(
                            location.message,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (detailsExpanded) {
                    TextButton(onClick = onOpenMap) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.saved_location_show_on_map))
                    }
                    if (showMonitoring) LocationNotificationSummary(location = location)
                    if (showMonitoring && location.enabled && location.registrationStatus == RegistrationStatus.ERROR) {
                        Text(
                            location.registrationLabel(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (location.nearbyState == NearbyState.SNOOZED &&
                    (location.snoozedUntil ?: 0L) > System.currentTimeMillis()
                ) {
                    Text(
                        "12時間休止中",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (location.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        location.tags.forEach { tag ->
                            CompactLocationTag(name = tag.name)
                        }
                    }
                }
                distanceMeters?.let {
                    Text(
                        "直線 ${formatApproxStraightLineDistance(it)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (showMonitoring) {
                Switch(
                    checked = location.enabled,
                    onCheckedChange = onEnabledChange,
                    modifier = Modifier.semantics { contentDescription = "${location.name}を${if (location.enabled) "無効" else "有効"}にする" },
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, contentDescription = "地点メニュー") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (location.nearbyState == NearbyState.SNOOZED) {
                        DropdownMenuItem(
                            text = { Text("12時間休止を解除") },
                            onClick = { menuOpen = false; onClearSnooze() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("編集") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = { menuOpen = false; onEdit() },
                    )
                    DropdownMenuItem(
                        text = { Text("削除") },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun CompactLocationTag(name: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = "#$name",
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LocationNotificationSummary(location: SavedLocation) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "通知距離: ${location.radiusMeters}m　再通知: 十分に退出後",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            location.lastVerificationReason?.let { reason ->
                Text(
                    text = "直近判定: $reason",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            location.lastVerificationAt?.let {
                Text("最終検証状態更新: ${formatEventTime(it)}", style = MaterialTheme.typography.labelSmall)
            }
            location.lastValidLocationAt?.let {
                Text("最終有効測位: ${formatEventTime(it)}", style = MaterialTheme.typography.labelSmall)
            }
            location.lastEventAt?.let {
                Text("最終ジオフェンスイベント: ${formatEventTime(it)}", style = MaterialTheme.typography.labelSmall)
            }
            location.lastSuppressionReason?.let {
                Text("直近抑制・破棄: $it", style = MaterialTheme.typography.labelSmall, maxLines = 2)
            }
            if (location.lastAccuracyMeters != null || location.lastSpeedMetersPerSecond != null) {
                val accuracy = location.lastAccuracyMeters?.let { "accuracy ${it.toInt()}m" } ?: "accuracy不明"
                val speed = location.lastSpeedMetersPerSecond?.let { "速度 ${"%.1f".format(it)}m/s" } ?: "速度不明"
                Text("$accuracy / $speed", style = MaterialTheme.typography.labelSmall)
            }
            location.snoozedUntil?.takeIf { it > System.currentTimeMillis() }?.let {
                Text("休止期限: ${formatEventTime(it)}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun LocationEditScreen(
    uiState: LocationsUiState,
    onBack: () -> Unit,
    onFormChange: (LocationFormState) -> Unit,
    onApplyPreset: (String) -> Unit,
    onSelectSharedPlaceCandidate: (Int) -> Unit,
    onConfirmSharedPlaceCandidateAndSave: () -> Unit,
    onOpenSharedPlaceMap: () -> Unit,
    onOpenSharedPlaceQueryMap: () -> Unit,
    onSearchAddressCandidates: () -> Unit,
    onSelectAddressCandidate: (Int) -> Unit,
    onSave: () -> Unit,
    scrollToSharedPlaceOnError: Boolean,
    continuousProgress: Pair<Int, Int>?,
    modifier: Modifier = Modifier,
) {
    val form = uiState.form
    val presentation = locationRegistrationPresentation(uiState)
    val blockReason = locationSaveBlockReason(
        form = form,
        place = uiState.sharedPlace,
        candidateConfirmed = uiState.sharedPlaceCandidateConfirmed,
        coordinatesManuallyEdited = uiState.sharedPlaceCoordinatesManuallyEdited,
    )
    val disclosureKey = uiState.sharedRegistrationSession?.sessionId
        ?: uiState.editingLocation?.id
        ?: "new-location"
    var extrasExpanded by rememberSaveable(disclosureKey) { mutableStateOf(false) }
    var coordinatesExpanded by rememberSaveable(disclosureKey) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val firstItemIndex = if (continuousProgress == null) 0 else 1
    val validationSections = locationFormSectionsForValidation(
        validationMessage = uiState.validationMessage,
        blockReason = if (uiState.validationMessage == null) null else blockReason,
    )
    val isSharedLocationRecovery = presentation.mode == LocationRegistrationMode.NEEDS_LOCATION &&
        (uiState.sharedPlace != null || uiState.sharedRegistrationSession != null)
    val showCoordinateDisclosure = !isSharedLocationRecovery
    LaunchedEffect(
        scrollToSharedPlaceOnError,
        uiState.validationMessage,
        uiState.sharedPlace?.failureReason,
        disclosureKey,
    ) {
        if (uiState.validationMessage != null) {
            if (
                LocationFormSection.DETAILS in validationSections ||
                LocationFormSection.NOTIFICATION in validationSections
            ) {
                extrasExpanded = true
            }
            if (showCoordinateDisclosure && LocationFormSection.COORDINATES in validationSections) {
                coordinatesExpanded = true
            }
            val targetIndex = when {
                LocationFormSection.NAME in validationSections -> firstItemIndex
                LocationFormSection.DETAILS in validationSections ||
                    LocationFormSection.NOTIFICATION in validationSections -> firstItemIndex + 1
                showCoordinateDisclosure && LocationFormSection.COORDINATES in validationSections -> firstItemIndex + 2
                else -> firstItemIndex
            }
            listState.animateScrollToItem(targetIndex)
        } else if (scrollToSharedPlaceOnError && uiState.sharedPlace?.failureReason != null) {
            listState.animateScrollToItem(firstItemIndex)
        }
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.editingLocation == null) "地点を追加" else "地点を編集") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る") } },
                actions = {
                    Button(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 0.dp, minHeight = 48.dp)
                            .heightIn(min = 48.dp)
                            .semantics { stateDescription = presentation.topSaveStateDescription },
                        enabled = presentation.topSaveEnabled,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        onClick = onSave,
                    ) {
                        Text(if (uiState.isSaving) "保存中" else "保存")
                    }
                },
            )
        },
    ) { padding ->
        val tagQuery = form.tagInput.trim()
        val tagSuggestions = remember(uiState.tags, form.tags, tagQuery) {
            val normalizedQuery = TagRules.normalize(tagQuery)
            if (tagQuery.any { it == ',' || it == '，' }) return@remember emptyList()
            uiState.tags
                .filter { tag ->
                    form.tags.none { selected -> TagRules.normalize(selected) == tag.normalizedName } &&
                        (tagQuery == "#" || tagQuery.isBlank() || tag.normalizedName.contains(normalizedQuery) || tag.name.contains(tagQuery.removePrefix("#"), true))
                }
                .take(8)
        }
        val pendingTags = remember(form.tags, form.tagInput) { TagRules.mergeInput(form.tags, form.tagInput) }
        val tooManyTags = pendingTags.size > TagRules.MAX_TAGS_PER_LOCATION
        fun addTag(raw: String) {
            val tag = TagRules.cleanDisplayName(raw)
            if (tag.isBlank()) return
            if (form.tags.size >= TagRules.MAX_TAGS_PER_LOCATION) return
            val next = TagRules.sanitizeNames(form.tags + tag)
            onFormChange(form.copy(tags = next, tagInput = ""))
        }
        fun removeTag(name: String) {
            onFormChange(form.copy(tags = form.tags.filterNot { TagRules.normalize(it) == TagRules.normalize(name) }))
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            state = listState,
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            continuousProgress?.let { (current, total) ->
                item { Text("連続編集 $current/$total 件目", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LocationPositionSection(
                        uiState = uiState,
                        presentation = presentation,
                        nameValidationMessage = uiState.validationMessage.takeIf {
                            LocationFormSection.NAME in validationSections
                        },
                        validationMessage = uiState.validationMessage.takeIf {
                            validationSections.isEmpty() ||
                                (!showCoordinateDisclosure && LocationFormSection.COORDINATES in validationSections)
                        },
                        onFormChange = onFormChange,
                        onSelectCandidate = onSelectSharedPlaceCandidate,
                        onConfirmAndSave = onConfirmSharedPlaceCandidateAndSave,
                        onOpenMap = onOpenSharedPlaceMap,
                        onOpenQueryMap = onOpenSharedPlaceQueryMap,
                        onSearchAddressCandidates = onSearchAddressCandidates,
                        onSelectAddressCandidate = onSelectAddressCandidate,
                    )
                    NotificationPeriodFields(form, onFormChange, !uiState.isSaving)
                }
            }
            item {
                RegistrationDisclosure(
                    title = "メモ・タグ・通知条件",
                    icon = null,
                    expanded = extrasExpanded,
                    enabled = !uiState.isSaving,
                    onToggle = { extrasExpanded = !extrasExpanded },
                ) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = form.message,
                        onValueChange = { onFormChange(form.copy(message = it)) },
                        label = { Text("メモ（任意）") },
                        minLines = 2,
                        enabled = !uiState.isSaving,
                    )
                    Text("タグ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    if (form.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            form.tags.forEach { tag ->
                                AssistChip(
                                    onClick = { removeTag(tag) },
                                    label = { Text("#$tag ×") },
                                    enabled = !uiState.isSaving,
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = form.tagInput,
                        onValueChange = { onFormChange(form.copy(tagInput = it.take(TagRules.MAX_TAG_INPUT_LENGTH))) },
                        label = { Text("タグ（コンマ区切り）") },
                        singleLine = true,
                        isError = tooManyTags,
                        supportingText = {
                            Text(if (tooManyTags) {
                                "タグは1地点に${TagRules.MAX_TAGS_PER_LOCATION}個までです"
                            } else {
                                "例：会社, 買い物，旅行（半角・全角コンマ。#は不要）"
                            })
                        },
                        enabled = !uiState.isSaving,
                    )
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = !uiState.isSaving &&
                            pendingTags.size > form.tags.size && !tooManyTags,
                        onClick = { onFormChange(form.copy(tags = pendingTags, tagInput = "")) },
                    ) { Text("追加") }
                    if (tagSuggestions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            tagSuggestions.forEach { tag ->
                                AssistChip(
                                    onClick = { addTag(tag.name) },
                                    label = { Text("#${tag.name} ${tag.usageCount}件") },
                                    enabled = !uiState.isSaving,
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("この地点を有効にする")
                            Text("無効にすると監視対象から外れます", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = form.enabled,
                            onCheckedChange = { onFormChange(form.copy(enabled = it)) },
                            enabled = !uiState.isSaving,
                        )
                    }
                    Text("移動手段（テンプレ）", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.presets.forEach { preset ->
                            FilterChip(
                                selected = uiState.selectedPresetId == preset.id,
                                onClick = { onApplyPreset(preset.id) },
                                label = { Text(preset.name) },
                                enabled = !uiState.isSaving,
                            )
                        }
                    }
                    Text("再通知は0.5時間単位で指定できます", style = MaterialTheme.typography.bodySmall)
                    NotificationSettingsFields(
                        form = form,
                        onFormChange = onFormChange,
                        enabled = !uiState.isSaving,
                    )
                    if (
                        LocationFormSection.DETAILS in validationSections ||
                        LocationFormSection.NOTIFICATION in validationSections
                    ) {
                        InlineValidationMessage(uiState.validationMessage.orEmpty())
                    }
                }
            }
            if (showCoordinateDisclosure) item {
                RegistrationDisclosure(
                    title = "緯度・経度を確認",
                    icon = Icons.Default.LocationOn,
                    expanded = coordinatesExpanded,
                    enabled = !uiState.isSaving,
                    onToggle = { coordinatesExpanded = !coordinatesExpanded },
                ) {
                    val fontScale = LocalDensity.current.fontScale
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val latitudeIsError = form.latitude.isNotBlank() &&
                            (form.latitude.toDoubleOrNull()?.takeIf { it.isFinite() && it in -90.0..90.0 } == null)
                        val longitudeIsError = form.longitude.isNotBlank() &&
                            (form.longitude.toDoubleOrNull()?.takeIf { it.isFinite() && it in -180.0..180.0 } == null)
                        if (shouldStackCoordinateFields(maxWidth.value, fontScale)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumberField(
                                    form.latitude,
                                    { onFormChange(form.copy(latitude = it)) },
                                    "緯度",
                                    Modifier.fillMaxWidth(),
                                    isError = latitudeIsError,
                                    supportingMessage = "入力範囲: -90〜90",
                                    enabled = !uiState.isSaving,
                                )
                                NumberField(
                                    form.longitude,
                                    { onFormChange(form.copy(longitude = it)) },
                                    "経度",
                                    Modifier.fillMaxWidth(),
                                    isError = longitudeIsError,
                                    supportingMessage = "入力範囲: -180〜180",
                                    enabled = !uiState.isSaving,
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                NumberField(
                                    form.latitude,
                                    { onFormChange(form.copy(latitude = it)) },
                                    "緯度",
                                    Modifier.weight(1f),
                                    isError = latitudeIsError,
                                    supportingMessage = "入力範囲: -90〜90",
                                    enabled = !uiState.isSaving,
                                )
                                NumberField(
                                    form.longitude,
                                    { onFormChange(form.copy(longitude = it)) },
                                    "経度",
                                    Modifier.weight(1f),
                                    isError = longitudeIsError,
                                    supportingMessage = "入力範囲: -180〜180",
                                    enabled = !uiState.isSaving,
                                )
                            }
                        }
                    }
                    if (LocationFormSection.COORDINATES in validationSections) {
                        InlineValidationMessage(uiState.validationMessage.orEmpty())
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationSettingsFields(
    form: LocationFormState,
    onFormChange: (LocationFormState) -> Unit,
    enabled: Boolean = true,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (shouldUseSingleRowNotificationSettings(maxWidth.value, fontScale)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(form.radiusMeters, { onFormChange(form.copy(radiusMeters = it)) }, "半径m", Modifier.weight(1f), enabled = enabled)
                NumberField(form.loiteringDelaySeconds, { onFormChange(form.copy(loiteringDelaySeconds = it)) }, "滞在秒", Modifier.weight(1f), enabled = enabled)
                NumberField(form.cooldownHours, { onFormChange(form.copy(cooldownHours = it)) }, "再通知h", Modifier.weight(1f), enabled = enabled)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(form.radiusMeters, { onFormChange(form.copy(radiusMeters = it)) }, "半径m", Modifier.weight(1f), enabled = enabled)
                    NumberField(form.loiteringDelaySeconds, { onFormChange(form.copy(loiteringDelaySeconds = it)) }, "滞在秒", Modifier.weight(1f), enabled = enabled)
                }
                NumberField(
                    form.cooldownHours,
                    { onFormChange(form.copy(cooldownHours = it)) },
                    "再通知h",
                    Modifier.fillMaxWidth(),
                    enabled = enabled,
                )
            }
        }
    }
}

@Composable
private fun LocationPositionSection(
    uiState: LocationsUiState,
    presentation: LocationRegistrationPresentation,
    nameValidationMessage: String?,
    validationMessage: String?,
    onFormChange: (LocationFormState) -> Unit,
    onSelectCandidate: (Int) -> Unit,
    onConfirmAndSave: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenQueryMap: () -> Unit,
    onSearchAddressCandidates: () -> Unit,
    onSelectAddressCandidate: (Int) -> Unit,
) {
    val place = uiState.sharedPlace
    val candidateChoices = place?.candidates
        .orEmpty()
        .mapIndexed { index, candidate -> index to candidate }
        .distinctBy { (_, candidate) ->
            "${"%.5f".format(Locale.US, candidate.latitude)}|${"%.5f".format(Locale.US, candidate.longitude)}"
        }
    val hasAlternatives = candidateChoices.size > 1 || uiState.addressCandidates.size > 1
    val recoveryCandidateCount = candidateChoices.size + uiState.addressCandidates.size
    var showAlternatives by rememberSaveable(place?.sourceUrl, place?.selectedCandidateIndex) {
        mutableStateOf(false)
    }
    val registrationKey = uiState.sharedRegistrationSession?.sessionId
        ?: uiState.editingLocation?.id
        ?: "new-location"
    var editingName by rememberSaveable(registrationKey) { mutableStateOf(uiState.form.name.isBlank()) }
    var showAddressSearch by rememberSaveable(registrationKey) {
        mutableStateOf(recoveryCandidateCount == 0)
    }
    LaunchedEffect(nameValidationMessage) {
        if (nameValidationMessage != null) editingName = true
    }
    LaunchedEffect(recoveryCandidateCount) {
        if (recoveryCandidateCount > 0) showAddressSearch = false
    }
    val isSharedRegistration = place != null || uiState.sharedRegistrationSession != null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (presentation.mode) {
                LocationRegistrationMode.RESOLVING -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("位置を確認しています", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text(presentation.guidance, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    EditableRegistrationNameCard(
                        name = uiState.form.name,
                        editing = editingName,
                        showSharedHeading = isSharedRegistration,
                        enabled = !uiState.isSaving,
                        validationMessage = nameValidationMessage,
                        onStartEditing = { editingName = true },
                        onFinishEditing = { editingName = false },
                        onNameChange = { onFormChange(uiState.form.copy(name = it)) },
                    )
                }

                LocationRegistrationMode.NEEDS_CONFIRMATION -> {
                    Text("この場所で合っていますか？", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    EditableRegistrationNameCard(
                        name = uiState.form.name,
                        editing = editingName,
                        showSharedHeading = isSharedRegistration,
                        enabled = !uiState.isSaving,
                        validationMessage = nameValidationMessage,
                        onStartEditing = { editingName = true },
                        onFinishEditing = { editingName = false },
                        onNameChange = { onFormChange(uiState.form.copy(name = it)) },
                    )
                    CandidateRadioCard(
                        label = presentation.candidateAddress ?: presentation.candidateTitle,
                        selected = true,
                        enabled = !uiState.isSaving,
                        onSelect = null,
                        mapActionLabel = presentation.mapActionLabel,
                        mapEnabled = !uiState.isSaving,
                        onMap = onOpenMap,
                    )
                    Text(
                        presentation.guidance,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        enabled = !uiState.isSaving,
                        onClick = onConfirmAndSave,
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (uiState.isSaving) "保存中" else "この位置で登録する")
                    }
                    Text(
                        "この位置を確定すると保存されます",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (hasAlternatives) {
                        TextButton(
                            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
                            enabled = !uiState.isSaving,
                            onClick = { showAlternatives = !showAlternatives },
                        ) {
                            Text(if (showAlternatives) "候補を閉じる" else "候補を選び直す")
                        }
                    }
                    if (showAlternatives) {
                        candidateChoices.forEachIndexed { displayIndex, (sourceIndex, candidate) ->
                            CandidateRadioRow(
                                label = "候補${displayIndex + 1}・${candidate.userFacingSource}",
                                supportingText = "${candidate.latitude}, ${candidate.longitude}",
                                selected = sourceIndex == place?.selectedCandidateIndex,
                                enabled = !uiState.isSaving,
                                onSelect = {
                                    if (sourceIndex != place?.selectedCandidateIndex) {
                                        showAlternatives = false
                                        onSelectCandidate(sourceIndex)
                                    }
                                },
                            )
                        }
                        uiState.addressCandidates.forEachIndexed { index, candidate ->
                            val isSelected = uiState.form.latitude.toDoubleOrNull() == candidate.latitude &&
                                uiState.form.longitude.toDoubleOrNull() == candidate.longitude
                            CandidateRadioRow(
                                label = candidate.label,
                                selected = isSelected,
                                enabled = !uiState.isSaving,
                                onSelect = {
                                    if (!isSelected) {
                                        showAlternatives = false
                                        onSelectAddressCandidate(index)
                                    }
                                }
                            )
                        }
                    }
                }

                LocationRegistrationMode.NEEDS_LOCATION -> {
                    Text("位置を確認してください", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(presentation.guidance, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    EditableRegistrationNameCard(
                        name = uiState.form.name,
                        editing = editingName,
                        showSharedHeading = isSharedRegistration,
                        enabled = !uiState.isSaving,
                        validationMessage = nameValidationMessage,
                        onStartEditing = { editingName = true },
                        onFinishEditing = { editingName = false },
                        onNameChange = { onFormChange(uiState.form.copy(name = it)) },
                    )
                    if (recoveryCandidateCount > 0) {
                        Text(
                            "確認する候補を選択（${recoveryCandidateCount}件）",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        candidateChoices.forEachIndexed { displayIndex, (sourceIndex, candidate) ->
                            CandidateRadioCard(
                                label = "候補${displayIndex + 1}・${candidate.userFacingSource}",
                                selected = sourceIndex == place?.selectedCandidateIndex,
                                enabled = !uiState.isSaving,
                                onSelect = { onSelectCandidate(sourceIndex) },
                                mapActionLabel = "選択した候補をGoogleマップで確認",
                                mapEnabled = false,
                                onMap = null,
                            )
                        }
                        uiState.addressCandidates.forEachIndexed { index, candidate ->
                            CandidateRadioCard(
                                label = candidate.label,
                                selected = false,
                                enabled = !uiState.isSaving,
                                onSelect = { onSelectAddressCandidate(index) },
                                mapActionLabel = "選択した候補をGoogleマップで確認",
                                mapEnabled = false,
                                onMap = null,
                            )
                        }
                        TextButton(
                            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
                            enabled = !uiState.isSaving,
                            onClick = { showAddressSearch = !showAddressSearch },
                        ) {
                            Text(if (showAddressSearch) "検索欄を閉じる" else "別の住所・施設名で検索")
                        }
                    }
                    if (showAddressSearch || recoveryCandidateCount == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = uiState.form.address,
                                onValueChange = { onFormChange(uiState.form.copy(address = it.take(256))) },
                                label = { Text("住所・施設名") },
                                singleLine = true,
                                enabled = !uiState.isSaving,
                            )
                            Button(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                enabled = !uiState.isSaving &&
                                    !uiState.isAddressSearching &&
                                    uiState.form.address.trim().length >= 3,
                                onClick = onSearchAddressCandidates,
                            ) {
                                if (uiState.isAddressSearching) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(if (uiState.isAddressSearching) "検索中" else "住所・施設名で検索")
                            }
                            OutlinedButton(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                enabled = !uiState.isSaving &&
                                    (uiState.form.address.isNotBlank() || uiState.form.name.isNotBlank()),
                                onClick = onOpenQueryMap,
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Googleマップで検索")
                            }
                        }
                    }
                    uiState.addressSearchMessage
                        ?.takeIf { recoveryCandidateCount == 0 }
                        ?.let { message ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(message, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    RegistrationRetentionBanner()
                }

                LocationRegistrationMode.READY,
                LocationRegistrationMode.SAVING,
                -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("位置を設定しました", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                    EditableRegistrationNameCard(
                        name = uiState.form.name,
                        editing = editingName,
                        showSharedHeading = isSharedRegistration,
                        enabled = !uiState.isSaving,
                        validationMessage = nameValidationMessage,
                        onStartEditing = { editingName = true },
                        onFinishEditing = { editingName = false },
                        onNameChange = { onFormChange(uiState.form.copy(name = it)) },
                    )
                    CandidateSummary(
                        title = "選択した位置",
                        address = presentation.candidateAddress,
                    )
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = !uiState.isSaving,
                        onClick = onOpenMap,
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(presentation.mapActionLabel)
                    }
                    Text(
                        if (uiState.isSaving) "保存しています" else "右上の「保存」で登録できます",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            validationMessage?.takeIf(String::isNotBlank)?.let { message ->
                InlineValidationMessage(message)
            }
        }
    }
}

@Composable
private fun EditableRegistrationNameCard(
    name: String,
    editing: Boolean,
    showSharedHeading: Boolean,
    enabled: Boolean,
    validationMessage: String?,
    onStartEditing: () -> Unit,
    onFinishEditing: () -> Unit,
    onNameChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showSharedHeading) {
            Text(
                "共有から取得できた情報",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled && !editing, onClick = onStartEditing),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 1.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (editing) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = name,
                        onValueChange = onNameChange,
                        label = { Text("登録する名前") },
                        singleLine = true,
                        enabled = enabled,
                        isError = validationMessage != null,
                        trailingIcon = {
                            IconButton(onClick = onFinishEditing, enabled = enabled) {
                                Icon(Icons.Default.Check, contentDescription = "名前の編集を完了")
                            }
                        },
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50),
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.padding(10.dp).size(26.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "登録する名前",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                name.ifBlank { "名前を入力してください" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onStartEditing, enabled = enabled) {
                            Icon(Icons.Default.Edit, contentDescription = "登録する名前を編集")
                        }
                    }
                }
                validationMessage?.let { InlineValidationMessage(it) }
            }
        }
    }
}

@Composable
private fun CandidateRadioCard(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onSelect: (() -> Unit)?,
    mapActionLabel: String,
    mapEnabled: Boolean,
    onMap: (() -> Unit)?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled && onSelect != null, onClick = { onSelect?.invoke() })
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected,
                    onClick = onSelect,
                    enabled = enabled && onSelect != null,
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp).size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "住所（候補）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("緯度・経度", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("未確認", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
            Button(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp).heightIn(min = 48.dp),
                enabled = mapEnabled && onMap != null,
                onClick = { onMap?.invoke() },
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(mapActionLabel)
            }
        }
    }
}

@Composable
private fun CandidateRadioRow(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    supportingText: String? = null,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onSelect),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onSelect, enabled = enabled)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, maxLines = 3, overflow = TextOverflow.Ellipsis)
                supportingText?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun RegistrationRetentionBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Info, contentDescription = null)
            Text("名前・メモ・タグ・通知条件は保持されています", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CandidateSummary(
    title: String,
    address: String?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                address?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun RegistrationDisclosure(
    title: String,
    icon: ImageVector?,
    expanded: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .semantics { stateDescription = if (expanded) "展開中" else "折りたたみ中" }
                    .clickable(
                        enabled = enabled,
                        onClickLabel = if (expanded) "${title}を閉じる" else "${title}を開く",
                        onClick = onToggle,
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon?.let {
                    Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                )
            }
            if (expanded) {
                HorizontalDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun InlineValidationMessage(message: String) {
    if (message.isBlank()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
        Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PresetSettingsScreen(
    uiState: LocationsUiState,
    onBack: () -> Unit,
    onFormChange: (LocationFormState) -> Unit,
    onApplyPreset: (String) -> Unit,
    onSavePreset: (String) -> Unit,
    onResetPreset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedPreset = uiState.presets.firstOrNull { it.id == uiState.selectedPresetId }
    var presetName by rememberSaveable(uiState.selectedPresetId, selectedPreset?.name) {
        mutableStateOf(selectedPreset?.name.orEmpty())
    }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("初期値へ戻しますか？") },
            text = { Text("選択中のテンプレ名と数値を初期値へ戻します。登録済み地点は変更されません。") },
            confirmButton = {
                Button(onClick = { showResetDialog = false; onResetPreset() }) { Text("初期値へ戻す") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("キャンセル") } },
        )
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("通知テンプレ") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る") } },
            )
        },
    ) { padding ->
        val form = uiState.form
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.presets.forEach { preset ->
                        FilterChip(
                            selected = uiState.selectedPresetId == preset.id,
                            onClick = { onApplyPreset(preset.id) },
                            label = { Text(preset.name) },
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(), value = presetName, onValueChange = { presetName = it.take(20) },
                    label = { Text("テンプレ名") },
                    supportingText = { Text("1〜20文字・ほかのテンプレと異なる名前") },
                )
            }
            item { NumberField(form.radiusMeters, { onFormChange(form.copy(radiusMeters = it)) }, "通知範囲の半径", Modifier.fillMaxWidth()) }
            item { NumberField(form.loiteringDelaySeconds, { onFormChange(form.copy(loiteringDelaySeconds = it)) }, "滞在時間（秒）", Modifier.fillMaxWidth()) }
            item { NumberField(form.cooldownHours, { onFormChange(form.copy(cooldownHours = it)) }, "繰り返し通知の間隔（時間）", Modifier.fillMaxWidth()) }
            item {
                Text(
                    "変更は今後テンプレを適用する地点に反映されます。作成済み地点は自動変更されません。",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            uiState.validationMessage?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            item { Button(modifier = Modifier.fillMaxWidth(), onClick = { onSavePreset(presetName) }) { Text("保存") } }
            item { TextButton(modifier = Modifier.fillMaxWidth(), onClick = { showResetDialog = true }) { Text("初期値へ戻す") } }
        }
    }
}

@Composable
private fun HistoryScreen(
    histories: List<NotificationHistory>,
    filter: HistoryFilter,
    onFilterChange: (HistoryFilter) -> Unit,
    onDeleteAllHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("通知履歴を削除しますか？") },
            text = { Text("フィルター条件にかかわらず、すべての通知履歴を削除します。この操作は元に戻せません。") },
            confirmButton = {
                Button(onClick = {
                    showDeleteDialog = false
                    onDeleteAllHistory()
                }) { Text("すべて削除") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("キャンセル") } },
        )
    }
    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("通知履歴", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(), value = filter.locationQuery,
            onValueChange = { onFilterChange(filter.copy(locationQuery = it)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, label = { Text("地点名で検索") }, singleLine = true,
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("すべて", "表示済み", "抑制", "失敗", "検証記録").forEach { value ->
                val status = value.toDeliveryStatusOrNull()
                FilterChip(
                    selected = filter.deliveryStatus == status,
                    onClick = { onFilterChange(filter.copy(deliveryStatus = status)) },
                    label = { Text(value) },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    HistoryPeriod.ALL to "すべて",
                    HistoryPeriod.TODAY to "今日",
                    HistoryPeriod.SEVEN_DAYS to "7日",
                    HistoryPeriod.THIRTY_DAYS to "30日",
                ).forEach { (period, label) ->
                    FilterChip(
                        selected = filter.period == period,
                        onClick = { onFilterChange(filter.copy(period = period)) },
                        label = { Text(label) },
                    )
                }
            }
            IconButton(
                onClick = { showDeleteDialog = true },
            ) { Icon(Icons.Default.Delete, contentDescription = "通知履歴をすべて削除") }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (histories.isEmpty()) {
                item {
                    Text(
                        if (filter == HistoryFilter()) "履歴はまだありません" else "条件に一致する履歴がありません",
                        modifier = Modifier.padding(vertical = 32.dp),
                    )
                }
            } else {
                items(histories, key = NotificationHistory::id) { HistoryRow(it) }
            }
        }
    }
}

@Composable
private fun HistoryRow(history: NotificationHistory) {
    var expanded by rememberSaveable(history.id) { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(history.locationNameSnapshot, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${history.transitionType.label()} ${formatEventTime(history.eventAt)}", style = MaterialTheme.typography.bodySmall)
            }
            Text(history.deliveryStatus.label(), color = history.deliveryStatus.statusColor(), style = MaterialTheme.typography.labelLarge)
        }
        if (expanded) {
            Text(history.messageSnapshot.ifBlank { "接近イベント" }, style = MaterialTheme.typography.bodyMedium)
            if (history.deviceLatitude != null && history.deviceLongitude != null) {
                val distance = com.chikabell.app.geofence.DistanceCalculator.distanceMeters(
                    history.latitudeSnapshot, history.longitudeSnapshot, history.deviceLatitude, history.deviceLongitude,
                )
                val accuracy = history.deviceAccuracyMeters?.let { " / 精度±${it.toInt()}m" }.orEmpty()
                Text("通知時端末: 登録地点から${distance.toInt()}m$accuracy", style = MaterialTheme.typography.bodySmall)
                Text(
                    "${history.deviceLatitude}, ${history.deviceLongitude} / ${history.deviceLocationAt?.let(::formatEventTime) ?: "時刻不明"}",
                    style = MaterialTheme.typography.bodySmall,
                )
            } else if (history.deliveryStatus == DeliveryStatus.POSTED) {
                Text("通知時の端末位置を取得できませんでした", style = MaterialTheme.typography.bodySmall)
            }
            history.deliveryReason?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
        HorizontalDivider()
    }
}

@Composable
private fun SettingsScreen(
    uiState: LocationsUiState,
    mapOnly: Boolean,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val required = uiState.permissionSnapshot?.let { permissionSettingsPresentation(it, uiState.backgroundRestriction).requiredActionCount }
    val enabled = uiState.locations.count { it.enabled && it.isWithinNotificationPeriod(uiState.periodClock) }
    val registered = uiState.locations.count { it.enabled && it.isWithinNotificationPeriod(uiState.periodClock) && it.registrationStatus == RegistrationStatus.REGISTERED }
    val hasError = uiState.locations.any { it.enabled && it.isWithinNotificationPeriod(uiState.periodClock) && it.registrationStatus == RegistrationStatus.ERROR }
    val status = when {
        mapOnly -> "地図テスト版では監視しません"
        required != null && required > 0 -> "設定を確認する項目：${required}件"
        hasError -> "監視の状態を確認"
        required == null -> "権限を確認中"
        enabled == 0 -> "通知を有効にした地点がありません"
        else -> "監視中 ${registered}/${enabled}件"
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("設定", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        item {
            SettingsAction("データ管理", "バックアップ・JSON/CSVの取り込み") {
                onNavigate(AppScreen.DATA)
            }
        }
        item {
            SettingsAction("通知", if (mapOnly) "通知テンプレ" else "通知テンプレ・テスト通知") {
                onNavigate(AppScreen.NOTIFICATIONS)
            }
        }
        item {
            SettingsAction("動作状態と権限", status) {
                onNavigate(AppScreen.DEVICE_STATUS)
            }
        }
        item {
            Text(
                "バージョン ${BuildConfig.VERSION_NAME}",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NotificationSettingsScreen(
    uiState: LocationsUiState,
    mapOnly: Boolean,
    onOpenPresets: () -> Unit,
    onSendTestEnterEvent: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WorkflowScaffold(title = "通知", onBack = onBack, modifier = modifier) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SettingsAction("通知テンプレ", "地点を追加するときの通知設定", onOpenPresets) }
            if (!mapOnly) item { SettingsAction("テスト通知", "通知が届くか試す", onSendTestEnterEvent) }
            if (!mapOnly) uiState.registrationMessage?.let { item { FeedbackText(it) } }
        }
    }
}

@Composable
private fun DeviceStatusScreen(
    uiState: LocationsUiState,
    mapOnly: Boolean,
    onRefreshPermissions: () -> Unit,
    onPermissionSettingsAction: (PermissionSettingsAction) -> Unit,
    onRegisterGeofences: () -> Unit,
    onRepair: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WorkflowScaffold(title = "動作状態と権限", onBack = onBack, modifier = modifier) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (mapOnly) item {
                SettingsSection("地図テスト版") {
                    Text("登録地点の地図と取り込みを試す版です。現在地の取得や近づき通知は行わないため、位置情報・通知の権限は不要です。")
                }
            }
            if (!mapOnly) item {
                SettingsSection("権限と端末設定") {
                    uiState.permissionSnapshot?.let { snapshot ->
                        val presentation = permissionSettingsPresentation(snapshot, uiState.backgroundRestriction)
                        PermissionSettingsSummary(presentation)
                        presentation.items.forEachIndexed { index, item ->
                            PermissionSettingRow(item) { onPermissionSettingsAction(item.action) }
                            if (index < presentation.items.lastIndex) HorizontalDivider()
                        }
                        val actionIsRequired = presentation.requiredActionCount > 0
                        if (actionIsRequired) {
                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onPermissionSettingsAction(presentation.primaryAction) },
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(presentation.primaryActionLabel)
                            }
                        } else {
                            OutlinedButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onPermissionSettingsAction(presentation.primaryAction) },
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(presentation.primaryActionLabel)
                            }
                        }
                    } ?: Text("権限状態を確認中")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        uiState.activitySnapshot?.let { snapshot ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("検出中の活動: ${snapshot.state.label()}", style = MaterialTheme.typography.bodySmall)
                                snapshot.updatedAt?.let {
                                    Text("最終更新: ${formatEventTime(it)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        } ?: Spacer(Modifier.width(1.dp))
                        TextButton(onClick = onRefreshPermissions) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("再確認")
                        }
                    }
                }
            }
            if (!mapOnly) item {
                SettingsSection("監視状態") {
                    val enabled = uiState.locations.count { it.enabled && it.isWithinNotificationPeriod(uiState.periodClock) }
                    val registered = uiState.locations.count { it.enabled && it.isWithinNotificationPeriod(uiState.periodClock) && it.registrationStatus == RegistrationStatus.REGISTERED }
                    StatusText("有効地点", "${enabled}件")
                    StatusText("登録済み", "${registered}件")
                    uiState.latestRestoreAttempt?.let { attempt ->
                        StatusText("復元診断", attempt.result.label())
                        Text(
                            "${attempt.trigger.label()} / ${formatEventTime(attempt.finishedAt ?: attempt.startedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onRefreshPermissions) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("状態を再確認")
                        }
                        OutlinedButton(onClick = onRepair) { Text("監視を修復") }
                    }
                    TextButton(enabled = !uiState.isRegisteringGeofences, onClick = onRegisterGeofences) {
                        Text(if (uiState.isRegisteringGeofences) "登録中" else "有効地点を登録")
                    }
                }
            }
            if (!mapOnly) uiState.registrationMessage?.let { item { FeedbackText(it) } }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        }
    }
}

@Composable
private fun SettingsAction(label: String, description: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun PermissionSettingsSummary(presentation: PermissionSettingsPresentation) {
    val needsAction = presentation.requiredActionCount > 0
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (needsAction) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (needsAction) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(presentation.summaryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(presentation.summaryMessage, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun PermissionSettingRow(item: PermissionSettingItem, onOpen: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Androidの設定を開く", onClick = onOpen).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(item.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                when (item.health) {
                    PermissionSettingHealth.READY -> "設定済み"
                    PermissionSettingHealth.ACTION_REQUIRED -> "設定が必要"
                    PermissionSettingHealth.OPTIONAL -> "任意"
                    PermissionSettingHealth.CHECKING -> "確認中"
                },
                color = when (item.health) {
                    PermissionSettingHealth.ACTION_REQUIRED -> MaterialTheme.colorScheme.error
                    PermissionSettingHealth.OPTIONAL -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text("›", color = MaterialTheme.colorScheme.primary)
        }
        Text("現在: ${item.currentStatus}", style = MaterialTheme.typography.bodyMedium)
        Text("推奨: ${item.recommendedStatus}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(item.purpose, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun StatusText(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FeedbackText(message: String) {
    Text(
        message,
        color = if (message.contains("失敗") || message.contains("できません") || message.contains("読み込めません")) {
            MaterialTheme.colorScheme.error
        } else MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingMessage: String? = null,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        isError = isError,
        supportingText = supportingMessage?.let { message ->
            { Text(message) }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

private fun com.chikabell.app.geofence.DetectedMotion.label() = when (this) {
    com.chikabell.app.geofence.DetectedMotion.STILL -> "静止"
    com.chikabell.app.geofence.DetectedMotion.WALKING -> "徒歩"
    com.chikabell.app.geofence.DetectedMotion.RUNNING -> "走行"
    com.chikabell.app.geofence.DetectedMotion.ON_BICYCLE -> "自転車"
    com.chikabell.app.geofence.DetectedMotion.IN_VEHICLE -> "車両"
    com.chikabell.app.geofence.DetectedMotion.UNKNOWN -> "不明"
}

private fun DeliveryStatus.label() = when (this) {
    DeliveryStatus.TRACKED -> "検証記録"
    DeliveryStatus.POSTED -> "表示済み"
    DeliveryStatus.SUPPRESSED -> "抑制"
    DeliveryStatus.FAILED -> "失敗"
}

private fun String.toDeliveryStatusOrNull(): DeliveryStatus? = when (this) {
    "表示済み" -> DeliveryStatus.POSTED
    "抑制" -> DeliveryStatus.SUPPRESSED
    "失敗" -> DeliveryStatus.FAILED
    "検証記録" -> DeliveryStatus.TRACKED
    else -> null
}

@Composable
private fun DeliveryStatus.statusColor() = when (this) {
    DeliveryStatus.FAILED -> MaterialTheme.colorScheme.error
    DeliveryStatus.TRACKED -> Color(0xFF9A6700)
    else -> MaterialTheme.colorScheme.primary
}

private fun com.chikabell.app.domain.model.TransitionType.label() = when (this) {
    com.chikabell.app.domain.model.TransitionType.ENTER -> "範囲内"
    com.chikabell.app.domain.model.TransitionType.DWELL -> "滞在通知"
    com.chikabell.app.domain.model.TransitionType.EXIT -> "範囲外"
}

private fun formatEventTime(eventAt: Long): String =
    SimpleDateFormat("MM/dd HH:mm:ss", Locale.JAPAN).format(Date(eventAt))

private fun SavedLocation.registrationLabel() = when (registrationStatus) {
    RegistrationStatus.INACTIVE -> "未登録"
    RegistrationStatus.PENDING -> "登録中"
    RegistrationStatus.REGISTERED -> "登録済み"
    RegistrationStatus.ERROR -> registrationErrorMessage ?: "エラー"
}

private fun RestoreAttemptResult.label() = when (this) {
    RestoreAttemptResult.RUNNING -> "復元中"
    RestoreAttemptResult.SUCCESS -> "正常"
    RestoreAttemptResult.SKIPPED -> "再登録不要"
    RestoreAttemptResult.RETRY -> "再試行待ち"
    RestoreAttemptResult.BLOCKED -> "設定が必要"
    RestoreAttemptResult.FAILED -> "失敗"
}

private fun RestoreTrigger.label() = when (this) {
    RestoreTrigger.BOOT -> "端末再起動"
    RestoreTrigger.PACKAGE_REPLACED -> "アプリ更新"
    RestoreTrigger.APP_START -> "起動時確認"
    RestoreTrigger.MANUAL -> "手動"
    RestoreTrigger.HEALTH_CHECK -> "定期確認"
}
