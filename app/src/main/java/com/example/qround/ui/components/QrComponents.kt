package com.example.qround.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qround.R
import com.example.qround.data.OwnerType
import com.example.qround.ui.theme.QRoundColors

@Composable
fun QrBitmapFrame(
    bitmap: Bitmap?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    framePadding: Dp = 8.dp,
    cornerRadius: Dp = 14.dp,
    containerColor: Color = Color.White
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(framePadding),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = QRoundColors.Mist,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                        tint = QRoundColors.SecondaryText.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}

@Composable
fun SavedQrImageFrame(
    fileName: String,
    loadBitmap: suspend (String) -> Bitmap?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    framePadding: Dp = 8.dp,
    cornerRadius: Dp = 14.dp,
    containerColor: Color = Color.White
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = fileName) {
        value = loadBitmap(fileName)
    }

    QrBitmapFrame(
        bitmap = bitmap,
        contentDescription = contentDescription,
        modifier = modifier,
        framePadding = framePadding,
        cornerRadius = cornerRadius,
        containerColor = containerColor
    )
}

@Composable
fun OwnerBadge(
    ownerType: OwnerType,
    ownerName: String?,
    modifier: Modifier = Modifier
) {
    val isMine = ownerType == OwnerType.MINE
    val label = if (isMine) {
        "Mine"
    } else {
        ownerName?.takeIf { it.isNotBlank() } ?: "Others"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = QRoundColors.Lavender.copy(alpha = 0.85f),
        contentColor = QRoundColors.PrimaryPurple
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isMine) Icons.Rounded.Person else Icons.Rounded.Group,
                contentDescription = null,
                tint = QRoundColors.PrimaryPurple,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = QRoundColors.DeepPurple,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
