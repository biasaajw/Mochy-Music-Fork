// WallpaperPickerSheet.kt

package com.mochyy.mochymusic.ui.screens.settings.appearance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R

/**
 * The two places a wallpaper picture can come from: the gallery (the system photo picker, the grid of pictures and
 * albums most phones show) and the file manager (the system folder browser, for a picture kept in Downloads, on a
 * memory card, or on a cloud drive the phone's file manager can open). Both hand back a uri that is copied into the
 * app's own storage, so no storage permission is ever asked for.
 */
internal class WallpaperSourceActions(
    val gallery: () -> Unit,
    val files: () -> Unit,
)

@Composable
internal fun rememberWallpaperSourceActions(onPicked: (Uri) -> Unit): WallpaperSourceActions {
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPicked(uri)
    }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPicked(uri)
    }
    return remember(gallery, files) {
        WallpaperSourceActions(
            gallery = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            files = { files.launch(arrayOf("image/*")) },
        )
    }
}

/** the small sheet that asks where the picture comes from */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WallpaperSourceSheet(
    actions: WallpaperSourceActions,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(R.string.p11_wallpaper_pick_from),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            WallpaperSourceRow(
                icon = painterResource(R.drawable.image),
                title = stringResource(R.string.p11_wallpaper_gallery),
                description = stringResource(R.string.p11_wallpaper_gallery_desc),
                onClick = {
                    onDismiss()
                    actions.gallery()
                },
            )
            WallpaperSourceRow(
                icon = painterResource(R.drawable.folder),
                title = stringResource(R.string.p11_wallpaper_files),
                description = stringResource(R.string.p11_wallpaper_files_desc),
                onClick = {
                    onDismiss()
                    actions.files()
                },
            )
        }
    }
}

@Composable
private fun WallpaperSourceRow(
    icon: Painter,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
