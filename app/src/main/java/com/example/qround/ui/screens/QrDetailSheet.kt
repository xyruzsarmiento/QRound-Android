package com.example.qround.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.WindowManager
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qround.R
import com.example.qround.data.OwnerType
import com.example.qround.data.QrCodeEntity
import com.example.qround.ui.components.OwnerBadge
import com.example.qround.ui.components.SavedQrImageFrame
import com.example.qround.ui.theme.QRoundColors
import com.example.qround.ui.theme.QRoundTheme
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

sealed interface SaveState {
    object Idle : SaveState
    object Loading : SaveState
    object Success : SaveState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrDetailSheet(
    item: QrCodeEntity?,
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit,
    onEdit: (QrCodeEntity) -> Unit,
    onTogglePin: (QrCodeEntity) -> Unit,
    onDelete: (QrCodeEntity) -> Unit,
    loadBitmap: suspend (String) -> Bitmap?,
    getShareUri: (String) -> Uri?,
    saveQrImage: (QrCodeEntity, (Result<Uri>) -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = QRoundColors.CardBackground
    ) {
        QrDetailSheetContent(
            item = item,
            snackbarHostState = snackbarHostState,
            onDismiss = onDismiss,
            onEdit = onEdit,
            onTogglePin = onTogglePin,
            onDelete = onDelete,
            loadBitmap = loadBitmap,
            getShareUri = getShareUri,
            saveQrImage = saveQrImage
        )
    }
}

@Composable
private fun QrDetailSheetContent(
    item: QrCodeEntity?,
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit,
    onEdit: (QrCodeEntity) -> Unit,
    onTogglePin: (QrCodeEntity) -> Unit,
    onDelete: (QrCodeEntity) -> Unit,
    loadBitmap: suspend (String) -> Bitmap?,
    getShareUri: (String) -> Uri?,
    saveQrImage: (QrCodeEntity, (Result<Uri>) -> Unit) -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var maxBrightness by remember { mutableStateOf(false) }
    var saveState by remember { mutableStateOf<SaveState>(SaveState.Idle) }

    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity, maxBrightness) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if ((window != null) && maxBrightness) {
            window.attributes = window.attributes.apply {
                screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            }
        }
        onDispose {
            if ((window != null) && maxBrightness) {
                window.attributes = window.attributes.apply {
                    screenBrightness = originalBrightness
                }
            }
        }
    }

    if (item == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = QRoundColors.PrimaryPurple)
        }
    } else {
        val formattedDate = remember(item.updatedAt) {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(item.updatedAt))
        }
        val chooserTitle = stringResource(R.string.share_qr_chooser)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OwnerBadge(item.ownerType, item.ownerName, Modifier.weight(1f, fill = false))
                Spacer(Modifier.weight(1f))
                IconButton({ onTogglePin(item) }) {
                    Icon(if (item.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin, if (item.isPinned) "Unpin" else "Pin",
                        tint = if (item.isPinned) QRoundColors.PrimaryPurple else QRoundColors.SecondaryText)
                }
                IconButton({ onEdit(item) }) { Icon(Icons.Rounded.Edit, "Edit code") }
                IconButton(onDismiss) { Icon(Icons.Rounded.Close, "Close") }
            }
            Text(item.title, style = MaterialTheme.typography.headlineMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Surface(color = QRoundColors.Mist, shape = RoundedCornerShape(28.dp),
                modifier = Modifier.widthIn(max = 364.dp).fillMaxWidth()) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    SavedQrImageFrame(item.imageFileName, loadBitmap, item.title, Modifier.fillMaxWidth().aspectRatio(1f),
                        framePadding = 18.dp, cornerRadius = 18.dp)
                    TextButton({ maxBrightness = !maxBrightness }) {
                        Icon(Icons.Rounded.BrightnessHigh, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (maxBrightness) "Restore brightness" else "Boost brightness")
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        if (saveState is SaveState.Idle) {
                            saveState = SaveState.Loading
                            saveQrImage(item) { result ->
                                scope.launch {
                                    result.onSuccess {
                                        saveState = SaveState.Success
                                        snackbarHostState.showSnackbar("Saved QR image to Pictures/QRound")
                                        kotlinx.coroutines.delay(1500)
                                        saveState = SaveState.Idle
                                    }.onFailure { e ->
                                        saveState = SaveState.Idle
                                        snackbarHostState.showSnackbar(e.localizedMessage ?: "Failed to save image")
                                    }
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp), contentPadding = PaddingValues(6.dp)
                ) {
                    Icon(Icons.Rounded.Download, null)
                    Spacer(Modifier.width(6.dp))
                    Text(when (saveState) {
                        SaveState.Loading -> "Saving..."
                        SaveState.Success -> "Saved"
                        else -> "Save"
                    })
                }
                Button(
                    onClick = {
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
                            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, QRoundColors.Border),

                    modifier = Modifier.weight(1f).heightIn(min = 52.dp), contentPadding = PaddingValues(6.dp)
                ) {
                    Icon(Icons.Rounded.Share, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
            if (!item.notes.isNullOrBlank()) {
                Column(Modifier.fillMaxWidth()) {
                    Text("Notes", style = MaterialTheme.typography.labelLarge, color = QRoundColors.SecondaryText)
                    Text(item.notes)
                }
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Updated $formattedDate", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = QRoundColors.SecondaryText)
                TextButton({ showDeleteDialog = true }) { Text("Delete code", color = QRoundColors.ErrorRed) }
            }
        }
    }

    if (showDeleteDialog && (item != null)) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = QRoundColors.CardBackground,
            title = {
                Text(
                    text = "Delete \"${item.title}\"?",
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
                        showDeleteDialog = false
                        onDelete(item)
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
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(
                        text = "Cancel",
                        color = QRoundColors.PrimaryPurple
                    )
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Preview(showBackground = true)
@Composable
private fun QrDetailSheetContentPreview() {
    QRoundTheme {
        QrDetailSheetContent(
            item = QrCodeEntity(
                id = 1,
                title = "My maribank",
                ownerType = OwnerType.MINE,
                imageFileName = "",
                decodedContent = "003281010201120310...",
                notes = "Show at checkout counter",
                isPinned = true,
                createdAt = 1765940000000L,
                updatedAt = 1765940000000L
            ),
            snackbarHostState = SnackbarHostState(),
            onDismiss = {},
            onEdit = {},
            onTogglePin = {},
            onDelete = {},
            loadBitmap = { null },
            getShareUri = { null },
            saveQrImage = { _, _ -> }
        )
    }
}
