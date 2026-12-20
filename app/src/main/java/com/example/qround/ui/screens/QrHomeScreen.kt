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
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.qround.R
import com.example.qround.data.OwnerType
import com.example.qround.data.QrCodeEntity
import com.example.qround.ui.OwnerFilter
import com.example.qround.ui.QrHomeUiState
import com.example.qround.ui.components.SavedQrImageFrame
import com.example.qround.ui.theme.QRoundColors
import com.example.qround.ui.theme.QRoundTheme
import kotlinx.coroutines.launch

// Shift the sky from blue to lavender while keeping neutral clouds white.
private val lavenderSky = ColorFilter.colorMatrix(
    ColorMatrix(floatArrayOf(
        0f, 1f, 0f, 0f, 0f,
        1f, 0f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))
)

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
    saveQrImage: (QrCodeEntity, (Result<Uri>) -> Unit) -> Unit,
    onCheckForUpdates: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.share_qr_chooser)
    var pendingDeleteItem by remember { mutableStateOf<QrCodeEntity?>(null) }
    var showCameraPermissionDialog by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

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

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                Surface(color = Color.White, shadowElevation = 6.dp) {
                    Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                        Row(Modifier.widthIn(max = 580.dp).fillMaxWidth().padding(16.dp, 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = launchUploadPicker, enabled = !isExtractingUpload,
                                modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                                shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, QRoundColors.Border),
                                contentPadding = PaddingValues(8.dp)) {
                                Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(21.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Upload")
                            }
                            Button(onClick = requestScanner, enabled = !isExtractingUpload,
                                modifier = Modifier.weight(1.2f).heightIn(min = 54.dp),
                                shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(8.dp)) {
                                Icon(Icons.Rounded.QrCodeScanner, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Scan QR")
                            }
                        }
                    }
                }
            }
        ) { insets ->
            Box(Modifier.fillMaxSize().padding(bottom = insets.calculateBottomPadding())
                .consumeWindowInsets(insets).imePadding(), contentAlignment = Alignment.TopCenter) {
                Image(painterResource(R.drawable.sky), null, Modifier.fillMaxWidth().height(244.dp),
                    contentScale = ContentScale.Crop, colorFilter = lavenderSky)
                Box(Modifier.fillMaxWidth().height(246.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = .35f), QRoundColors.Background))))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(330.dp),
                    modifier = Modifier.widthIn(max = 1100.dp).fillMaxSize().statusBarsPadding(),
                    contentPadding = PaddingValues(18.dp, 10.dp, 18.dp, 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(painterResource(R.drawable.festive_qround_logo_with_santa_hat), null, Modifier.size(32.dp))
                                Text("QRound", Modifier.padding(start = 8.dp).weight(1f),
                                    style = MaterialTheme.typography.titleLarge)
                                FilledIconButton(onClick = { showProfileSheet = true },
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = QRoundColors.PrimaryText)) {
                                    Icon(Icons.Rounded.PersonOutline, "Wallet profile and updates")
                                }
                            }
                            WalletTitle("Your ", "wallet")
                            OutlinedTextField(value = uiState.searchQuery, onValueChange = onSearchQueryChanged,
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White,
                                    focusedContainerColor = Color.White, unfocusedBorderColor = QRoundColors.Border),
                                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                placeholder = { Text("Search saved codes") },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) IconButton({ onSearchQueryChanged("") }) {
                                        Icon(Icons.Rounded.Close, "Clear search")
                                    }
                                })
                            Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(Triple(OwnerFilter.ALL, "All", uiState.allCount),
                                    Triple(OwnerFilter.MINE, "Mine", uiState.mineCount),
                                    Triple(OwnerFilter.OTHERS, "Others", uiState.othersCount)).forEach { (filter,label,count) ->
                                    val selected = filter == uiState.selectedFilter
                                    Column(Modifier.selectable(selected, role = Role.Tab, onClick = { onFilterSelected(filter) }),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$label  $count", Modifier.padding(12.dp, 14.dp),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) QRoundColors.PrimaryPurple else QRoundColors.SecondaryText)
                                        Box(Modifier.size(48.dp, 3.dp).background(if (selected) QRoundColors.PrimaryPurple else Color.Transparent, CircleShape))
                                    }
                                }
                            }
                            HorizontalDivider(color = QRoundColors.Border)
                        }
                    }
                    if (uiState.isLoading || uiState.items.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (uiState.isLoading) CircularProgressIndicator() else {
                                    val empty = uiState.allCount == 0 && uiState.searchQuery.isBlank()
                                    Icon(if (empty) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.SearchOff,
                                        null, Modifier.size(64.dp).background(QRoundColors.Lavender, CircleShape).padding(16.dp), QRoundColors.PrimaryPurple)
                                    Text(if (empty) "Save your first code" else "No matching codes", style = MaterialTheme.typography.titleLarge)
                                    if (empty) Text("Scan a QR or upload an image to keep it handy on this phone.",
                                        textAlign = TextAlign.Center, color = QRoundColors.SecondaryText)
                                    else TextButton({ onSearchQueryChanged(""); onFilterSelected(OwnerFilter.ALL) }) { Text("Show all codes") }
                                }
                            }
                        }
                    } else {
                        items(uiState.items, key = { it.id }) { item ->
                            WalletEntry(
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
                                onDeleteRequest = { pendingDeleteItem = item }
                            )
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
                            text = "Reading your image...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = QRoundColors.PrimaryText
                        )
                    }
                }
            }
        }
    }

    if (showProfileSheet) {
        AccountProfileSheet(
            uiState = uiState,
            onCheckForUpdates = onCheckForUpdates,
            onDismiss = { showProfileSheet = false }
        )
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
private fun WalletEntry(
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

    var menuExpanded by remember { mutableStateOf(false) }
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        color = Color.White, shadowElevation = 1.dp,
        border = BorderStroke(1.dp, if (item.isPinned) Color(0xFFD4BEFA) else QRoundColors.Border)) {
        Row(Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            SavedQrImageFrame(item.imageFileName, loadBitmap, item.title,
                Modifier.size(76.dp).border(1.dp, QRoundColors.Border, RoundedCornerShape(14.dp)))
            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (item.isPinned) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PushPin, null, Modifier.size(14.dp), QRoundColors.PrimaryPurple)
                    Text(" Pinned", style = MaterialTheme.typography.labelSmall, color = QRoundColors.PrimaryPurple)
                }
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontSize = 17.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(if (item.ownerType == OwnerType.MINE) "Mine" else item.ownerName ?: "Others",
                    item.notes?.takeIf { it.isNotBlank() }).joinToString("  \u00b7  "),
                    style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = QRoundColors.SecondaryText)
            }
            Box {
                IconButton({ menuExpanded = true }) { Icon(Icons.Rounded.MoreHoriz, "Actions for ${item.title}") }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = QRoundColors.CardBackground
                ) {
                    DropdownMenuItem(
                        text = { Text(if (item.isPinned) "Unpin" else "Pin to top") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (item.isPinned) Icons.Outlined.PushPin else Icons.Rounded.PushPin,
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
                        text = { Text("Edit details") },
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
                        text = { Text("Share QR") },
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
}

@Composable
private fun WalletTitle(lead: String, accent: String) {
    Text(androidx.compose.ui.text.buildAnnotatedString {
        append(lead)
        pushStyle(androidx.compose.ui.text.SpanStyle(color = QRoundColors.PrimaryPurple,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Normal))
        append(accent)
        pop()
    }, Modifier.padding(vertical = 14.dp), style = MaterialTheme.typography.headlineMedium,
        fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-1.4).sp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountProfileSheet(uiState: QrHomeUiState, onCheckForUpdates: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White, dragHandle = null,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Box {
                Image(painterResource(R.drawable.sky), null, Modifier.fillMaxWidth().height(140.dp), contentScale = ContentScale.Crop, colorFilter = lavenderSky)
                Column(Modifier.fillMaxWidth().background(Color.White.copy(alpha = .55f)).padding(22.dp)) {
                    Image(painterResource(R.drawable.festive_qround_logo_with_santa_hat), null, Modifier.size(40.dp))
                    WalletTitle("QRound ", "wallet")
                }
                IconButton(onDismiss, Modifier.align(Alignment.TopEnd)) { Icon(Icons.Rounded.Close, "Close") }
            }
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("Saved" to uiState.allCount, "Mine" to uiState.mineCount, "Others" to uiState.othersCount).forEach { (label,count) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$count", style = MaterialTheme.typography.headlineMedium)
                            Text(label, color = QRoundColors.SecondaryText)
                        }
                    }
                }
                HorizontalDivider()
                Text("Your codes are stored on this phone. Pin the ones you use most to keep them at the top.")
                Text("QRound $version", style = MaterialTheme.typography.labelLarge)
                Button({ onDismiss(); onCheckForUpdates() }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) {
                    Text("Check for updates")
                }
            }
        }
    }
}

@Preview(name = "Phone", showBackground = true, widthDp = 360, heightDp = 780)
@Preview(name = "Tablet", showBackground = true, widthDp = 800, heightDp = 1024)
@Preview(name = "Wide", showBackground = true, widthDp = 1280, heightDp = 800)
@Composable
private fun QrHomeScreenPreview() = WalletPreview(false)

@Preview(name = "Empty wallet", widthDp = 320, heightDp = 640, fontScale = 1.2f)
@Composable
private fun EmptyWalletPreview() = WalletPreview(true)

@Composable
private fun WalletPreview(empty: Boolean) {
    QRoundTheme {
        QrHomeScreen(
            uiState = if (empty) QrHomeUiState(isLoading = false) else QrHomeUiState(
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
