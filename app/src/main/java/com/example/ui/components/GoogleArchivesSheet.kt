package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AstralArchiveLinks
import com.example.data.DriveFileItem
import com.example.data.SyncedPhotoItem
import com.example.ui.ArchiveSyncState
import com.example.ui.theme.AuroraGreen
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceVariant
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarGoldLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleArchivesSheet(
    archiveState: ArchiveSyncState,
    onDismiss: () -> Unit,
    onConnectOAuth: () -> Unit,
    onDisconnectOAuth: () -> Unit,
    onRefreshArchives: () -> Unit,
    onLaunchPhotosPicker: ((String) -> Unit) -> Unit,
    onLoadSelectedPhotos: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CosmicSurface,
        contentColor = TextPrimary,
        modifier = Modifier.testTag("google_archives_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.archives_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Surface(
                            color = if (archiveState.isConnected) AuroraGreen.copy(alpha = 0.16f) else CosmicSurfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (archiveState.isConnected) AuroraGreen.copy(alpha = 0.45f) else CosmicBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (archiveState.isConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = if (archiveState.isConnected) "Connected" else "Disconnected",
                                    tint = if (archiveState.isConnected) AuroraGreen else TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (archiveState.isConnected) "OAuth Active" else "Not Connected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (archiveState.isConnected) AuroraGreen else TextSecondary
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.archives_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // OAuth Action Row
            item {
                if (!archiveState.isConnected) {
                    Button(
                        onClick = onConnectOAuth,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarGold,
                            contentColor = CosmicBackground
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("oauth_connect_button")
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.oauth_connect),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRefreshArchives,
                            enabled = !archiveState.isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SolarGold,
                                contentColor = CosmicBackground
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("oauth_refresh_button")
                        ) {
                            if (archiveState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CosmicBackground
                                )
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.oauth_refresh))
                        }
                        OutlinedButton(
                            onClick = onDisconnectOAuth,
                            border = BorderStroke(1.dp, CosmicBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("oauth_disconnect_button")
                        ) {
                            Icon(
                                Icons.Default.Logout,
                                contentDescription = stringResource(R.string.oauth_disconnect),
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Status or Error feedback
            archiveState.errorMessage?.let { err ->
                item {
                    Surface(
                        color = NebulaRose.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NebulaRose.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            archiveState.statusMessage?.let { status ->
                item {
                    Surface(
                        color = CosmicSurfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = CelestialCyan,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Linked Resources Quick Links
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicBackground),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CosmicBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Linked Workspace Sources",
                            style = MaterialTheme.typography.titleSmall,
                            color = SolarGoldLight
                        )
                        ArchiveLinkRow(
                            title = "Specification Document",
                            subtitle = "Google Docs · AstralSync notes",
                            icon = Icons.Default.Description,
                            onClick = { openSafeHttpsUrl(context, AstralArchiveLinks.SPEC_DOC_URL) },
                            tag = "open_spec_doc"
                        )
                        ArchiveLinkRow(
                            title = "Project Archive Folder",
                            subtitle = "Google Drive · Assets & references",
                            icon = Icons.Default.Folder,
                            onClick = { openSafeHttpsUrl(context, AstralArchiveLinks.DRIVE_FOLDER_URL) },
                            tag = "open_drive_folder"
                        )
                        ArchiveLinkRow(
                            title = "Clock Design Photo Album",
                            subtitle = "Google Photos · Visual references",
                            icon = Icons.Default.PhotoLibrary,
                            onClick = { openSafeHttpsUrl(context, AstralArchiveLinks.PHOTOS_ALBUM_URL) },
                            tag = "open_photos_album"
                        )
                        ArchiveLinkRow(
                            title = "AstralSync Repository",
                            subtitle = "GitHub · JAPStudios/AstralSync",
                            icon = Icons.Default.Sync,
                            onClick = { openSafeHttpsUrl(context, AstralArchiveLinks.GITHUB_REPO_URL) },
                            tag = "open_github_repo"
                        )
                    }
                }
            }

            // Synced Google Doc preview
            archiveState.syncedDocument?.let { doc ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicBackground),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("synced_doc_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = doc.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SolarGoldLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${doc.totalCharacters} chars",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            HorizontalDivider(color = CosmicBorder)
                            if (doc.excerptLines.isEmpty()) {
                                Text(
                                    text = "Document contains no plain-text paragraphs yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                doc.excerptLines.forEach { line ->
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Synced Drive Files
            if (archiveState.isConnected) {
                item {
                    Text(
                        text = "Drive Folder Index (${archiveState.driveFiles.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }
                if (archiveState.driveFiles.isEmpty() && !archiveState.isLoading) {
                    item {
                        Text(
                            text = "No files returned yet. Tap Refresh Archive or verify sharing access on the connected Google account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                } else {
                    items(archiveState.driveFiles, key = { it.id }) { file ->
                        DriveFileRow(
                            file = file,
                            onClick = {
                                file.webViewLink?.let { openSafeHttpsUrl(context, it) }
                            }
                        )
                    }
                }

                // Google Photos Picker API workflow
                item {
                    HorizontalDivider(color = CosmicBorder)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Google Photos Picker",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Select specific clock design photographs via Google's privacy-preserving Photos Picker session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onLaunchPhotosPicker { pickerUri ->
                                    openSafeHttpsUrl(context, pickerUri)
                                }
                            },
                            enabled = !archiveState.isFetchingPicker,
                            border = BorderStroke(1.dp, CelestialCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("photos_picker_launch_button")
                        ) {
                            Icon(
                                Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = CelestialCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.photos_picker_launch),
                                color = CelestialCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (archiveState.activePickerSession != null) {
                            Button(
                                onClick = onLoadSelectedPhotos,
                                enabled = !archiveState.isFetchingPicker,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraGreen,
                                    contentColor = CosmicBackground
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("photos_picker_load_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.photos_picker_fetch),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (archiveState.selectedPhotos.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(archiveState.selectedPhotos, key = { it.id }) { photo ->
                                SelectedPhotoCard(
                                    photo = photo,
                                    accessToken = archiveState.accessTokenInMemory
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveLinkRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        color = CosmicSurfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(SolarGold.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = SolarGoldLight, modifier = Modifier.size(16.dp))
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open external link",
                tint = CelestialCyan,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun DriveFileRow(
    file: DriveFileItem,
    onClick: () -> Unit
) {
    Surface(
        color = CosmicBackground,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CosmicBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = !file.webViewLink.isNullOrBlank(), onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = file.mimeType.substringAfterLast('.').substringAfterLast('/'),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            if (!file.webViewLink.isNullOrBlank()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open Drive file",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectedPhotoCard(
    photo: SyncedPhotoItem,
    accessToken: String?
) {
    val context = LocalContext.current
    val request = ImageRequest.Builder(context)
        .data("${photo.baseUrl}=w480-h480")
        .apply {
            if (!accessToken.isNullOrBlank()) {
                addHeader("Authorization", "Bearer $accessToken")
            }
        }
        .crossfade(true)
        .build()

    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CosmicBorder),
        modifier = Modifier.size(120.dp)
    ) {
        Box {
            AsyncImage(
                model = request,
                contentDescription = photo.filename,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

private fun openSafeHttpsUrl(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No browser installed to handle link; fail quietly without crashing.
    }
}
