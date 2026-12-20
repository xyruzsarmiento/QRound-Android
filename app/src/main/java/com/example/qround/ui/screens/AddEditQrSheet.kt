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
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qround.data.OwnerType
import com.example.qround.data.QrCodeEntity
import com.example.qround.ui.AddEditFormState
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
        focusedContainerColor = QRoundColors.Mist,
        unfocusedContainerColor = Color.White,
        cursorColor = QRoundColors.PrimaryPurple,
        focusedLabelColor = QRoundColors.PrimaryPurple,
        unfocusedLabelColor = QRoundColors.SecondaryText
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (isEditing) "Edit code" else "Add to wallet", Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium)
            IconButton(onDismiss) { Icon(Icons.Rounded.Close, "Close") }
        }
        Surface(color = QRoundColors.Mist, shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                QrBitmapFrame(formState.previewBitmap, "QR preview", Modifier.size(88.dp))
                Column(Modifier.padding(start = 12.dp)) {
                    if (formState.isInspectingImage) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(when {
                        formState.isInspectingImage -> "Reading image..."
                        hasQrPreview -> "QR code ready"
                        else -> "Choose a QR image"
                    }, style = MaterialTheme.typography.titleMedium)
                    TextButton({
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, enabled = saveEnabled, contentPadding = PaddingValues(0.dp)) {
                        Text(if (hasQrPreview) "Replace image" else "Open gallery")
                    }
                }
            }
        }
        formState.imageError?.let { Text(it, color = QRoundColors.ErrorRed) }
        // Duplicate Warning Banner (Non-blocking)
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

        // 3. QR Name Text Input Component
        OutlinedTextField(
            value = formState.title,
            onValueChange = onTitleChanged,
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text(
                    text = "QR Name *",
                    fontWeight = FontWeight.SemiBold
                )
            },
            placeholder = { Text("e.g. Coffee rewards") },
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

        // 4. QR Ownership Segmented Selection
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Who owns this code?",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = QRoundColors.PrimaryText
            )


            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(OwnerType.MINE to "My QR", OwnerType.OTHERS to "Someone else's QR").forEach { (owner,label) ->
                    FilterChip(selected = formState.ownerType == owner, onClick = { onOwnerTypeChanged(owner) },
                        label = { Text(label) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        leadingIcon = { Icon(if (owner == OwnerType.MINE) Icons.Rounded.Person else Icons.Rounded.Group, null, Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(14.dp))
                }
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
                label = {
                    Text(
                        text = "Owner's Name *",
                        fontWeight = FontWeight.SemiBold
                    )
                },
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

        // 5. Notes Text Input
        OutlinedTextField(
            value = formState.notes,
            onValueChange = onNotesChanged,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Notes (Optional)") },
            placeholder = { Text("Add notes about this QR...") },
            minLines = 2,
            maxLines = 5,
            shape = RoundedCornerShape(16.dp),
            colors = textFieldColors,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences
            )
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.PushPin, null, tint = QRoundColors.PrimaryPurple)
            Text("Pin to top", Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleMedium)
            Switch(formState.isPinned, onPinnedChanged)
        }
        Button(onClick = onSave, enabled = saveEnabled, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(16.dp)) {
            Text(when {
                formState.saveSuccess -> "Saved"
                formState.isSaving -> "Saving..."
                isEditing -> "Save changes"
                else -> "Save to wallet"
            })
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
                editingId = 1L,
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
