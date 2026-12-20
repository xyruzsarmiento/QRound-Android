package com.example.qround.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qround.data.ExtractedQr
import com.example.qround.ui.components.QrBitmapFrame
import com.example.qround.ui.theme.QRoundColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrSelectionSheet(
    candidates: List<ExtractedQr>,
    onSelect: (ExtractedQr) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = QRoundColors.CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Choose a code",
                        style = MaterialTheme.typography.headlineMedium,
                        color = QRoundColors.PrimaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${candidates.size} codes found in this image. Tap one to save it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = QRoundColors.SecondaryText
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = QRoundColors.Mist,
                    border = BorderStroke(1.dp, QRoundColors.Border)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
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


            candidates.chunked(2).forEachIndexed { row, pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEachIndexed { column, candidate ->
                        val number = row * 2 + column + 1
                        Surface(
                            onClick = { onSelect(candidate) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            color = QRoundColors.Mist,
                            border = BorderStroke(1.dp, QRoundColors.Border)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                QrBitmapFrame(candidate.bitmap, "Detected QR $number",
                                    Modifier.fillMaxWidth().aspectRatio(1f), framePadding = 10.dp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Code $number", Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleMedium)
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                                        tint = QRoundColors.PrimaryPurple)
                                }
                                Text(candidate.decodedContent, style = MaterialTheme.typography.bodySmall,
                                    color = QRoundColors.SecondaryText, minLines = 2,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
