package com.example.qround.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.qround.data.OwnerType
import com.example.qround.data.QrCodeEntity
import com.example.qround.ui.AddEditFormState
import com.example.qround.ui.components.QRoundFilterPill
import com.example.qround.ui.components.QrBitmapFrame
import com.example.qround.ui.theme.QRoundColors
import com.example.qround.ui.theme.QRoundTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditQrSheet(
    formState: AddEditFormState,
    onDismiss: () -> Unit,
    onImagePicked: (Uri) -> Unit,
    onTitleChanged: (String) -> Unit,
    onOwnerTypeChanged: (OwnerType) -> Unit,
    onOwnerNameChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onPinnedChanged: (Boolean) -> Unit,
    onViewDuplicate: (QrCodeEntity) -> Unit,
    onSave: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = QRoundColors.CardBackground
    ) {
        AddEditQrSheetContent(
            formState = formState,
            onDismiss = onDismiss,
            onImagePicked = onImagePicked,
            onTitleChanged = onTitleChanged,
            onOwnerTypeChanged = onOwnerTypeChanged,
            onOwnerNameChanged = onOwnerNameChanged,
            onNotesChanged = onNotesChanged,
            onPinnedChanged = onPinnedChanged,
            onViewDuplicate = onViewDuplicate,
            onSave = onSave
        )
    }
}

