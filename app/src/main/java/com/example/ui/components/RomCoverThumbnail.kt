package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.example.data.model.RomEntity
import com.example.ui.theme.GearPrimary
import com.example.ui.theme.GearSecondary
import java.net.URLEncoder

@Composable
fun RomCoverThumbnail(
    rom: RomEntity,
    modifier: Modifier = Modifier,
    latestSaveStateBase64: String? = null,
    showTitleOverlayInFallback: Boolean = true
) {
    val context = LocalContext.current
    val isGg = rom.genre.contains("Game Gear", ignoreCase = true) ||
            rom.filePath.endsWith(".gg", ignoreCase = true) ||
            (rom.uriString?.endsWith(".gg", ignoreCase = true) == true)

    // 1. Try decoding local savestate preview if available
    val savestateBitmap: Bitmap? = remember(latestSaveStateBase64) {
        if (!latestSaveStateBase64.isNullOrEmpty()) {
            try {
                val bytes = Base64.decode(latestSaveStateBase64, Base64.DEFAULT)
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } catch (e: Exception) {
                null
            }
        } else null
    }

    // 2. Prepare RetroArch Libretro BoxArt URL
    val boxArtUrl = remember(rom.title, isGg) {
        val sanitized = rom.title
            .replace("/", "_")
            .replace("\\", "_")
            .replace(":", "_")
            .replace("&", "_")
            .trim()
        val systemFolder = if (isGg) "Sega_-_Game_Gear" else "Sega_-_Master_System_-_Mark_III"
        try {
            val encoded = URLEncoder.encode(sanitized, "UTF-8").replace("+", "%20")
            "https://raw.githubusercontent.com/libretro-thumbnails/$systemFolder/master/Named_Boxarts/$encoded.png"
        } catch (e: Exception) {
            null
        }
    }

    val imageSource = rom.customBoxArtUri ?: boxArtUrl

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0F1520)),
        contentAlignment = Alignment.Center
    ) {
        if (savestateBitmap != null) {
            Image(
                bitmap = savestateBitmap.asImageBitmap(),
                contentDescription = rom.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!imageSource.isNullOrEmpty()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageSource)
                    .crossfade(true)
                    .build(),
                contentDescription = rom.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    DefaultRetroCartridgeArt(
                        rom = rom,
                        isGg = isGg,
                        showTitleOverlay = showTitleOverlayInFallback
                    )
                },
                error = {
                    DefaultRetroCartridgeArt(
                        rom = rom,
                        isGg = isGg,
                        showTitleOverlay = showTitleOverlayInFallback
                    )
                },
                success = {
                    SubcomposeAsyncImageContent()
                }
            )
        } else {
            DefaultRetroCartridgeArt(
                rom = rom,
                isGg = isGg,
                showTitleOverlay = showTitleOverlayInFallback
            )
        }
    }
}

@Composable
private fun DefaultRetroCartridgeArt(
    rom: RomEntity,
    isGg: Boolean,
    showTitleOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (isGg)
                        listOf(Color(0xFF0A1F2C), Color(0xFF051017))
                    else
                        listOf(Color(0xFF2C0F1A), Color(0xFF14050B))
                )
            )
            .border(
                1.dp,
                if (isGg) GearPrimary.copy(alpha = 0.4f) else GearSecondary.copy(alpha = 0.4f),
                RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Sega Authentic Color Stripe
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF0055A5))) // Sega Blue
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFEE1C25))) // Red
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF00A651))) // Green
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFCC00))) // Yellow
            }

            // Central Game Icon
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(
                                if (isGg) GearPrimary.copy(alpha = 0.35f) else GearSecondary.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = if (isGg) GearPrimary else GearSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Title Label
            if (showTitleOverlay) {
                Text(
                    text = rom.title,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    lineHeight = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = if (isGg) "GAME GEAR" else "MASTER SYSTEM",
                    color = if (isGg) GearPrimary else GearSecondary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}
