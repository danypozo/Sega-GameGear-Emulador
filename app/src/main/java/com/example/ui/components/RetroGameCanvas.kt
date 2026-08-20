package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScaleMode
import com.example.data.model.ScaleMultiplier
import com.example.data.model.ShaderFilter
import com.example.data.model.TranslatedOverlayBlock
import com.example.ui.theme.GearScreenBezel
import kotlin.math.roundToInt

@Composable
fun RetroGameCanvas(
    framebuffer: IntArray?,
    scaleMode: ScaleMode,
    scaleMultiplier: ScaleMultiplier = ScaleMultiplier.AUTO,
    shaderFilter: ShaderFilter,
    showBezel: Boolean = false,
    translatedBlocks: List<TranslatedOverlayBlock> = emptyList(),
    onBlockClick: ((TranslatedOverlayBlock) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isSms = framebuffer != null && framebuffer.size == 256 * 192
    val (nativeWidth, nativeHeight) = if (isSms) 256 to 192 else 160 to 144

    // Reusable single Bitmap instance sized for current display mode
    val gameBitmap = remember(nativeWidth, nativeHeight) {
        val bmp = Bitmap.createBitmap(nativeWidth, nativeHeight, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.BLACK)
        bmp
    }

    if (framebuffer != null && framebuffer.size == nativeWidth * nativeHeight) {
        gameBitmap.setPixels(framebuffer, 0, nativeWidth, 0, 0, nativeWidth, nativeHeight)
    }

    val nativeAspect = nativeWidth.toFloat() / nativeHeight.toFloat()
    val screenAspectRatio = when (scaleMode) {
        ScaleMode.PIXEL_PERFECT, ScaleMode.ASPECT_RATIO -> nativeAspect
        ScaleMode.STRETCH_4_3 -> 4f / 3f // 4:3
        ScaleMode.FULLSCREEN_FIT -> nativeAspect
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (showBezel) {
            // Optional Decorative Bezel Frame perfectly centered
            Box(
                modifier = Modifier
                    .fillMaxSize(0.96f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(GearScreenBezel)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                GameScreenDisplay(
                    bitmap = gameBitmap,
                    nativeWidth = nativeWidth,
                    nativeHeight = nativeHeight,
                    screenAspectRatio = screenAspectRatio,
                    scaleMultiplier = scaleMultiplier,
                    scaleMode = scaleMode,
                    shaderFilter = shaderFilter,
                    frameTrigger = framebuffer,
                    translatedBlocks = translatedBlocks,
                    onBlockClick = onBlockClick,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            // Clean direct display occupying exact aspect ratio without recuadros or borders
            GameScreenDisplay(
                bitmap = gameBitmap,
                nativeWidth = nativeWidth,
                nativeHeight = nativeHeight,
                screenAspectRatio = screenAspectRatio,
                scaleMultiplier = scaleMultiplier,
                scaleMode = scaleMode,
                shaderFilter = shaderFilter,
                frameTrigger = framebuffer,
                translatedBlocks = translatedBlocks,
                onBlockClick = onBlockClick,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun GameScreenDisplay(
    bitmap: Bitmap,
    nativeWidth: Int,
    nativeHeight: Int,
    screenAspectRatio: Float,
    scaleMultiplier: ScaleMultiplier,
    scaleMode: ScaleMode,
    shaderFilter: ShaderFilter,
    frameTrigger: Any?,
    translatedBlocks: List<TranslatedOverlayBlock>,
    onBlockClick: ((TranslatedOverlayBlock) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val srcRect = remember(nativeWidth, nativeHeight) { Rect(0, 0, nativeWidth, nativeHeight) }
    val dstRect = remember { Rect() }
    val paint = remember(shaderFilter) {
        Paint().apply {
            when (shaderFilter) {
                ShaderFilter.SMOOTH_BILINEAR -> {
                    isFilterBitmap = true
                    isAntiAlias = true
                    isDither = false
                }
                ShaderFilter.HQ_SPRITE_SMOOTH -> {
                    isFilterBitmap = true
                    isAntiAlias = true
                    isDither = true
                }
                else -> {
                    isFilterBitmap = false
                    isAntiAlias = false
                    isDither = false
                }
            }
        }
    }

    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("game_screen_canvas"),
        contentAlignment = Alignment.Center
    ) {
        val canvasWidth = constraints.maxWidth.toFloat()
        val canvasHeight = constraints.maxHeight.toFloat()

        val (drawW, drawH) = if (canvasWidth > 0f && canvasHeight > 0f) {
            computeScaledDimensions(
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                nativeWidth = nativeWidth,
                nativeHeight = nativeHeight,
                screenAspectRatio = screenAspectRatio,
                scaleMultiplier = scaleMultiplier,
                scaleMode = scaleMode
            )
        } else 0f to 0f

        val left = ((canvasWidth - drawW) / 2f).coerceAtLeast(0f)
        val top = ((canvasHeight - drawH) / 2f).coerceAtLeast(0f)
        dstRect.set(left.toInt(), top.toInt(), (left + drawW).toInt(), (top + drawH).toInt())

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (drawW <= 0f || drawH <= 0f) return@Canvas

            // Read frameTrigger so Compose triggers redraw on each frame
            @Suppress("UNUSED_VARIABLE")
            val trigger = frameTrigger

            // Draw bitmap directly with requested pixel interpolation
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawBitmap(bitmap, srcRect, dstRect, paint)
            }

            // Apply CRT Scanlines shader overlay within dstRect
            if (shaderFilter == ShaderFilter.CRT_SCANLINES) {
                drawCrtScanlines(left, top, drawW, drawH)
            }

            // Apply Game Gear / LCD Subpixel Grid shader overlay within dstRect
            if (shaderFilter == ShaderFilter.LCD_GRID) {
                drawLcdGrid(left, top, drawW, drawH, nativeWidth, nativeHeight)
            }
        }

        // Seamless in-game translated dialogue rendered directly in screen coordinates
        if (translatedBlocks.isNotEmpty() && drawW > 0f && drawH > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                translatedBlocks.forEach { block ->
                    val blockLeftPx = left + (block.normLeft * drawW)
                    val blockTopPx = top + (block.normTop * drawH)
                    val blockWidthPx = (block.normWidth * drawW).coerceAtLeast(30f)
                    val blockHeightPx = (block.normHeight * drawH).coerceAtLeast(14f)

                    val blockWidthDp = with(density) { blockWidthPx.toDp() }
                    val blockHeightDp = with(density) { blockHeightPx.toDp() }

                    Surface(
                        modifier = Modifier
                            .offset { IntOffset(blockLeftPx.roundToInt(), blockTopPx.roundToInt()) }
                            .widthIn(min = blockWidthDp)
                            .heightIn(min = blockHeightDp)
                            .clickable { onBlockClick?.invoke(block) },
                        color = Color.Black.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(2.dp)
                    ) {
                        Text(
                            text = block.translatedText,
                            color = Color(0xFFFFFBEA), // Clean authentic retro font color
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun computeScaledDimensions(
    canvasWidth: Float,
    canvasHeight: Float,
    nativeWidth: Int,
    nativeHeight: Int,
    screenAspectRatio: Float,
    scaleMultiplier: ScaleMultiplier,
    scaleMode: ScaleMode
): Pair<Float, Float> {
    // 1. Explicit fixed integer multipliers (1x, 2x, 3x, 4x, 5x)
    if (scaleMultiplier.multiplier in 1..10) {
        val mult = scaleMultiplier.multiplier.toFloat()
        val w = nativeWidth * mult
        val h = nativeHeight * mult
        return if (w <= canvasWidth && h <= canvasHeight) {
            w to h
        } else {
            val fitScale = minOf(canvasWidth / w, canvasHeight / h)
            (w * fitScale) to (h * fitScale)
        }
    }

    // 2. Auto scaling according to selected ScaleMode
    return when (scaleMode) {
        ScaleMode.PIXEL_PERFECT -> {
            val maxMult = maxOf(1, minOf((canvasWidth / nativeWidth).toInt(), (canvasHeight / nativeHeight).toInt()))
            (nativeWidth * maxMult.toFloat()) to (nativeHeight * maxMult.toFloat())
        }
        ScaleMode.ASPECT_RATIO -> {
            val targetAspect = screenAspectRatio
            val viewAspect = canvasWidth / canvasHeight
            if (viewAspect > targetAspect) {
                (canvasHeight * targetAspect) to canvasHeight
            } else {
                canvasWidth to (canvasWidth / targetAspect)
            }
        }
        ScaleMode.STRETCH_4_3 -> {
            val targetAspect = 4f / 3f
            val viewAspect = canvasWidth / canvasHeight
            if (viewAspect > targetAspect) {
                (canvasHeight * targetAspect) to canvasHeight
            } else {
                canvasWidth to (canvasWidth / targetAspect)
            }
        }
        ScaleMode.FULLSCREEN_FIT -> {
            canvasWidth to canvasHeight
        }
    }
}

private fun DrawScope.drawCrtScanlines(left: Float, top: Float, width: Float, height: Float) {
    val step = 4.dp.toPx()
    var y = top
    val bottom = top + height
    while (y < bottom) {
        drawLine(
            color = Color(0x35000000),
            start = Offset(left, y),
            end = Offset(left + width, y),
            strokeWidth = 1.2.dp.toPx()
        )
        y += step
    }
}

private fun DrawScope.drawLcdGrid(left: Float, top: Float, width: Float, height: Float, nativeWidth: Int, nativeHeight: Int) {
    val cellW = width / nativeWidth.toFloat()
    val cellH = height / nativeHeight.toFloat()

    // Horizontal pixel grid lines
    var y = top
    val bottom = top + height
    while (y < bottom) {
        drawLine(
            color = Color(0x18000000),
            start = Offset(left, y),
            end = Offset(left + width, y),
            strokeWidth = 0.5.dp.toPx()
        )
        y += cellH
    }

    // Vertical pixel grid lines
    var x = left
    val right = left + width
    while (x < right) {
        drawLine(
            color = Color(0x18000000),
            start = Offset(x, top),
            end = Offset(x, bottom),
            strokeWidth = 0.5.dp.toPx()
        )
        x += cellW
    }
}
