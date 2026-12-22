package dev.factory.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Each app passes its own seed color, so two apps never look the same on older phones. */
@Composable
fun AppTheme(primary: Color, useDynamicColor: Boolean = false, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme(primary = primary)
        else -> lightColorScheme(primary = primary)
    }
    MaterialTheme(colorScheme = colors, content = content)
}

/**
 * Title bar, privacy menu and banner. The app supplies everything in between.
 * In an app for mixed ages, the birth date question comes first. In an app for children, a grown-up has to
 * answer a sum before a link opens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppFrame(
    title: String,
    privacyUrl: String,
    bannerUnit: String,
    requireParentalGate: Boolean = Ads.childDirected,
    header: (@Composable () -> Unit)? = null,
    navigation: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val ageNeeded by Ads.ageNeeded.collectAsState()
    val activity = LocalActivity.current
    if (ageNeeded && activity != null) {
        AgeScreen(onAnswer = { Ads.answerAge(activity, it) })
        return
    }
    Scaffold(
        topBar = { if (header != null) header() else TopAppBar(title = { Text(title) }, actions = { MoreMenu(privacyUrl, requireParentalGate) }) },
        bottomBar = {
            Column(Modifier.navigationBarsPadding()) {
                navigation?.invoke()
                if (header == null || bannerUnit.isNotBlank()) HorizontalDivider(Modifier.padding(bottom = 12.dp))
                BottomBanner(bannerUnit)
            }
        },
        content = content,
    )
}

@Composable
internal fun MoreMenu(privacyUrl: String, gated: Boolean, compact:Boolean=false) {
    var open by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf<(() -> Unit)?>(null) }
    val context = LocalContext.current
    val activity = LocalActivity.current
    fun leave(action: () -> Unit) {
        open = false
        if (gated) waiting = action else action()
    }
    if (compact) GlyphButton(Symbol.More,stringResource(R.string.factory_more)) { open=true }
    else TextButton(onClick = { open = true }) { Text(stringResource(R.string.factory_more)) }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.factory_privacy_policy)) },
            onClick = {
                leave {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, privacyUrl, Toast.LENGTH_LONG).show()
                    }
                }
            },
        )
        if (activity != null && Ads.needsPrivacyChoices(context)) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.factory_ad_choices)) },
                onClick = { leave { Ads.showPrivacyChoices(activity) } },
            )
        }
    }
    waiting?.let { action ->
        ParentalGate(
            onPassed = {
                waiting = null
                action()
            },
            onDismiss = { waiting = null },
        )
    }
}
