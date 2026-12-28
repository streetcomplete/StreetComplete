package de.westnordost.streetcomplete.screens.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.westnordost.streetcomplete.ApplicationConstants
import de.westnordost.streetcomplete.data.messages.Message
import de.westnordost.streetcomplete.data.osm.mapdata.LatLon
import de.westnordost.streetcomplete.data.osmtracks.Trackpoint
import de.westnordost.streetcomplete.resources.*
import de.westnordost.streetcomplete.screens.MainNavViewModel
import de.westnordost.streetcomplete.screens.main.bottom_sheet.MainBottomSheet
import de.westnordost.streetcomplete.screens.main.controls.LocationState
import de.westnordost.streetcomplete.screens.main.controls.MainScreenControls
import de.westnordost.streetcomplete.screens.main.controls.PointerPinButton
import de.westnordost.streetcomplete.screens.main.edithistory.EditHistorySidebar
import de.westnordost.streetcomplete.screens.main.edithistory.EditHistoryViewModel
import de.westnordost.streetcomplete.screens.main.edithistory.icon
import de.westnordost.streetcomplete.screens.main.errors.LastCrashEffect
import de.westnordost.streetcomplete.screens.main.errors.LastDownloadErrorEffect
import de.westnordost.streetcomplete.screens.main.errors.LastUploadErrorEffect
import de.westnordost.streetcomplete.screens.main.map.BASE_STYLE
import de.westnordost.streetcomplete.screens.main.map.CameraInspectionEffect
import de.westnordost.streetcomplete.screens.main.map.MainMap
import de.westnordost.streetcomplete.screens.main.map.MainMapContent
import de.westnordost.streetcomplete.screens.main.map.MainMapTrackState
import de.westnordost.streetcomplete.screens.main.map.MainMapViewModel
import de.westnordost.streetcomplete.screens.main.map.PinsMode
import de.westnordost.streetcomplete.screens.main.map.getTrackBearing
import de.westnordost.streetcomplete.screens.main.map.offsetInWindow
import de.westnordost.streetcomplete.screens.main.map.positionAtCenter
import de.westnordost.streetcomplete.screens.main.map.rememberMainMapCameraState
import de.westnordost.streetcomplete.screens.main.map.toStreetCompleteBoundingBox
import de.westnordost.streetcomplete.screens.main.messages.MessageDialog
import de.westnordost.streetcomplete.screens.main.urlconfig.ApplyUrlConfigDialog
import de.westnordost.streetcomplete.ui.common.ToastPopup
import de.westnordost.streetcomplete.ui.common.dialogs.ConfirmationDialog
import de.westnordost.streetcomplete.ui.common.quest.MapClick
import de.westnordost.streetcomplete.ui.common.quest.Marker
import de.westnordost.streetcomplete.ui.ktx.dir
import de.westnordost.streetcomplete.ui.theme.Dimensions
import de.westnordost.streetcomplete.ui.util.rememberSerializable
import de.westnordost.streetcomplete.util.ktx.toLatLon
import de.westnordost.streetcomplete.util.ktx.toPosition
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.maplibre.compose.camera.DpPadding
import org.maplibre.compose.camera.toDpPadding
import org.maplibre.compose.interaction.ClickEvent
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.location.HeadingEvent
import org.maplibre.compose.location.HeadingRequest
import org.maplibre.compose.location.LocationEvent
import org.maplibre.compose.location.LocationMeasurement
import org.maplibre.compose.expression.value.ProjectionType
import org.maplibre.compose.location.LocationPermission
import org.maplibre.compose.location.LocationUnavailableReason
import org.maplibre.compose.location.rememberDefaultHeadingProvider
import org.maplibre.compose.location.rememberDefaultLocationProvider
import org.maplibre.compose.location.rememberSystemSettingsLauncher
import org.maplibre.compose.map.MapRuntime
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.GeographicLayout
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.style.Projection
import org.maplibre.compose.style.StyleOptions
import org.maplibre.spatialk.units.Bearing
import org.maplibre.spatialk.units.extensions.inDegrees
import kotlin.time.Duration.Companion.milliseconds

