package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.toArgb
import com.mewori.app.core.util.CustomTabLauncher
import com.mewori.app.core.util.LinkPreviewData
import com.mewori.app.core.util.LinkPreviewFetcher
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlinx.coroutines.delay

internal const val LINK_PREVIEW_FETCH_DELAY_MS = 750L

@Composable
fun LinkPreviewCards(
    noteText: String,
    allowNetworkFetch: Boolean,
    modifier: Modifier = Modifier,
    startPadding: Dp = 52.dp,
) {
    val urls = remember(noteText) { LinkPreviewFetcher.extractUrls(noteText) }
    if (urls.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = 20.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        urls.forEach { url ->
            LinkPreviewCardItem(
                url = url,
                allowNetworkFetch = allowNetworkFetch,
            )
        }
    }
}

@Composable
private fun LinkPreviewCardItem(
    url: String,
    allowNetworkFetch: Boolean,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val context = LocalContext.current

    val cachedPreview = remember(url) { LinkPreviewFetcher.peekCachedPreview(url) }
    val preview by produceState<LinkPreviewData?>(initialValue = cachedPreview, url, allowNetworkFetch) {
        val cached = LinkPreviewFetcher.peekCachedPreview(url)
        if (cached != null) {
            value = cached
            return@produceState
        }
        if (!allowNetworkFetch || !LinkPreviewFetcher.hasFetchableHost(url)) {
            value = LinkPreviewFetcher.fetchPreview(url = url, allowNetwork = false)
            return@produceState
        }
        delay(LINK_PREVIEW_FETCH_DELAY_MS)
        value = LinkPreviewFetcher.fetchPreview(url = url, allowNetwork = true)
    }

    val openUrl: () -> Unit = {
        CustomTabLauncher.openUrl(
            context = context,
            url = preview?.url ?: url,
            toolbarColor = colors.paperSurface.toArgb(),
            isDarkTheme = isDarkTheme,
        )
    }

    val data = preview
    if (data == null) {
        Surface(
            onClick = openUrl,
            shape = MaterialTheme.shapes.medium,
            color = colors.paperElevated.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, colors.paperLine),
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.paperLine),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.paperLine.copy(alpha = 0.7f)),
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        return
    }

    Surface(
        onClick = openUrl,
        shape = MaterialTheme.shapes.medium,
        color = colors.paperElevated,
        border = BorderStroke(1.2.dp, colors.sakuraPink.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(colors.sakuraDeep),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = data.siteName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.sakuraDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }

                Text(
                    text = data.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                val desc = data.description
                if (!desc.isNullOrBlank()) {
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val previewBitmap = data.imageBitmap
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(MaterialTheme.shapes.small),
                    )
                }
            }
        }
    }
}
