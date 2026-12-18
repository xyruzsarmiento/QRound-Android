package com.example.qround.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.qround.R
import com.example.qround.data.OwnerType
import com.example.qround.data.QrCodeEntity
import com.example.qround.ui.OwnerFilter
import com.example.qround.ui.QrHomeUiState
import com.example.qround.ui.components.OwnerBadge
import com.example.qround.ui.components.QRoundBrandHeader
import com.example.qround.ui.components.QRoundFilterPill
import com.example.qround.ui.components.QRoundLavenderBackground
import com.example.qround.ui.components.QRoundSearchBar
import com.example.qround.ui.components.SavedQrImageFrame
import com.example.qround.ui.components.UploadQrGradientButton
import com.example.qround.ui.theme.QRoundColors
import com.example.qround.ui.theme.QRoundTheme
import kotlinx.coroutines.launch

@Composable
fun QrHomeScreen(
    uiState: QrHomeUiState,
    isExtractingUpload: Boolean,
    snackbarHostState: SnackbarHostState,
    onFilterSelected: (OwnerFilter) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onOpenScanner: () -> Unit,
    onUploadImageSelected: (Uri) -> Unit,
    onQrClick: (QrCodeEntity) -> Unit,
    onEditQr: (QrCodeEntity) -> Unit,
    onTogglePin: (QrCodeEntity) -> Unit,
    onDeleteQr: (QrCodeEntity) -> Unit,
    loadBitmap: suspend (String) -> Bitmap?,
    getShareUri: (String) -> Uri?,
    saveQrImage: (QrCodeEntity, (Result<Uri>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.share_qr_chooser)
    var pendingDeleteItem by remember { mutableStateOf<QrCodeEntity?>(null) }
    var showCameraPermissionDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadImageSelected(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onOpenScanner()
        } else {
            showCameraPermissionDialog = true
        }
    }

    val launchUploadPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val requestScanner = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onOpenScanner()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    QRoundLavenderBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            },
            floatingActionButton = {
                UploadQrGradientButton(
                    onClick = launchUploadPicker,
                    modifier = Modifier.navigationBarsPadding()
                )
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                QRoundBrandHeader()

                Spacer(modifier = Modifier.height(4.dp))

                QRoundSearchBar(
                    query = uiState.searchQuery,
                    onQueryChanged = onSearchQueryChanged,
                    onScanClick = requestScanner,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                CategoryFilterRow(
                    uiState = uiState,
                    onFilterSelected = onFilterSelected
                )

                Spacer(modifier = Modifier.height(6.dp))

                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = QRoundColors.PrimaryPurple)
                        }
                    }

                    uiState.items.isEmpty() -> {
                        val hasAnyItems = uiState.allCount > 0
                        EmptyQrState(
                            hasAnyItems = hasAnyItems,
                            selectedFilter = uiState.selectedFilter,
                            hasQuery = uiState.searchQuery.isNotBlank(),
                            onUploadClick = launchUploadPicker,
                            onScanClick = requestScanner,
                            onClearFilters = {
                                onSearchQueryChanged("")
                                onFilterSelected(OwnerFilter.ALL)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(bottom = 84.dp)
                        )
                    }

                    else -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val columns = if (maxWidth >= 600.dp) 3 else 2
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 112.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = uiState.items,
                                    key = { it.id }
                                ) { item ->
                                    QrGridCard(
                                        item = item,
                                        loadBitmap = loadBitmap,
                                        onClick = { onQrClick(item) },
                                        onTogglePin = { onTogglePin(item) },
                                        onEdit = { onEditQr(item) },
                                        onSave = {
                                            saveQrImage(item) { result ->
                                                scope.launch {
                                                    result.onSuccess {
                                                        snackbarHostState.showSnackbar("Saved QR image to Pictures/QRound")
                                                    }.onFailure { e ->
                                                        snackbarHostState.showSnackbar(e.localizedMessage ?: "Failed to save image")
                                                    }
                                                }
                                            }
                                        },
                                        onShare = {
                                            val shareUri = getShareUri(item.imageFileName)
                                            if (shareUri == null) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Image unavailable to share")
                                                }
                                            } else {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "image/png"
                                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                                    putExtra(Intent.EXTRA_TEXT, item.title)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(sendIntent, chooserTitle)
                                                )
                                            }
                                        },
                                        onDeleteRequest = { pendingDeleteItem = item },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = tween(durationMillis = 200),
                                            fadeOutSpec = tween(durationMillis = 160),
                                            placementSpec = tween(durationMillis = 200)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isExtractingUpload) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = QRoundColors.CardBackground,
                    border = BorderStroke(1.dp, QRoundColors.Border),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            color = QRoundColors.PrimaryPurple
                        )
                        Text(
                            text = "Detecting & extracting QR...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = QRoundColors.PrimaryText
                        )
                    }
                }
            }
        }
    }

    if (showCameraPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showCameraPermissionDialog = false },
            containerColor = QRoundColors.CardBackground,
            title = {
                Text(
                    text = "Camera permission needed",
                    color = QRoundColors.PrimaryText
                )
            },
            text = {
                Text(
                    text = "Allow camera access in Settings to scan QR codes directly, or upload a QR image from your gallery.",
                    color = QRoundColors.SecondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraPermissionDialog = false
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(settingsIntent)
                    }
                ) {
                    Text(
                        text = "Open Settings",
                        color = QRoundColors.PrimaryPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraPermissionDialog = false }) {
                    Text(
                        text = "Cancel",
                        color = QRoundColors.SecondaryText
                    )
                }
            }
        )
    }

    val itemToDelete = pendingDeleteItem
    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            containerColor = QRoundColors.CardBackground,
            title = {
                Text(
                    text = "Delete \"${itemToDelete.title}\"?",
                    color = QRoundColors.PrimaryText
                )
            },
            text = {
                Text(
                    text = "This removes the saved QR code and image from your phone.",
                    color = QRoundColors.SecondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteItem = null
                        onDeleteQr(itemToDelete)
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = QRoundColors.ErrorRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text(
                        text = "Cancel",
                        color = QRoundColors.PrimaryPurple
                    )
                }
            }
        )
    }
}

