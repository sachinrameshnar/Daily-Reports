@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.pdf.PdfGeneratorService
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme

@Composable
fun ReportDocumentView(
    report: DailyReport,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val viewerBg = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)

    var renderedBitmap by remember(report) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(report) { mutableStateOf(true) }
    var renderError by remember(report) { mutableStateOf(false) }

    var zoomScale by remember(report) { mutableFloatStateOf(1f) }
    var panOffset by remember(report) { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(report) {
        isLoading = true
        renderError = false
        zoomScale = 1f
        panOffset = Offset.Zero
        try {
            val bmp = PdfGeneratorService.renderSingleReportPreviewBitmap(context, report)
            renderedBitmap = bmp
        } catch (_: Exception) {
            renderError = true
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(viewerBg)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Subtle PDF-viewer toolbar strip (page chip + zoom hint/reset)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isDark) Color(0xFF0F172A) else Color.White.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Page 1 / 1  •  A4 PDF",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isDark) Color(0xFF0F172A) else Color.White.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                onClick = {
                    AppHaptics.trigger(context)
                    if (zoomScale > 1.05f) {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    } else {
                        zoomScale = 2f
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (zoomScale > 1.05f) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (zoomScale > 1.05f) {
                            "${(zoomScale * 100).toInt()}% • Reset"
                        } else {
                            "Double-tap / Pinch Zoom"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        when {
            isLoading -> {
                val shimmerTransition = rememberInfiniteTransition(label = "pdf_shimmer")
                val shimmerOffset by shimmerTransition.animateFloat(
                    initialValue = -300f,
                    targetValue = 900f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "pdf_shimmer_offset"
                )
                val shimmerColors = if (isDark) {
                    listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF1E293B))
                } else {
                    listOf(Color(0xFFE2E8F0), Color(0xFFF8FAFC), Color(0xFFE2E8F0))
                }
                val shimmerBrush = Brush.linearGradient(
                    colors = shimmerColors,
                    start = Offset(shimmerOffset - 220f, 0f),
                    end = Offset(shimmerOffset + 220f, 120f)
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 260.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isDark) Color(0xFF0F172A) else Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(0.8.dp, if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(shimmerBrush)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(shimmerBrush)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.50f)
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(shimmerBrush)
                                )
                            }
                        }
                        HorizontalDivider(color = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
                        repeat(5) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(shimmerBrush)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1.6f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(shimmerBrush)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(shimmerBrush)
                                )
                            }
                        }
                        Text(
                            text = "Generating PDF preview...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            renderError || renderedBitmap == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Unable to load PDF preview. Please tap 'View PDF' below.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            else -> {
                val bmp = renderedBitmap!!
                val ratio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                val scrollState = rememberScrollState()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp)
                        .clipToBounds()
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(report) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.05f) {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.1f
                                    }
                                }
                            )
                        }
                        .pointerInput(report) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (zoomScale * zoom).coerceIn(1f, 3.5f)
                                if (newScale <= 1.02f) {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    zoomScale = newScale
                                    val maxX = (viewportSize.width * (newScale - 1f)) / 2f
                                    val maxY = (viewportSize.height * (newScale - 1f)) / 2f
                                    val updated = panOffset + pan
                                    panOffset = Offset(
                                        x = updated.x.coerceIn(-maxX, maxX),
                                        y = updated.y.coerceIn(-maxY, maxY)
                                    )
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState, enabled = zoomScale <= 1.05f)
                    ) {
                        var imageVisible by remember(bmp) { mutableStateOf(false) }
                        LaunchedEffect(bmp) { imageVisible = true }
                        val previewAlpha by animateFloatAsState(
                            targetValue = if (imageVisible) 1f else 0f,
                            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                            label = "pdf_preview_fade_in"
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio)
                                .graphicsLayer {
                                    alpha = previewAlpha
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                },
                            shape = RoundedCornerShape(4.dp),
                            color = Color.White,
                            shadowElevation = 6.dp,
                            border = BorderStroke(0.8.dp, Color(0xFFCBD5E1))
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Daily Report PDF Preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