@Composable
fun AddEditQrSheetContent(
    formState: AddEditFormState,
    onDismiss: () -> Unit,
    onImagePicked: (Uri) -> Unit,
    onTitleChanged: (String) -> Unit,
    onOwnerTypeChanged: (OwnerType) -> Unit,
    onOwnerNameChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onPinnedChanged: (Boolean) -> Unit,
    onViewDuplicate: (QrCodeEntity) -> Unit,
    onSave: () -> Unit
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImagePicked(uri)
        }
    }

    val isEditing = formState.editingId != null
    val hasQrPreview = (formState.extractedQr != null) || (formState.existingFileName != null)
    val saveEnabled = !formState.isSaving && !formState.saveSuccess && !formState.isInspectingImage

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = QRoundColors.PrimaryPurple,
        unfocusedBorderColor = QRoundColors.Border,
        focusedContainerColor = QRoundColors.Background,
        unfocusedContainerColor = QRoundColors.Background,
        cursorColor = QRoundColors.PrimaryPurple,
        focusedLabelColor = QRoundColors.PrimaryPurple
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEditing) "Edit QR Code" else "Add QR Code",
                style = MaterialTheme.typography.titleLarge,
                color = QRoundColors.PrimaryText
            )
            Surface(
                shape = CircleShape,
                color = QRoundColors.SoftLavenderSurface,
                border = BorderStroke(1.dp, QRoundColors.Border)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = QRoundColors.DeepPurple,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Clean 1:1 square QR preview on white card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = QRoundColors.Background,
            border = BorderStroke(1.dp, QRoundColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, QRoundColors.Border),
                    modifier = Modifier
                        .size(168.dp)
                        .aspectRatio(1f)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        QrBitmapFrame(
                            bitmap = formState.previewBitmap,
                            contentDescription = "Extracted QR code preview",
                            modifier = Modifier.fillMaxSize(),
                            framePadding = 10.dp,
                            cornerRadius = 16.dp,
                            containerColor = Color.White
                        )

                        if (formState.isInspectingImage) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.86f),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = QRoundColors.PrimaryPurple)
                                }
                            }
                        }
                    }
                }

                if (hasQrPreview && !formState.isInspectingImage) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = QRoundColors.Lavender,
                        border = BorderStroke(1.dp, QRoundColors.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = QRoundColors.PrimaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "QR detected successfully",
                                style = MaterialTheme.typography.labelMedium,
                                color = QRoundColors.DeepPurple
                            )
                        }
                    }
                }

                if (isEditing) {
                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Replace QR Image")
                    }
                }

                if (formState.imageError != null) {
                    Text(
                        text = formState.imageError,
                        style = MaterialTheme.typography.bodySmall,
                        color = QRoundColors.ErrorRed
                    )
                }
            }
        }

        // Non-blocking duplicate QR warning
        val duplicate = formState.duplicateMatch
        AnimatedVisibility(
            visible = duplicate != null,
            enter = fadeIn(tween(180)) + expandVertically(tween(180)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
        ) {
            if (duplicate != null) {
                DuplicateQrWarningBanner(
                    existing = duplicate,
                    onViewExisting = { onViewDuplicate(duplicate) }
                )
            }
        }

        OutlinedTextField(
            value = formState.title,
            onValueChange = onTitleChanged,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("QR Name *") },
            placeholder = { Text("Enter QR name") },
            isError = formState.titleError != null,
            supportingText = formState.titleError?.let { error ->
                { Text(error) }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = textFieldColors,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "QR Ownership *",
                style = MaterialTheme.typography.labelLarge,
                color = QRoundColors.PrimaryText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QRoundFilterPill(
                    label = "My QR",
                    selected = formState.ownerType == OwnerType.MINE,
                    onClick = { onOwnerTypeChanged(OwnerType.MINE) },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { tint ->
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                QRoundFilterPill(
                    label = "Someone else's QR",
                    selected = formState.ownerType == OwnerType.OTHERS,
                    onClick = { onOwnerTypeChanged(OwnerType.OTHERS) },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { tint ->
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = formState.ownerType == OwnerType.OTHERS,
            enter = fadeIn(tween(180)) + expandVertically(tween(180)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
        ) {
            OutlinedTextField(
                value = formState.ownerName,
                onValueChange = onOwnerNameChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Owner's Name *") },
                placeholder = { Text("Enter owner's name") },
                isError = formState.ownerNameError != null,
                supportingText = formState.ownerNameError?.let { error ->
                    { Text(error) }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )
        }

        OutlinedTextField(
            value = formState.notes,
            onValueChange = onNotesChanged,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Notes (optional)") },
            placeholder = { Text("Add a note about this QR...") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(16.dp),
            colors = textFieldColors,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences
            )
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = QRoundColors.Background,
            border = BorderStroke(1.dp, QRoundColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = QRoundColors.PrimaryPurple
                    )
                    Column {
                        Text(
                            text = "Pin to top",
                            style = MaterialTheme.typography.titleMedium,
                            color = QRoundColors.PrimaryText
                        )
                        Text(
                            text = "Keep this QR at the top of your collection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = QRoundColors.SecondaryText
                        )
                    }
                }

                Switch(
                    checked = formState.isPinned,
                    onCheckedChange = onPinnedChanged,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = QRoundColors.PrimaryPurple,
                        uncheckedBorderColor = QRoundColors.Border
                    )
                )
            }
        }

        val ctaShape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = if (saveEnabled) 8.dp else 0.dp,
                    shape = ctaShape,
                    ambientColor = QRoundColors.PrimaryPurple.copy(alpha = 0.35f),
                    spotColor = QRoundColors.DeepPurple.copy(alpha = 0.35f)
                )
                .clip(ctaShape)
                .background(
                    brush = QRoundColors.PrimaryGradient,
                    alpha = if (saveEnabled || formState.saveSuccess) 1f else 0.55f
                )
                .clickable(enabled = saveEnabled, onClick = onSave),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                when {
                    formState.isSaving -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Saving...",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }

                    formState.saveSuccess -> {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Saved!",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }

                    else -> {
                        Text(
                            text = "Save QR",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateQrWarningBanner(
    existing: QrCodeEntity,
    onViewExisting: () -> Unit
) {
    val warningBg = Color(0xFFFFFBEB)
    val warningBorder = Color(0xFFFDE68A)
    val warningTint = Color(0xFFB45309)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = warningBg,
        border = BorderStroke(1.dp, warningBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = warningTint,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Duplicate QR detected",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = QRoundColors.PrimaryText
                )
                Text(
                    text = "Already saved as \"${existing.title}\". You can still save another copy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QRoundColors.SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onViewExisting) {
                Text(
                    text = "View",
                    color = QRoundColors.PrimaryPurple,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddEditQrSheetContentPreview() {
    QRoundTheme {
        AddEditQrSheetContent(
            formState = AddEditFormState(
                title = "Martin's Maya",
                ownerType = OwnerType.OTHERS,
                ownerName = "Martin Tan",
                existingFileName = "sample.png",
                decodedContent = "003281010201120310..."
            ),
            onDismiss = {},
            onImagePicked = {},
            onTitleChanged = {},
            onOwnerTypeChanged = {},
            onOwnerNameChanged = {},
            onNotesChanged = {},
            onPinnedChanged = {},
            onViewDuplicate = {},
            onSave = {}
        )
    }
}
