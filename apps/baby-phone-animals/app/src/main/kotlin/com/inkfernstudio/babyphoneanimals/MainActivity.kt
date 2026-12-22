package com.inkfernstudio.babyphoneanimals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inkfernstudio.babyphoneanimals.logic.Item
import com.inkfernstudio.babyphoneanimals.logic.Items
import dev.factory.core.JsonStore
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.AppFrame
import dev.factory.ui.AppTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Ads.start(this, AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, BuildConfig.INTERSTITIAL_UNIT))
        val store = JsonStore(File(filesDir, "items.json"), Items.serializer(), Items())
        setContent {
            AppTheme(primary = Color(0xFF00696F)) {
                AppFrame(
                    title = stringResource(R.string.app_name),
                    privacyUrl = stringResource(R.string.privacy_url),
                    bannerUnit = BuildConfig.BANNER_UNIT,
                ) { padding ->
                    var items by remember { mutableStateOf(store.load()) }
                    ItemsScreen(
                        items = items,
                        onChange = {
                            items = it
                            store.save(it)
                        },
                        modifier = Modifier.padding(padding),
                    )
                }
            }
        }
    }
}

/** Placeholder screen. Replace it with the one job that SPEC.md describes. */
@Composable
fun ItemsScreen(items: Items, onChange: (Items) -> Unit, modifier: Modifier = Modifier) {
    var draft by rememberSaveable { mutableStateOf("") }
    var undo by remember { mutableStateOf<Items?>(null) }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text(stringResource(R.string.new_item)) },
                singleLine = true,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Button(
                enabled = draft.isNotBlank(),
                onClick = {
                    onChange(items.add(draft, System.currentTimeMillis()))
                    draft = ""
                    undo = null
                },
            ) { Text(stringResource(R.string.add)) }
        }
        undo?.let { before ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.deleted), Modifier.weight(1f))
                TextButton(onClick = {
                    onChange(before)
                    undo = null
                }) { Text(stringResource(R.string.undo)) }
            }
        }
        if (items.all.isEmpty()) Text(stringResource(R.string.empty), Modifier.padding(top = 24.dp))
        LazyColumn {
            items(items.all, key = Item::id) { item ->
                ListItem(
                    headlineContent = { Text(item.text) },
                    trailingContent = {
                        TextButton(onClick = {
                            undo = items
                            onChange(items.remove(item.id))
                        }) { Text(stringResource(R.string.delete)) }
                    },
                )
            }
        }
    }
}
