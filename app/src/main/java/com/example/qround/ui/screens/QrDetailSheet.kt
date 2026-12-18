package com.example.qround.ui.screens

import android.app.Activity

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close

import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.qround.R
import com.example.qround.data.OwnerType
import com.example.qround.data.QrCodeEntity
import com.example.qround.ui.components.OwnerBadge
import com.example.qround.ui.components.SavedQrImageFrame
import com.example.qround.ui.theme.QRoundColors
import com.example.qround.ui.theme.QRoundTheme
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = QRoundColors.PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionCircleIcon(
                        onClick = { onTogglePin(item) },
                        contentDescription = if (item.isPinned) "Unpin" else "Pin",
                        highlighted = item.isPinned
                    ) {
                        Icon(
                            imageVector = if (item.isPinned) {
                                Icons.Rounded.PushPin
                            } else {
                                Icons.Outlined.PushPin
                            },
                            contentDescription = null,
                            tint = if (item.isPinned) {
                                QRoundColors.PrimaryPurple
                            } else {
                                QRoundColors.DeepPurple
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    ActionCircleIcon(
                        onClick = { onEdit(item) },
                        contentDescription = "Edit QR"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = QRoundColors.DeepPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    ActionCircleIcon(
                        onClick = { showDeleteDialog = true },
                        contentDescription = "Delete QR"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = QRoundColors.ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    ActionCircleIcon(
                        onClick = onDismiss,
                        contentDescription = "Close"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = QRoundColors.SecondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OwnerBadge(
                    ownerType = item.ownerType,
                    ownerName = item.ownerName
                )
                Text(
                    text = "Saved $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = QRoundColors.SecondaryText
                )
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, QRoundColors.Border),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                SavedQrImageFrame(
                    fileName = item.imageFileName,
                    loadBitmap = loadBitmap,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxWidth(),
                    framePadding = 18.dp,
                    cornerRadius = 22.dp,
                    containerColor = Color.White
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { maxBrightness = !maxBrightness },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrightnessHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (maxBrightness) "Max" else "Bright",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }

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
                    border = BorderStroke(1.dp, if (saveState is SaveState.Success) Color(0xFF10B981) else QRoundColors.Border),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        containerColor = if (saveState is SaveState.Success) Color(0xFF10B981).copy(alpha = 0.08f) else Color.Transparent
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    when (saveState) {
                        SaveState.Idle -> {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = QRoundColors.DeepPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Save",
                                color = QRoundColors.DeepPurple,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                        SaveState.Loading -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = QRoundColors.DeepPurple
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Saving",
                                color = QRoundColors.DeepPurple,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                        SaveState.Success -> {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Saved",
                                color = Color(0xFF10B981),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                OutlinedButton(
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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = QRoundColors.DeepPurple,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Share",
                        color = QRoundColors.DeepPurple,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }



            if (!item.notes.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = QRoundColors.Background,
                    border = BorderStroke(1.dp, QRoundColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.labelLarge,
                            color = QRoundColors.SecondaryText
                        )
                        Text(
                            text = item.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = QRoundColors.PrimaryText
                        )
                    }
                }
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

@Composable
private fun ActionCircleIcon(
    onClick: () -> Unit,
    contentDescription: String,
    highlighted: Boolean = false,
    icon: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (highlighted) QRoundColors.Lavender else QRoundColors.SoftLavenderSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                QRoundColors.PrimaryPurple.copy(alpha = 0.35f)
            } else {
                QRoundColors.Border
            }
        )
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(36.dp)
                .semantics { this.contentDescription = contentDescription }
        ) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
        }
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
