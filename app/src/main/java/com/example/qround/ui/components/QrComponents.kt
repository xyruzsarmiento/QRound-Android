package com.example.qround.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qround.R
import com.example.qround.data.OwnerType
import com.example.qround.ui.theme.QRoundColors

@Composable
fun QRoundLavenderBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QRoundColors.Background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle top-left organic lavender curve inspired by the QRound logo
            val topLeftCurve = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.62f, 0f)
                cubicTo(
                    w * 0.42f, h * 0.08f,
                    w * 0.22f, h * 0.14f,
                    0f, h * 0.26f
                )
                close()
            }
            drawPath(
                path = topLeftCurve,
                brush = Brush.linearGradient(
                    colors = listOf(
                        QRoundColors.Lavender.copy(alpha = 0.72f),
                        QRoundColors.LightPurple.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    start = Offset.Zero,
                    end = Offset(w * 0.55f, h * 0.26f)
                )
            )

            // Subtle top-right lavender glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        QRoundColors.Lavender.copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.94f, h * 0.06f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.94f, h * 0.06f)
            )

            // Subtle bottom-right organic curve behind the Upload QR area
            val bottomRightCurve = Path().apply {
                moveTo(w, h)
                lineTo(w * 0.24f, h)
                cubicTo(
                    w * 0.48f, h * 0.91f,
                    w * 0.76f, h * 0.85f,
                    w, h * 0.72f
                )
                close()
            }
            drawPath(
                path = bottomRightCurve,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        QRoundColors.Lavender.copy(alpha = 0.65f),
                        QRoundColors.LightPurple.copy(alpha = 0.14f)
                    ),
                    start = Offset(w * 0.3f, h * 0.75f),
                    end = Offset(w, h)
                )
            )
        }
        content()
    }
}

@Composable
fun QRoundBrandHeader(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_qround_logo),
            contentDescription = "QRound logo",
            modifier = Modifier.size(38.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "QRound",
            style = MaterialTheme.typography.headlineMedium,
            color = QRoundColors.PrimaryText,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun QRoundSearchBar(
    query: String,
    onQueryChanged: (String) -> Unit,
    onScanClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) QRoundColors.PrimaryPurple else QRoundColors.Border,
        animationSpec = tween(durationMillis = 180),
        label = "search_border_color"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 1.5.dp else 1.dp,
        animationSpec = tween(durationMillis = 180),
        label = "search_border_width"
    )
    val shadowElevation by animateDpAsState(
        targetValue = if (isFocused) 8.dp else 3.dp,
        animationSpec = tween(durationMillis = 180),
        label = "search_shadow"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isFocused) QRoundColors.PrimaryPurple else QRoundColors.DeepPurple,
        animationSpec = tween(durationMillis = 180),
        label = "search_icon_color"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = shadowElevation,
                shape = RoundedCornerShape(18.dp),
                ambientColor = QRoundColors.PrimaryPurple.copy(alpha = 0.16f),
                spotColor = QRoundColors.PrimaryPurple.copy(alpha = 0.16f)
            ),
        shape = RoundedCornerShape(18.dp),
        color = QRoundColors.CardBackground,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search name, person, or QR content...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = QRoundColors.SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChanged,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = QRoundColors.PrimaryText
                    ),
                    cursorBrush = SolidColor(QRoundColors.PrimaryPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChanged("") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = QRoundColors.SecondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            ScannerSearchButton(onClick = onScanClick)
        }
    }
}

@Composable
private fun ScannerSearchButton(
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "scan_button_scale"
    )

    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 5.dp,
                shape = CircleShape,
                ambientColor = QRoundColors.PrimaryPurple.copy(alpha = 0.35f),
                spotColor = QRoundColors.DeepPurple.copy(alpha = 0.35f)
            )
            .clip(CircleShape)
            .background(QRoundColors.PrimaryGradient)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.QrCodeScanner,
            contentDescription = "Scan QR code",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun QRoundFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable ((Color) -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "pill_scale"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else QRoundColors.PrimaryText,
        animationSpec = tween(durationMillis = 180),
        label = "pill_text_color"
    )
    val iconColor by animateColorAsState(
        targetValue = if (selected) Color.White else QRoundColors.DeepPurple,
        animationSpec = tween(durationMillis = 180),
        label = "pill_icon_color"
    )

    val pillShape = RoundedCornerShape(50)
    val backgroundModifier = if (selected) {
        Modifier
            .shadow(
                elevation = 8.dp,
                shape = pillShape,
                ambientColor = QRoundColors.PrimaryPurple.copy(alpha = 0.35f),
                spotColor = QRoundColors.DeepPurple.copy(alpha = 0.35f)
            )
            .background(QRoundColors.PrimaryGradient, pillShape)
    } else {
        Modifier
            .background(QRoundColors.CardBackground, pillShape)
            .border(1.dp, QRoundColors.Border, pillShape)
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(pillShape)
            .then(backgroundModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            leadingIcon(iconColor)
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun UploadQrGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "upload_fab_scale"
    )
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = QRoundColors.PrimaryPurple.copy(alpha = 0.42f),
                spotColor = QRoundColors.DeepPurple.copy(alpha = 0.42f)
            )
            .clip(shape)
            .background(QRoundColors.PrimaryGradient, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = QRoundColors.PrimaryPurple,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = "Upload QR",
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White
        )
    }
}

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
                            color = QRoundColors.SoftLavenderSurface,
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
        color = QRoundColors.Lavender,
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
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
