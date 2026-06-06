package com.example.framespace

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import com.example.framespace.image.NetworkImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.framespace.network.ImageUrlUtil

@Composable
fun UserAvatar(
    name: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    if (avatarUrl.isNullOrBlank()) {
        UserAvatarFallback(name = name, size = size, modifier = modifier)
        return
    }
    NetworkImage(
        url = avatarUrl,
        contentDescription = name,
        imageType = ImageUrlUtil.ImageType.AVATAR,
        width = size,
        height = size,
        contentScale = ContentScale.Crop,
        placeholderColor = MaterialTheme.colorScheme.primaryContainer,
        errorColor = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    )
}

@Composable
fun UserAvatarFallback(
    name: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(name.take(1), fontWeight = FontWeight.Bold)
    }
}