/** The map and its controls, forms, and sidebars. */
@Composable
fun MainScreen(
    tracks: MainMapTrackState,
    onClickSettings: () -> Unit,
    onClickQuestSettings: () -> Unit,
    onClickAbout: () -> Unit,
    onClickProfile: () -> Unit,
    onClickLogin: () -> Unit,
    onClickEnterTeamMode: () -> Unit,
    onShowOverlaysTutorial: () -> Unit,
    navViewModel: MainNavViewModel,
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = koinViewModel(),
    editHistoryViewModel: EditHistoryViewModel = koinViewModel(),
    mainBottomSheetViewModel: MainBottomSheetViewModel = koinViewModel(),
    mapViewModel: MainMapViewModel = koinViewModel(),
    runtime: MapRuntime = koinInject(),
) {
    //region state
    val scope = rememberCoroutineScope()

    val headingProvider = rememberDefaultHeadingProvider()
    val locationProvider = rememberDefaultLocationProvider()

    val emailAppLauncher = rememberEmailAppLauncher()
    val mapAppLauncher = rememberMapAppLauncher()
    val systemSettingsLauncher = rememberSystemSettingsLauncher()

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val starsCount by viewModel.starsCount.collectAsState()
    val isShowingStarsCurrentWeek by viewModel.isShowingStarsCurrentWeek.collectAsState()

    val overlays by viewModel.overlays.collectAsState()
    val selectedOverlay by viewModel.selectedOverlay.collectAsState()
    val isCreateNodeEnabled by remember { derivedStateOf { selectedOverlay?.isCreateNodeEnabled == true } }

    val isAutoSync by viewModel.isAutoSync.collectAsState()
    val unsyncedEditsCount by viewModel.unsyncedEditsCount.collectAsState()

    val isTeamMode by viewModel.isTeamMode.collectAsState()
    val indexInTeam by viewModel.indexInTeam.collectAsState()

    val messagesCount by viewModel.messagesCount.collectAsState()

    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val isUploadingOrDownloading by viewModel.isUploadingOrDownloading.collectAsState()

    val urlConfig by navViewModel.urlConfig.collectAsState()

    val lastCrashReport by viewModel.lastCrashReport.collectAsState()
    val lastDownloadError by viewModel.lastDownloadError.collectAsState()
    val lastUploadError by viewModel.lastUploadError.collectAsState()

    val showZoomButtonsPref by viewModel.showZoomButtons.collectAsState()
    val showZoomButtons = showZoomButtonsPref ?:
        LocalWindowInfo.current.containerDpSize.let { it.width >= 500.dp && it.height >= 500.dp }

    val isRequestingLogin by viewModel.isRequestingLogin.collectAsState()

    val geoUri by navViewModel.geoUri.collectAsState()

    var confirmReplaceDownload by remember { mutableStateOf(false) }
    var showMainMenuDialog by remember { mutableStateOf(false) }
    var showLocationPermissionRationaleDialog by remember { mutableStateOf(false) }
    var showApplicationSettingsDialog by remember { mutableStateOf(false) }
    var showLocationSettingsDialog by remember { mutableStateOf(false) }
    var shownMessage by remember { mutableStateOf<Message?>(null) }
    var showToast by remember { mutableStateOf<Toast?>(null) }
    var showMapContextMenu by remember { mutableStateOf(false) }
    // retained while the context menu is dismissed so that it does not move during its exit animation
    var lastMapLongClick by remember { mutableStateOf<MapClick?>(null) }
    var lastQuestSolved by remember { mutableStateOf<QuestSolvedEvent?>(null) }

    var location by rememberSerializable { mutableStateOf<LocationMeasurement?>(null) }
    var heading by remember { mutableStateOf<Float?>(null) }
    var locationState by remember { mutableStateOf<LocationState?>(null) }

    val sheet = rememberMainSheetState(mainBottomSheetViewModel, editHistoryViewModel)

    var pendingSheetSelection by remember { mutableStateOf<MainSheetSelection?>(null) }

    val sheetSelection = sheet.selection
    val shownBottomSheet = sheet.shownBottomSheet
    //endregion

    //region map state

    val downloadedTiles by mapViewModel.downloadedTiles.collectAsStateWithLifecycle()

    var mapPositionInWindow by remember { mutableStateOf(Offset.Zero) }

    val initialCamera = remember(viewModel) { viewModel.initialCamera }
    val highlightedMarkers by produceState<List<Marker>>(emptyList(), shownBottomSheet) {
        value = shownBottomSheet?.let { mainBottomSheetViewModel.getHighlightedMarkers(it) }.orEmpty()
    }

    val markers = sheet.formMarkers ?: highlightedMarkers

    val pinsMode = when (sheetSelection) {
        is MainSheetSelection.EditHistory -> PinsMode.EditHistory
        null -> PinsMode.Quests // quest pins are only shown if no form is open
        else -> PinsMode.None
    }

    val showOverlay =
        selectedOverlay != null
        && (sheetSelection is MainSheetSelection.Overlay || sheetSelection == null)

    val mapState = rememberMapState(
        runtime = runtime,
        baseStyle = BaseStyle.Json(BASE_STYLE),
        styleOptions = StyleOptions {
            projection = Projection(ProjectionType.Globe)
        },
        initialCameraPosition = initialCamera
    ) {
        MainMapContent(
            viewModel = mapViewModel,
            location = location,
            heading = heading,
            isRecording = tracks.isRecording,
            trackpoints = tracks.recentTrackPositions,
            oldTrackpointsLists = tracks.olderTrackPositions,
            shownBottomSheet = shownBottomSheet,
            selectedEdit = sheet.shownEdit,
            shownMarkers = markers,
            hiddenLabels = selectedOverlay?.hiddenLabels.orEmpty(),
            showOverlay = showOverlay,
            downloadedTiles = downloadedTiles,
            pinsMode = pinsMode,
            consumeClick = !sheet.isOpen,
            onClickQuest = { pendingSheetSelection = MainSheetSelection.Quest(it) },
            onClickEdit = { pendingSheetSelection = MainSheetSelection.EditHistory(it) },
            onClickElement = { key ->
                pendingSheetSelection = selectedOverlay?.let { MainSheetSelection.Overlay(it.name, key) }
            },
        )
    }

    val cameraState = rememberMainMapCameraState(mapState, viewModel.initiallyFollowing, viewModel.initiallyNavigating)

    val sheetPadding = Dimensions.getOpenQuestFormMapPadding(
        LocalWindowInfo.current,
        WindowInsets.safeDrawing.asPaddingValues()
    ).toDpPadding(layoutDirection)

    //endregion

    //region actions

    fun getOffset(position: LatLon): Offset? =
        mapState.viewport?.offsetInWindow(position, mapPositionInWindow, density)

    fun getCrosshairPosition(): LatLon? =
        mapState.viewport?.positionAtCenter(sheetPadding)?.toLatLon()

    fun getMetersPerDp(): Double =
        mapState.viewport?.metersPerDpAtCenter() ?: 0.0

    fun ClickEvent.toMapClick(): MapClick? =
        position?.let { MapClick(it.toLatLon(), screenOffset, clickAreaSizeInMeters = getMetersPerDp() * 20) }

    fun followPosition() {
        scope.launch {
            cameraState.followPosition(location?.position?.toLatLon(), getTrackBearing(tracks.currentTrack))
        }
    }

    fun jumpToEdit() {
        scope.launch {
            sheet.shownEdit?.geometry?.let { cameraState.focus(it, DpPadding.Zero) }
        }
    }

    fun jumpToBottomSheetFocus() {
        scope.launch {
            shownBottomSheet?.geometry?.let { cameraState.focus(it, sheetPadding) }
        }
    }

    fun toggleNavigationMode() {
        scope.launch {
            cameraState.setNavigationMode(
                value = !cameraState.isNavigationMode,
                position = location?.position?.toLatLon(),
                bearing = getTrackBearing(tracks.currentTrack)
            )
        }
    }

    fun zoomBy(amount: Double) {
        scope.launch {
            cameraState.zoomBy(amount)
        }
    }

    fun composeNote(position: LatLon, trackpoints: List<Trackpoint>? = null) {
        sheet.show(MainSheetSelection.CreateNote(position, trackpoints))
    }

    fun download() {
        val displayedArea = mapState.viewport?.visibleBounds()?.toStreetCompleteBoundingBox()
        if (displayedArea == null) {
            showToast = Toast.CannotFindBounds
        } else if (!viewModel.download(displayedArea, mapState.cameraPosition.center.toLatLon())) {
            showToast = Toast.DownloadAreaTooBig
        }
    }

    fun onClickLocation() {
        val permission = locationProvider.permission.value
        if (permission is LocationPermission.NotGranted) {
            when {
                permission.canRequest == false -> {
                    if (systemSettingsLauncher.canOpenApplicationSettings) showApplicationSettingsDialog = true
                    else showToast = Toast.NoLocation
                }
                permission.shouldShowRationale -> showLocationPermissionRationaleDialog = true
                else -> locationProvider.requestPermission()
            }
        } else if (locationState == LocationState.ALLOWED) {
            if (systemSettingsLauncher.canOpenLocationServicesSettings) showLocationSettingsDialog = true
            else showToast = Toast.NoLocation
        } else if (!cameraState.isFollowingPosition) {
            followPosition()
        } else {
            toggleNavigationMode()
        }
    }

    fun onClickDownload() {
        if (viewModel.isConnected) {
            if (viewModel.isUserInitiatedDownloadInProgress) {
                confirmReplaceDownload = true
            } else {
                download()
            }
        } else {
            showToast = Toast.Offline
        }
    }

    fun onClickUpload() {
        if (viewModel.isConnected) {
            viewModel.upload()
        } else {
            showToast = Toast.Offline
        }
    }

    fun sendErrorReport(errorReport: String) {
        if (!emailAppLauncher.isAvailable()) {
            showToast = Toast.NoEmailClient
        } else {
            emailAppLauncher.compose(
                email = ApplicationConstants.ERROR_REPORTS_EMAIL,
                subject = ApplicationConstants.USER_AGENT + " " + "Error Report",
                body = "Describe how to reproduce it here:\n\n\n\n$errorReport"
            )
        }
    }

    fun sendErrorReport(error: Exception) {
        scope.launch {
            val report = viewModel.createErrorReport(error)
            sendErrorReport(report)
        }
    }
    //endregion

    //region effects

    LaunchedEffect(pendingSheetSelection, sheet.isOpen) {
        val selection = pendingSheetSelection
        if (selection != null) {
            if (!sheet.isOpen) {
                pendingSheetSelection = null
                sheet.show(selection)
            }
        }
    }

    LaunchedEffect(geoUri) {
        geoUri?.let {
            cameraState.moveTo(it)
            navViewModel.consumeGeoUri()
        }
    }

    // Apply the MapLibre viewport to StreetComplete's quest and overlay data sources.
    LaunchedEffect(mapState, mapViewModel) {
        snapshotFlow { mapState.cameraPosition.zoom to mapState.viewport?.visibleBounds() }
            .collect { (zoom, bounds) -> mapViewModel.onViewportChanged(zoom, bounds?.toStreetCompleteBoundingBox()) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.saveCamera(
            camera = mapState.cameraPosition,
            following = cameraState.isFollowingPosition,
            navigating = cameraState.isNavigationMode
        )
    }

    LaunchedEffect(headingProvider) {
        val request = HeadingRequest { minimumInterval = 33.milliseconds }
        headingProvider.updates(request).collect { headingEvent ->
            heading = if (headingEvent is HeadingEvent.Update) {
                (headingEvent.measurement.bearing - Bearing.North).inDegrees.toFloat()
            } else {
                null
            }
        }
    }

    LaunchedEffect(locationProvider) {
        locationState = LocationState.SEARCHING
        locationProvider.updates().collect { event ->
            when (event) {
                is LocationEvent.Update -> {
                    val measurement = event.measurement
                    location = measurement
                    locationState = LocationState.UPDATING
                    tracks.addLocation(measurement)
                    launch {
                        cameraState.animateToPositionIfFollowing(
                            position = measurement.position.toLatLon(),
                            bearing = getTrackBearing(tracks.currentTrack)
                        )
                    }
                }
                is LocationEvent.Unavailable -> {
                    location = null
                    locationState = when (event.reason) {
                        LocationUnavailableReason.ServicesDisabled -> LocationState.ALLOWED
                        LocationUnavailableReason.TemporarilyUnavailable -> LocationState.SEARCHING
                        LocationUnavailableReason.PermissionDenied -> LocationState.DENIED
                        LocationUnavailableReason.Unsupported -> null
                        else -> null // unclassified
                    }

                    tracks.clear()
                    launch { cameraState.setNavigationMode(false, null, null) }
                }
                else -> Unit
            }
        }
    }

    CameraInspectionEffect(cameraState, sheet, location?.position, tracks, sheetPadding)

    LaunchedEffect(selectedOverlay) {
        val selection = sheet.selection as? MainSheetSelection.Overlay
        if (selection != null && selection.name != selectedOverlay?.name) sheet.close()
    }

    LaunchedEffect(isTeamMode) {
        // always show this toast on start to remind user that it is still on
        if (isTeamMode) {
            showToast = Toast.TeamModeActive
        }
        // show this only once when turning it off
        else if (viewModel.teamModeChanged) {
            showToast = Toast.TeamModeDeactivated
            viewModel.teamModeChanged = false
        }
    }

    lastDownloadError?.let { error ->
        LastDownloadErrorEffect(lastError = error, onReportError = ::sendErrorReport)
    }
    lastUploadError?.let { error ->
        LastUploadErrorEffect(lastError = error, onReportError = ::sendErrorReport)
    }
    lastCrashReport?.let { report ->
        LastCrashEffect(lastReport = report, onReport = ::sendErrorReport)
    }

    //endregion

    //region content

    Box(modifier.background(Color.Black)) {
        MainMap(
            state = mapState,
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { mapPositionInWindow = it.positionInWindow() },
            onPan = { cameraState.onPan(location != null) },
            onRotate = { cameraState.onRotate(location != null) },
            onMapClick = { event ->
                when (sheet.selection) {
                    null -> {}
                    is MainSheetSelection.EditHistory -> sheet.close()
                    // forms react to clicks near the click position, e.g. to suggest a name
                    else -> event.toMapClick()?.let { sheet.lastMapClick = it }
                }
                ClickResult.Consume
            },
            onMapLongClick = { event ->
                if (!sheet.isOpen) {
                    lastMapLongClick = event.toMapClick()
                    showMapContextMenu = lastMapLongClick != null
                }
                ClickResult.Consume
            },
            overlay = {
                sheet.formMapOverlay?.invoke(this)

                GeographicLayout(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                    val shownEdit = sheet.shownEdit?.edit
                    shownEdit?.position?.toPosition()?.let { position ->
                        val icon = shownEdit.icon ?: Res.drawable.empty_128
                        PointerPinButton(
                            targetPosition = position,
                            onClick = ::jumpToEdit,
                            contentPadding = PaddingValues(6.dp),
                        ) {
                            Image(painterResource(icon), null, modifier = Modifier.size(36.dp))
                        }
                    }

                    shownBottomSheet?.position?.toPosition()?.let { position ->
                        PointerPinButton(
                            targetPosition = position,
                            onClick = ::jumpToBottomSheetFocus,
                            contentPadding = PaddingValues(6.dp),
                        ) {
                            Image(painterResource(shownBottomSheet.icon), null, modifier = Modifier.size(36.dp))
                        }
                    }

                    val position = location?.position
                    if (position != null) {
                        PointerPinButton(targetPosition = position, onClick = ::followPosition) {
                            Image(painterResource(Res.drawable.location_dot_small), null)
                        }
                    }
                }

                MainScreenControls(
                    starsCount = starsCount,
                    isShowingStarsCurrentWeek = isShowingStarsCurrentWeek,
                    isUploadingOrDownloading = isUploadingOrDownloading,
                    onToggleShowStarsCurrentWeek = { viewModel.toggleShowingCurrentWeek() },

                    messagesCount = messagesCount,
                    onClickMessages = { scope.launch { shownMessage = viewModel.popMessage() } },

                    overlays = overlays,
                    selectedOverlay = selectedOverlay,
                    onSelectOverlay = viewModel::selectOverlay,
                    onShowOverlaysTutorial = onShowOverlaysTutorial.takeUnless {
                        viewModel.hasShownOverlaysTutorial
                    },

                    shownUnsyncedEdits = if (!isAutoSync) unsyncedEditsCount else 0,
                    shownIndexInTeam = if (isTeamMode) indexInTeam else null,
                    onClickMainMenu = { showMainMenuDialog = true },

                    showZoomButtons = showZoomButtons,
                    onClickZoomIn = { zoomBy(1.0) },
                    onClickZoomOut = { zoomBy(-1.0) },
                    onZoomDrag = { zoomBy(it / 20.0) },

                    mapRotation = { mapState.cameraPosition.bearing.toFloat() },
                    mapTilt = { mapState.cameraPosition.pitch.toFloat() },
                    onClickCompass = { scope.launch { cameraState.resetCompass() } },

                    locationState = locationState,
                    isNavigationMode = cameraState.isNavigationMode,
                    isFollowingPosition = cameraState.isFollowingPosition,
                    onClickLocation = ::onClickLocation,

                    isRecordingTracks = tracks.isRecording,
                    onClickStopTrackRecording = {
                        val recorded = tracks.stopRecording()
                        val latLon = location?.position?.toLatLon()
                        if (latLon != null) {
                            composeNote(latLon, recorded.takeIf { it.isNotEmpty() })
                        }
                    },

                    isCreateNodeEnabled = isCreateNodeEnabled,
                    onClickCreate = {
                        if (mapState.cameraPosition.zoom >= 17.0) {
                            selectedOverlay?.let { sheet.show(MainSheetSelection.Overlay(it.name)) }
                        } else {
                            showToast = Toast.DownloadAreaTooBig
                        }
                    },

                    hasEdits = sheet.hasEdits,
                    isUndoEnabled = !isUploadingOrDownloading,
                    onClickUndo = sheet::showEditHistory,

                    metersPerDp = { getMetersPerDp() },
                )
            },
        )

        val dir = LocalLayoutDirection.current.dir
        AnimatedVisibility(
            visible = sheetSelection is MainSheetSelection.EditHistory && sheet.hasEdits,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it * dir }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it * dir }),
        ) {
            EditHistorySidebar(
                editItems = sheet.editItems.orEmpty(),
                selectedEdit = sheet.shownEdit?.edit,
                onSelectEdit = { sheet.show(MainSheetSelection.EditHistory(it.key)) },
                onUndoEdit = { editHistoryViewModel.undo(it.key) },
                onDismissRequest = sheet::close,
                getEditElement = editHistoryViewModel::getEditElement,
            )
        }

        AnimatedContent(
            targetState = shownBottomSheet?.let { sheet.id to it },
            contentKey = { it?.first },
            transitionSpec = {
                if (initialState != null && targetState != null) {
                    fadeIn() + slideInVertically { it / 16 } togetherWith fadeOut()
                } else {
                    // Size transform with snap is necessary so that it doesn't animate the bounds
                    // from zero (=no form) which looks weird
                    (fadeIn() + slideInVertically { it } togetherWith
                    fadeOut() + slideOutVertically { it / 2 }) using SizeTransform(clip = false)
                }
            },
        ) { content ->
            if (content != null) {
                val (id, shownBottomSheet) = content
                val mapCamera = mapState.cameraPosition
                sheet.formStateHolder.SaveableStateProvider(id) {
                    MainBottomSheet(
                        onDismiss = sheet::close,
                        onSolved = { icon, position ->
                            getOffset(position)?.let { lastQuestSolved = QuestSolvedEvent(icon, it) }
                        },
                        onHideQuest = mainBottomSheetViewModel::hideQuest,
                        onDisableQuest = mainBottomSheetViewModel::disableQuest,
                        isSurvey = mainBottomSheetViewModel::isSurvey,
                        onSubmitEdit = mainBottomSheetViewModel::submitEdit,
                        onCommentNote = mainBottomSheetViewModel::commentNote,
                        onCreateNote = mainBottomSheetViewModel::createNote,
                        shownBottomSheet = shownBottomSheet,
                        mapRotation = mapCamera.bearing.toFloat(),
                        mapTilt = mapCamera.pitch.toFloat(),
                        mapPosition = getCrosshairPosition() ?: mapCamera.center.toLatLon(),
                        mapMetersPerDp = getMetersPerDp(),
                        onSetMapMarkers = { if (id == sheet.id) sheet.formMarkers = it?.toList() },
                        onSetMapOverlay = { if (id == sheet.id) sheet.formMapOverlay = it },
                        lastMapClick = sheet.lastMapClick,
                    )
                }
            }
        }
    }

    lastQuestSolved?.let { LastQuestSolvedEffect(it) }

    MapContextMenu(
        expanded = showMapContextMenu,
        onDismissRequest = { showMapContextMenu = false },
        onClickCreateNote = {
            if (mapState.cameraPosition.zoom < ApplicationConstants.NOTE_MIN_ZOOM) showToast = Toast.ImpreciseNote
            else lastMapLongClick?.let { composeNote(it.position) }
        },
        onClickCreateTrack = { tracks.startRecording() },
        isOpenLocationAvailable = mapAppLauncher.isAvailable(),
        onClickOpenLocation = {
            lastMapLongClick?.let { mapAppLauncher.openAt(it.position, mapState.cameraPosition.zoom) }
        },
        offset = lastMapLongClick?.screenOffset ?: DpOffset.Zero,
    )

    //endregion

    //region dialogs and toast popups

    if (showLocationPermissionRationaleDialog) {
        ConfirmationDialog(
            onDismissRequest = { showLocationPermissionRationaleDialog = false },
            onConfirmed = { locationProvider.requestPermission() },
            title = { Text(stringResource(Res.string.no_location_permission_warning_title)) },
            text = { Text(stringResource(Res.string.no_location_permission_warning)) },
        )
    }
    if (showApplicationSettingsDialog) {
        ConfirmationDialog(
            onDismissRequest = { showApplicationSettingsDialog = false },
            onConfirmed = { systemSettingsLauncher.openApplicationSettings() },
            text = { Text(stringResource(Res.string.turn_on_location_request)) },
        )
    }
    if (showLocationSettingsDialog) {
        ConfirmationDialog(
            onDismissRequest = { showLocationSettingsDialog = false },
            onConfirmed = { systemSettingsLauncher.openLocationServicesSettings() },
            text = { Text(stringResource(Res.string.turn_on_location_request)) },
        )
    }

    shownMessage?.let { message ->
        val questIcons = remember { viewModel.allQuestTypes.map { it.icon } }
        MessageDialog(
            message = message,
            onDismissRequest = { shownMessage = null },
            allQuestIcons = questIcons,
            onClickOpenQuestSettings = onClickQuestSettings,
            onToggleDontNotifyAgain = { messageType, dontNotifyAgain ->
                viewModel.toggleDisableMessageType(messageType, dontNotifyAgain)
            }
        )
    }

    if (showMainMenuDialog) {
        MainMenuDialog(
            onDismissRequest = { showMainMenuDialog = false },
            onClickProfile = onClickProfile,
            onClickLogin = onClickLogin,
            onClickSettings = onClickSettings,
            onClickAbout = onClickAbout,
            onClickDownload = ::onClickDownload,
            onClickUpload = ::onClickUpload,
            onClickEnterTeamMode = onClickEnterTeamMode,
            onClickExitTeamMode = { viewModel.disableTeamMode() },
            isLoggedIn = isLoggedIn,
            indexInTeam = if (isTeamMode) indexInTeam else null,
            unsyncedEditsCount = if (!isAutoSync) unsyncedEditsCount else null,
            isUploadingOrDownloading = isUploadingOrDownloading,
        )
    }

    urlConfig?.let { config ->
        ApplyUrlConfigDialog(
            presetName = config.urlConfig.presetName,
            presetNameAlreadyExists = config.alreadyExists,
            onDismissRequest = navViewModel::consumeUrlConfig,
            onConfirmed = { navViewModel.applyUrlConfig(config.urlConfig) },
        )
    }

    if (isRequestingLogin) {
        RequestLoginDialog(
            onDismissRequest = { viewModel.finishRequestingLogin() },
            onConfirmed = onClickLogin
        )
    }

    if (confirmReplaceDownload) {
        ConfirmReplaceDownloadDialog(
            onDismissRequest = { confirmReplaceDownload = false },
            onConfirmed = { download() }
        )
    }

    showToast?.messageResource?.let { message ->
        ToastPopup(
            onDismissRequest = { showToast = null },
            text = stringResource(message)
        )
    }

    //endregion
}

private enum class Toast {
    Offline,
    TeamModeActive,
    TeamModeDeactivated,
    DownloadAreaTooBig,
    NoEmailClient,
    CannotFindBounds,
    NoLocation,
    ImpreciseNote
}

private val Toast.messageResource: StringResource get() =  when (this) {
    Toast.CannotFindBounds -> Res.string.cannot_find_bbox_or_reduce_tilt
    Toast.NoLocation -> Res.string.no_gps_no_quests
    Toast.ImpreciseNote -> Res.string.create_new_note_unprecise
    Toast.Offline -> Res.string.offline
    Toast.TeamModeActive -> Res.string.team_mode_active
    Toast.TeamModeDeactivated -> Res.string.team_mode_deactivated
    Toast.DownloadAreaTooBig -> Res.string.download_area_too_big
    Toast.NoEmailClient -> Res.string.no_email_client
}