@Composable
private fun CategoryFilterRow(
    uiState: QrHomeUiState,
    onFilterSelected: (OwnerFilter) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            QRoundFilterPill(
                label = "All (${uiState.allCount})",
                selected = uiState.selectedFilter == OwnerFilter.ALL,
                onClick = { onFilterSelected(OwnerFilter.ALL) }
            )
        }
        item {
            QRoundFilterPill(
                label = "My QRs (${uiState.mineCount})",
                selected = uiState.selectedFilter == OwnerFilter.MINE,
                onClick = { onFilterSelected(OwnerFilter.MINE) },
                leadingIcon = { tint ->
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
        item {
            QRoundFilterPill(
                label = "Others (${uiState.othersCount})",
                selected = uiState.selectedFilter == OwnerFilter.OTHERS,
                onClick = { onFilterSelected(OwnerFilter.OTHERS) },
                leadingIcon = { tint ->
                    Icon(
                        imageVector = Icons.Outlined.Group,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun QrGridCard(
    item: QrCodeEntity,
    loadBitmap: suspend (String) -> Bitmap?,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "card_press_scale"
    )
    val pinBgColor by animateColorAsState(
        targetValue = if (item.isPinned) QRoundColors.Lavender else QRoundColors.SoftLavenderSurface,
        animationSpec = tween(durationMillis = 180),
        label = "pin_bg"
    )
    var menuExpanded by remember { mutableStateOf(false) }

    val cardShape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 6.dp,
                shape = cardShape,
                ambientColor = QRoundColors.PrimaryPurple.copy(alpha = 0.12f),
                spotColor = QRoundColors.PrimaryPurple.copy(alpha = 0.12f)
            )
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = cardShape,
        color = QRoundColors.CardBackground,
        border = BorderStroke(1.dp, QRoundColors.Border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(2.dp)
            ) {
                SavedQrImageFrame(
                    fileName = item.imageFileName,
                    loadBitmap = loadBitmap,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    framePadding = 4.dp,
                    cornerRadius = 12.dp,
                    containerColor = Color.White
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onTogglePin,
                        shape = CircleShape,
                        color = pinBgColor,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (item.isPinned) {
                                QRoundColors.PrimaryPurple.copy(alpha = 0.35f)
                            } else {
                                QRoundColors.Border
                            }
                        )
                    ) {
                        Icon(
                            imageVector = if (item.isPinned) {
                                Icons.Rounded.PushPin
                            } else {
                                Icons.Outlined.PushPin
                            },
                            contentDescription = if (item.isPinned) "Unpin QR" else "Pin QR",
                            tint = if (item.isPinned) {
                                QRoundColors.PrimaryPurple
                            } else {
                                QRoundColors.SecondaryText
                            },
                            modifier = Modifier
                                .padding(6.dp)
                                .size(14.dp)
                        )
                    }

                    Box {
                        Surface(
                            onClick = { menuExpanded = true },
                            shape = CircleShape,
                            color = QRoundColors.SoftLavenderSurface,
                            border = BorderStroke(1.dp, QRoundColors.Border)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "More actions",
                                tint = QRoundColors.DeepPurple,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(14.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = QRoundColors.CardBackground
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (item.isPinned) "Unpin" else "Pin to top") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (item.isPinned) {
                                            Icons.Outlined.PushPin
                                        } else {
                                            Icons.Rounded.PushPin
                                        },
                                        contentDescription = null,
                                        tint = QRoundColors.PrimaryPurple
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = QRoundColors.PrimaryPurple
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        tint = QRoundColors.PrimaryPurple
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onShare()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Save image") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = QRoundColors.PrimaryPurple
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSave()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete",
                                        color = QRoundColors.ErrorRed
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = QRoundColors.ErrorRed
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteRequest()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = QRoundColors.PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            OwnerBadge(
                ownerType = item.ownerType,
                ownerName = item.ownerName
            )

            val notePreview = item.notes?.trim()?.takeIf { it.isNotEmpty() }
            if (notePreview != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = notePreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = QRoundColors.SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyQrState(
    hasAnyItems: Boolean,
    selectedFilter: OwnerFilter,
    hasQuery: Boolean,
    onUploadClick: () -> Unit,
    onScanClick: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = QRoundColors.Lavender,
            border = BorderStroke(1.dp, QRoundColors.Border)
        ) {
            Icon(
                imageVector = Icons.Rounded.QrCode2,
                contentDescription = null,
                modifier = Modifier
                    .padding(18.dp)
                    .size(44.dp),
                tint = QRoundColors.PrimaryPurple
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        val headline = when {
            !hasAnyItems -> "Your QR wallet is empty"
            hasQuery -> "No matching QR codes"
            selectedFilter == OwnerFilter.MINE -> "No personal QR codes yet"
            selectedFilter == OwnerFilter.OTHERS -> "No other people's QR codes yet"
            else -> "Nothing to show"
        }

        val subtitle = when {
            !hasAnyItems -> "Scan a QR code with your camera or upload a screenshot — QRound automatically extracts a crisp QR."
            hasQuery -> "Try a different name, owner, or clear your search."
            else -> "Scan or upload a QR code and tag it under ${if (selectedFilter == OwnerFilter.MINE) "My QRs" else "Others"}."
        }

        Text(
            text = headline,
            style = MaterialTheme.typography.titleLarge,
            color = QRoundColors.PrimaryText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = QRoundColors.SecondaryText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (!hasAnyItems || (!hasQuery && selectedFilter != OwnerFilter.ALL)) {
            Row(
                modifier = Modifier
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = QRoundColors.PrimaryPurple.copy(alpha = 0.35f),
                        spotColor = QRoundColors.DeepPurple.copy(alpha = 0.35f)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(QRoundColors.PrimaryGradient)
                    .clickable(onClick = onUploadClick)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Upload QR Image",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }

            if (!hasAnyItems) {
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(onClick = onScanClick) {
                    Text(
                        text = "Scan with Camera",
                        color = QRoundColors.PrimaryPurple,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        } else {
            OutlinedButton(
                onClick = onClearFilters,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QRoundColors.Border)
            ) {
                Text(
                    text = "Show all QRs",
                    color = QRoundColors.DeepPurple
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun QrHomeScreenPreview() {
    QRoundTheme {
        QrHomeScreen(
            uiState = QrHomeUiState(
                items = listOf(
                    QrCodeEntity(
                        id = 1,
                        title = "MARTIN TAN QR",
                        ownerType = OwnerType.OTHERS,
                        ownerName = "Martin Tan",
                        imageFileName = "",
                        decodedContent = "003281010201120310...",
                        notes = "Lunch split",
                        isPinned = true,
                        createdAt = 0L,
                        updatedAt = 0L
                    ),
                    QrCodeEntity(
                        id = 2,
                        title = "My maribank",
                        ownerType = OwnerType.MINE,
                        imageFileName = "",
                        decodedContent = "003281010201120310...",
                        notes = "Primary savings",
                        isPinned = false,
                        createdAt = 0L,
                        updatedAt = 0L
                    )
                ),
                allCount = 2,
                mineCount = 1,
                othersCount = 1,
                isLoading = false
            ),
            isExtractingUpload = false,
            snackbarHostState = SnackbarHostState(),
            onFilterSelected = {},
            onSearchQueryChanged = {},
            onOpenScanner = {},
            onUploadImageSelected = {},
            onQrClick = {},
            onEditQr = {},
            onTogglePin = {},
            onDeleteQr = {},
            loadBitmap = { null },
            getShareUri = { null },
            saveQrImage = { _, _ -> }
        )
    }
}
