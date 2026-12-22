package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AstralArchiveLinks
import com.example.ui.AstralViewModel
import com.example.ui.components.GoogleArchivesSheet
import com.example.ui.screens.ClockScreen
import com.example.ui.theme.AuroraGreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarGoldLight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.location.LocationServices

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                AstralSyncApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AstralSyncApp(viewModel: AstralViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // Google OAuth AuthorizationClient resolution launcher
    val authorizationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    viewModel.onOAuthTokenReceived(token)
                } else {
                    viewModel.onOAuthError("No access token was returned by Google Authorization.")
                }
            } catch (e: ApiException) {
                viewModel.onOAuthError("Google authorization failed (code ${e.statusCode}).")
            }
        } else {
            viewModel.onOAuthError("Google authorization was canceled.")
        }
    }

    fun startGoogleOAuth() {
        val hostActivity = activity ?: run {
            viewModel.onOAuthError("Unable to start Google authorization from this context.")
            return
        }
        val scopes = AstralArchiveLinks.REQUIRED_SCOPES.map { Scope(it) }
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(scopes)
            .build()

        Identity.getAuthorizationClient(hostActivity)
            .authorize(request)
            .addOnSuccessListener { authResult ->
                if (authResult.hasResolution() && authResult.pendingIntent != null) {
                    val intentSenderRequest = IntentSenderRequest.Builder(
                        authResult.pendingIntent!!.intentSender
                    ).build()
                    authorizationLauncher.launch(intentSenderRequest)
                } else {
                    val token = authResult.accessToken
                    if (!token.isNullOrBlank()) {
                        viewModel.onOAuthTokenReceived(token)
                    } else {
                        viewModel.onOAuthError("Google authorization did not provide an access token.")
                    }
                }
            }
            .addOnFailureListener { e ->
                viewModel.onOAuthError(e.localizedMessage ?: "Unable to connect to Google Authorization.")
            }
    }

    fun fetchDeviceLocation() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        viewModel.setGpsCoordinate(location.latitude, location.longitude)
                    } else {
                        viewModel.setLocationNotice("Waiting for GPS fix; enter coordinates manually or pick an observatory.")
                    }
                }
                .addOnFailureListener {
                    viewModel.setLocationNotice("Unable to read GPS coordinates on this device.")
                }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchDeviceLocation()
        } else {
            viewModel.setLocationNotice("Location permission declined. Manual coordinates and observatory presets remain active.")
        }
    }

    fun requestGps() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            fetchDeviceLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground),
        containerColor = CosmicBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name).uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.4.sp
                            ),
                            color = SolarGold
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = TextSecondary
                        )
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { requestGps() },
                            modifier = Modifier.testTag("action_gps_sync")
                        ) {
                            Icon(
                                imageVector = if (state.currentCoordinate.isDeviceGps) {
                                    Icons.Default.GpsFixed
                                } else {
                                    Icons.Default.GpsNotFixed
                                },
                                contentDescription = stringResource(R.string.action_sync_gps),
                                tint = if (state.currentCoordinate.isDeviceGps) AuroraGreen else SolarGoldLight
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setArchivesSheetOpen(true) },
                            modifier = Modifier.testTag("action_open_archives")
                        ) {
                            Box {
                                Icon(
                                    imageVector = if (state.archiveState.isConnected) {
                                        Icons.Default.CloudDone
                                    } else {
                                        Icons.Default.CloudQueue
                                    },
                                    contentDescription = stringResource(R.string.action_open_archives),
                                    tint = if (state.archiveState.isConnected) AuroraGreen else TextPrimary
                                )
                                if (state.archiveState.isConnected) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(AuroraGreen)
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CosmicBackground,
                    titleContentColor = TextPrimary
                )
            )
        }
    ) { innerPadding ->
        ClockScreen(
            state = state,
            onOpenHorizonDialog = { viewModel.setHorizonDialogOpen(true) },
            onDismissHorizonDialog = { viewModel.setHorizonDialogOpen(false) },
            onSelectCoordinate = { viewModel.selectCoordinate(it) },
            onApplyCustomCoordinates = { lat, lon, label ->
                viewModel.applyCustomCoordinates(lat, lon, label)
            },
            onRequestGps = { requestGps() },
            onTogglePrecision = { viewModel.togglePrecisionExpanded() },
            modifier = Modifier.padding(innerPadding)
        )

        if (state.isArchivesSheetOpen) {
            GoogleArchivesSheet(
                archiveState = state.archiveState,
                onDismiss = { viewModel.setArchivesSheetOpen(false) },
                onConnectOAuth = { startGoogleOAuth() },
                onDisconnectOAuth = { viewModel.disconnectGoogleAccount() },
                onRefreshArchives = { viewModel.refreshArchives() },
                onLaunchPhotosPicker = { onUri -> viewModel.startPhotosPickerSession(onUri) },
                onLoadSelectedPhotos = { viewModel.loadSelectedPhotosFromSession() }
            )
        }
    }
}
