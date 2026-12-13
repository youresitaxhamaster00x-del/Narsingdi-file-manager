package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.model.SocialLinks
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TikTokAccent
import com.example.ui.theme.TikTokDark
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.YouTubeRed

fun openExternalLink(context: Context, url: String, fallbackError: String) {
    val cleanUrl = url.trim().let {
        if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun SocialMediaSection(
    links: SocialLinks,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = strings.socialMediaSection,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SocialBrandTile(
                label = strings.youtube,
                brandColor = YouTubeRed,
                testTag = "social_youtube_button",
                modifier = Modifier.weight(1f),
                onClick = { openExternalLink(context, links.youtubeUrl, strings.cannotOpenLink) },
                iconContent = {
                    // Custom crisp Play badge inside rounded YouTube pill
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(YouTubeRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = strings.youtube,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            )

            SocialBrandTile(
                label = strings.telegram,
                brandColor = TelegramBlue,
                testTag = "social_telegram_button",
                modifier = Modifier.weight(1f),
                onClick = { openExternalLink(context, links.telegramUrl, strings.cannotOpenLink) },
                iconContent = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(TelegramBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.telegram,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )

            SocialBrandTile(
                label = strings.whatsapp,
                brandColor = WhatsAppGreen,
                testTag = "social_whatsapp_button",
                modifier = Modifier.weight(1f),
                onClick = { openExternalLink(context, links.whatsappUrl, strings.cannotOpenLink) },
                iconContent = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(WhatsAppGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = strings.whatsapp,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )

            SocialBrandTile(
                label = strings.tiktok,
                brandColor = TikTokAccent,
                testTag = "social_tiktok_button",
                modifier = Modifier.weight(1f),
                onClick = { openExternalLink(context, links.tiktokUrl, strings.cannotOpenLink) },
                iconContent = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(TikTokDark, Color(0xFF231F20))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(24.dp)) {
                            // Stylized Cyan + Pink offset musical note emblem
                            drawCircle(
                                color = Color(0xFF25F4EE),
                                radius = size.minDimension * 0.2f,
                                center = Offset(size.width * 0.42f, size.height * 0.68f)
                            )
                            drawCircle(
                                color = Color(0xFFFE2C55),
                                radius = size.minDimension * 0.2f,
                                center = Offset(size.width * 0.48f, size.height * 0.72f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = strings.tiktok,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun SocialBrandTile(
    label: String,
    brandColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            iconContent()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
