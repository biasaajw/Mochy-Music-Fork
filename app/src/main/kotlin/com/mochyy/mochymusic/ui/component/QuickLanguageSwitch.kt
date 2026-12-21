// QuickLanguageSwitch.kt

package com.mochyy.mochymusic.ui.component

import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.SYSTEM_DEFAULT
import com.mochyy.mochymusic.i18n.AppLanguage
import com.mochyy.mochymusic.i18n.activityOrNull
import com.mochyy.mochymusic.ui.screens.settings.showAppLanguageSheet
import com.mochyy.mochymusic.ui.theme.BackdropRuntime
import com.mochyy.mochymusic.ui.utils.stableStatusBars
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * The quick language switch that sits on Home, Search and Library (patch 9).
 *
 * Each tab gives it its own resting spot; moving between the tabs slides the pill from the old spot to the new one
 * instead of popping it in and out. Tapping it opens the same language sheet Settings uses.
 */
@Composable
fun QuickLanguageSwitch(
    selectedTabRoute: String?,
    obscured: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val homeRoute = com.mochyy.mochymusic.ui.screens.Screens.Home.route
    val searchRoute = com.mochyy.mochymusic.ui.screens.Screens.Search.route
    val libraryRoute = com.mochyy.mochymusic.ui.screens.Screens.Library.route

    val onHome = selectedTabRoute == homeRoute
    val onSearch = selectedTabRoute == searchRoute
    val onLibrary = selectedTabRoute == libraryRoute
    val visible = (onHome || onSearch || onLibrary) && !obscured

    val context = LocalContext.current
    val activity = remember(context) { context.activityOrNull() }
    val language = remember(context) { AppLanguage.selection(context) }
    val overlay = LocalZoomOutOverlayState.current
    val scope = rememberCoroutineScope()
    val failure = "Bahasa tidak bisa diganti sekarang"

    val statusTop = WindowInsets.stableStatusBars.asPaddingValues().calculateTopPadding()
    // three different resting spots, one per tab: from the top right corner, measured back and down
    val targetXFromEnd = when {
        onSearch -> 134.dp
        onLibrary -> 30.dp
        else -> 22.dp
    }
    val targetY = when {
        onSearch -> statusTop + 76.dp
        onLibrary -> statusTop + 132.dp
        else -> statusTop + 78.dp
    }
    val xFromEnd by animateDpAsState(
        targetValue = targetXFromEnd,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "quickLanguageX",
    )
    val y by animateDpAsState(
        targetValue = targetY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "quickLanguageY",
    )
    val alpha by animateFloatAsState(targetValue = if (visible) 1f else 0f, label = "quickLanguageAlpha")

    if (alpha <= 0.001f) return

    val code = if (language == SYSTEM_DEFAULT) "AUTO" else Locale.forLanguageTag(language).language.uppercase(Locale.ROOT).ifBlank { language.uppercase(Locale.ROOT) }

    Box(modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -xFromEnd, y = y)
                .graphicsLayer { this.alpha = alpha }
                .clip(RoundedCornerShape(percent = 50))
                .background(BackdropRuntime.panelFill(Color(0xFF1D1D1F)))
                .clickable(enabled = activity != null) {
                    overlay.showAppLanguageSheet(selected = language) { tag ->
                        if (tag != language && activity != null) {
                            scope.launch {
                                try {
                                    AppLanguage.select(activity, tag)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    Toast.makeText(context, failure, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                }
                .padding(horizontal = 11.dp, vertical = 7.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.translate),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = code,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
