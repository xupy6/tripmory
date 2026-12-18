package dev.tripmory.feature.trips

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tripmory.R
import dev.tripmory.core.data.scan.PhotoAccess
import dev.tripmory.core.data.scan.PhotoPermissions

@SuppressLint("InlinedApi")
@Composable
fun TripsRoute(
    snackbarHostState: SnackbarHostState,
    onOpenTrip: (String) -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var photoAccess by remember { mutableStateOf(PhotoPermissions.currentAccess(context)) }
    var mediaLocationGranted by remember {
        mutableStateOf(PhotoPermissions.hasMediaLocationPermission(context))
    }
    var pendingStart by rememberSaveable { mutableStateOf(false) }
    var showPhotoRationale by rememberSaveable { mutableStateOf(false) }
    var showLocationRationale by rememberSaveable { mutableStateOf(false) }
    var tripToHide by remember { mutableStateOf<TripCardUi?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                TripsEvent.TripHidden -> context.getString(R.string.trips_hide_feedback)
                TripsEvent.HideFailed -> context.getString(R.string.trips_hide_failed)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    fun refreshPermissions() {
        photoAccess = PhotoPermissions.currentAccess(context)
        mediaLocationGranted = PhotoPermissions.hasMediaLocationPermission(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val photoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshPermissions()
        if (pendingStart) {
            when {
                PhotoPermissions.currentAccess(context) == PhotoAccess.DENIED -> {
                    pendingStart = false
                }
                PhotoPermissions.requiresMediaLocationPermission() &&
                    !PhotoPermissions.hasMediaLocationPermission(context) -> {
                    showLocationRationale = true
                }
                else -> {
                    pendingStart = false
                    viewModel.startScan()
                }
            }
        }
    }

    val mediaLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        refreshPermissions()
        if (pendingStart) {
            pendingStart = false
            viewModel.startScan()
        }
    }

    val onStartScan: () -> Unit = {
        pendingStart = false
        when {
            photoAccess == PhotoAccess.DENIED -> {
                pendingStart = true
                showPhotoRationale = true
            }
            PhotoPermissions.requiresMediaLocationPermission() && !mediaLocationGranted -> {
                pendingStart = true
                showLocationRationale = true
            }
            else -> viewModel.startScan()
        }
    }

    TripsScreen(
        uiState = uiState,
        photoAccess = photoAccess,
        mediaLocationRequired = PhotoPermissions.requiresMediaLocationPermission(),
        mediaLocationGranted = mediaLocationGranted,
        onPresetSelected = viewModel::onPresetSelected,
        onCustomRangeSelected = viewModel::onCustomRangeSelected,
        onStartScan = onStartScan,
        onCancelScan = viewModel::cancelScan,
        onOpenSettings = { PhotoPermissions.openAppSettings(context) },
        onOpenTrip = onOpenTrip,
        onHideTrip = { tripToHide = it },
    )

    if (showPhotoRationale) {
        AlertDialog(
            onDismissRequest = {
                showPhotoRationale = false
                pendingStart = false
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
            ),
            title = { Text(stringResource(R.string.scan_permission_photo_title)) },
            text = { Text(stringResource(R.string.scan_permission_photo_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhotoRationale = false
                        pendingStart = true
                        photoPermissionLauncher.launch(PhotoPermissions.photoPermissionRequest())
                    },
                ) {
                    Text(stringResource(R.string.scan_permission_photo_continue))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPhotoRationale = false
                        pendingStart = false
                    },
                ) {
                    Text(stringResource(R.string.scan_permission_cancel))
                }
            },
        )
    }

    tripToHide?.let { trip ->
        AlertDialog(
            onDismissRequest = { tripToHide = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.trips_hide_confirm_title)) },
            text = { Text(stringResource(R.string.trips_hide_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        tripToHide = null
                        viewModel.hideTrip(trip)
                    },
                ) {
                    Text(stringResource(R.string.trips_hide_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { tripToHide = null }) {
                    Text(stringResource(R.string.trips_hide_confirm_cancel))
                }
            },
        )
    }

    if (showLocationRationale) {
        AlertDialog(
            onDismissRequest = {},
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
            ),
            title = { Text(stringResource(R.string.scan_permission_location_title)) },
            text = { Text(stringResource(R.string.scan_permission_location_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationRationale = false
                        mediaLocationLauncher.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
                    },
                ) {
                    Text(stringResource(R.string.scan_permission_location_continue))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLocationRationale = false
                        pendingStart = false
                        viewModel.startScan()
                    },
                ) {
                    Text(stringResource(R.string.scan_permission_location_skip))
                }
            },
        )
    }
}
