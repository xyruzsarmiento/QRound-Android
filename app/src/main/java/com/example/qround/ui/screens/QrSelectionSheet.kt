package com.example.qround.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
                        text = "Select QR Code",
                        style = MaterialTheme.typography.titleLarge,
                        color = QRoundColors.PrimaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${candidates.size} QR codes detected. Choose which one to save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = QRoundColors.SecondaryText
                    )
                }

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

            candidates.forEachIndexed { index, candidate ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = QRoundColors.Background,
                    border = BorderStroke(1.dp, QRoundColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(candidate) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QrBitmapFrame(
                            bitmap = candidate.bitmap,
                            contentDescription = "Detected QR ${index + 1}",
                            modifier = Modifier.size(72.dp),
                            framePadding = 6.dp,
                            cornerRadius = 12.dp,
                            containerColor = Color.White
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "QR Code ${index + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                color = QRoundColors.PrimaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = candidate.decodedContent,
                                style = MaterialTheme.typography.bodySmall,
                                color = QRoundColors.SecondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = QRoundColors.PrimaryPurple
                        )
                    }
                }
            }
        }
    }
}
