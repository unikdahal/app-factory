package com.inkfernstudio.streettospace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.inkfernstudio.streettospace.art.World
import com.inkfernstudio.streettospace.logic.*
import dev.factory.core.AudienceProfile
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.AppStage
import java.io.File
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var vault: Vault
    private var game: Game? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Ads.start(this, AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, BuildConfig.INTERSTITIAL_UNIT, AudienceProfile.GENERAL))
        vault = Vault(File(filesDir, "empire.json"))
        val made = Game(vault, Feel(window.decorView))
        game = made
        setContent { Whole(made) }
    }

    override fun onStart() {
        super.onStart()
        game?.back()
    }

    override fun onStop() {
        super.onStop()
        game?.leave()
    }

    override fun onDestroy() {
        game?.feel?.close()
        vault.close()
        super.onDestroy()
    }
}

@Composable
private fun Whole(game: Game) {
    val dark = isSystemInDarkTheme()
    val look = remember(dark) { Skin(dark) }
    val view = LocalView.current
    val activity = LocalActivity.current
    val ready by Ads.ready.collectAsState()
    LaunchedEffect(ready) { if (ready && activity != null) Rewards.load(activity) }
    LaunchedEffect(game) { while (true) { game.tick(); delay(100) } }
    val lightSky = game.page != Page.IDEAS && !(dark && game.page != Page.EMPIRE) && (game.page != Page.EMPIRE || game.view < 5 && game.night < .4f)
    SideEffect { activity?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = lightSky } }
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = look.gold, surface = look.card, background = look.panel) else lightColorScheme(primary = look.violet, surface = look.card, background = look.panel)) {
        CompositionLocalProvider(LocalSkin provides look, LocalFeel provides game.feel) {
            Box(Modifier.fillMaxSize().background(look.panel)) {
                // A banner only on the two calm pages, below the tabs, never next to the game itself.
                AppStage(bannerUnit = if (game.page == Page.HOME || game.page == Page.FAMILY) BuildConfig.BANNER_UNIT else "") { Pages(game) }
                Notices(game)
                Sheets(game)
            }
        }
    }
}

@Composable
private fun Pages(game: Game) {
    BackHandler(game.page != Page.EMPIRE && game.sheet == null) { game.go(Page.EMPIRE) }
    BoxWithConstraints {
        val wide = maxWidth > maxHeight
        if (wide) Row(Modifier.fillMaxSize()) {
            Tabs(game, true)
            Content(game, true, Modifier.weight(1f))
        } else Column(Modifier.fillMaxSize()) {
            Content(game, false, Modifier.weight(1f))
            Tabs(game, false)
        }
    }
}

@Composable
private fun Content(game: Game, wide: Boolean, modifier: Modifier) {
    AnimatedContent(
        game.page, modifier,
        transitionSpec = {
            val way = if (game.forward) 1 else -1
            (slideInHorizontally(tween(260)) { way * it / 5 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(260)) { -way * it / 7 } + fadeOut(tween(140)))
        },
        label = "page",
    ) { page ->
        when (page) {
            Page.EMPIRE -> EmpirePage(game, wide)
            Page.IDEAS -> IdeasPage(game)
            Page.SHARES -> SharesPage(game)
            Page.HOME -> HomePage(game, wide)
            Page.FAMILY -> FamilyPage(game)
        }
    }
}

/** What waits behind each tab, as a dot. */
@Composable
private fun waiting(game: Game, page: Page): Boolean {
    val e = game.e
    val flag by remember(e) {
        derivedStateOf {
            when (page) {
                Page.IDEAS -> Ideas.all.any { Rules.ideaOpen(e, it) && Rules.ideaCost(e, it) <= game.cash }
                Page.HOME -> game.open(page) && e.home + 1 < Catalog.homes.size && Catalog.homeCost(e.home + 1) <= game.cash
                Page.FAMILY -> Perk.entries.any { e.perk(it) < it.max && it.cost(e.perk(it)) <= e.stars - e.spent }
                else -> false
            }
        }
    }
    return flag
}

@Composable
private fun Tabs(game: Game, upright: Boolean) = Dense(1.15f) {
    val marks = listOf(Mark.SHOP, Mark.BULB, Mark.CHART, Mark.HOUSE, Mark.PEOPLE)
    @Composable fun tab(p: Page, modifier: Modifier) {
        val on = game.page == p
        val open = game.open(p)
        Box(modifier, Alignment.Center) {
            Column(
                Modifier.clip(RoundedCornerShape(18.dp)).selectable(on, role = Role.Tab) {
                    if (open) { game.feel.page(); game.go(p) } else { game.feel.no(); game.word = "${p.title} opens when Corner Street is yours" }
                }.padding(horizontal = 6.dp, vertical = 6.dp).widthIn(min = 54.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(50.dp, 30.dp).background(if (on) skin.violet else Color.Transparent, CircleShape), Alignment.Center) {
                    Sign(if (open) marks[p.ordinal] else Mark.LOCK, 22.dp, if (on) Color.White else if (open) skin.soft else skin.off)
                    if (open && !on && waiting(game, p)) Box(Modifier.align(Alignment.TopEnd).padding(end = 7.dp).size(11.dp).background(skin.coral, CircleShape))
                }
                Bold(p.title, size = 12.sp, color = if (on) skin.ink else skin.soft, lines = 1)
            }
        }
    }
    if (upright) Column(Modifier.fillMaxHeight().background(skin.panel).statusBarsPadding().navigationBarsPadding().padding(start = WindowInsets.displayCutout.asPaddingValues().calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)).width(76.dp), Arrangement.SpaceEvenly) { Page.entries.forEach { tab(it, Modifier.fillMaxWidth()) } }
    else Row(Modifier.fillMaxWidth().background(skin.panel).navigationBarsPadding().padding(horizontal = 4.dp, vertical = 3.dp)) { Page.entries.forEach { tab(it, Modifier.weight(1f)) } }
}

/** Awards and short words, one after another, at the top where no thumb is. */
@Composable
private fun BoxScope.Notices(game: Game) {
    val medal = game.medals.firstOrNull()
    val word = game.word
    LaunchedEffect(medal) { if (medal != null) { delay(2600); game.medals.remove(medal) } }
    LaunchedEffect(word) { if (word != null) { delay(3200); if (game.word == word) game.word = null } }
    AnimatedVisibility(medal != null || word != null, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 92.dp, start = 16.dp, end = 16.dp), enter = slideInVertically { -it } + fadeIn(), exit = fadeOut()) {
        var text by remember { mutableStateOf("") }
        var gold by remember { mutableStateOf(false) }
        if (word != null) { text = word; gold = false } else if (medal != null) { text = "Award: ${medal.name}. Earnings +2%"; gold = true }
        Row(
            Modifier.widthIn(max = 460.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF2A2350)).clickable { game.word = null; game.medals.clear() }.padding(horizontal = 16.dp, vertical = 11.dp).semantics { liveRegion = LiveRegionMode.Polite },
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) {
            Sign(if (gold) Mark.MEDAL else Mark.BOLT, 22.dp, skin.gold)
            Bold(text, Modifier.weight(1f, false), 15.sp, Color.White)
        }
    }
}
