package com.inkfernstudio.truckhousebuilder

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.view.WindowCompat
import com.inkfernstudio.truckhousebuilder.logic.Photo
import com.inkfernstudio.truckhousebuilder.logic.Truck
import com.inkfernstudio.truckhousebuilder.logic.World
import com.inkfernstudio.truckhousebuilder.play.Director
import com.inkfernstudio.truckhousebuilder.play.Phone
import com.inkfernstudio.truckhousebuilder.play.Word
import com.inkfernstudio.truckhousebuilder.play.polaroidPage
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import dev.factory.core.AudienceProfile
import dev.factory.core.JsonStore
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.AppStage
import dev.factory.ui.ParentalGate
import dev.factory.ui.rememberPrivacyLinks
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

class MainActivity : ComponentActivity(), Phone {
    private lateinit var store: JsonStore<World>
    private lateinit var sounds: Sounds
    private val current = mutableStateOf<Director?>(null)
    private var director: Director
        get() = checkNotNull(current.value)
        set(new) { current.value = new }
    private val disk = Executors.newSingleThreadExecutor()
    private val waiting = AtomicReference<World?>(null)
    private var page by mutableStateOf(false)
    private var awake by mutableStateOf(false)
    private var nightfall by mutableStateOf(false)
    private var world by mutableStateOf(World())
    private var cleared by mutableStateOf<World?>(null)

    /** What happens after a grown-up has answered the sum. */
    private var gated by mutableStateOf<(() -> Unit)?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Ads.start(this, AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, BuildConfig.INTERSTITIAL_UNIT, AudienceProfile.CHILD_DIRECTED))
        store = JsonStore(File(filesDir, "world.json"), World.serializer(), World())
        world = store.load()
        sounds = Sounds(this)
        hear(world)
        val still = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        director = Director(world, this, dark, still)
        setContent {
            val dark = isSystemInDarkTheme()
            // White signs in the status bar over a night sky, black ones over a day sky.
            LaunchedEffect(page, nightfall, dark) {
                val light = if (page) !dark else !nightfall
                WindowCompat.getInsetsController(window, window.decorView).run { isAppearanceLightStatusBars = light }
            }
            MaterialTheme(if (dark) Dark else Light, Cut, Bold) {
                // The only banner is on the page for grown-ups, where a child has nothing to tap.
                AppStage(bannerUnit = if (page) BuildConfig.BANNER_UNIT else "") {
                    val links = rememberPrivacyLinks(stringResource(R.string.privacy_url))
                    Box(Modifier.fillMaxSize()) {
                        if (page) GrownUps(
                            world = world,
                            canUndo = cleared != null,
                            adChoices = links.adChoices?.let { open -> { gated = open } },
                            onChange = { edit -> director.change(edit) },
                            onPolicy = { gated = links.policy },
                            onClear = { gated = { cleared = world; restart(World(sound = world.sound, music = world.music, buzz = world.buzz, calm = world.calm)) } },
                            onUndo = { cleared?.let(::restart); cleared = null },
                            onClose = { page = false; cleared = null },
                        ) else {
                            BackHandler { if (!director.back()) moveTaskToBack(true) }
                            Stage(director, playing = awake && gated == null, onNight = { nightfall = it })
                        }
                    }
                    gated?.let { act -> ParentalGate(onPassed = { gated = null; act() }, onDismiss = { gated = null }) }
                }
            }
        }
    }

    private fun restart(new: World) {
        director = Director(new, this, director.night, director.still)
        keep(new)
    }

    override fun onStart() {
        super.onStart()
        awake = true
        sounds.wake()
    }

    override fun onStop() {
        director.cancel()
        director.scene.pause()
        awake = false
        sounds.sleep()
        waiting.getAndSet(null)?.let(::write)
        super.onStop()
    }

    override fun onDestroy() {
        sounds.close()
        disk.shutdown()
        super.onDestroy()
    }

    override fun say(word: Word): String = getString(text(word))
    override fun play(sound: Sfx, pitch: Float, loud: Float) = sounds.play(sound, pitch, loud)
    override fun honk(truck: Truck) = sounds.honk(truck)
    override fun motor(speed: Float) = sounds.motor(speed)

    override fun buzz(strong: Boolean) {
        if (world.buzz) window.decorView.performHapticFeedback(if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /** Only the newest version is written, however fast the changes come. */
    override fun keep(world: World) {
        this.world = world
        hear(world)
        if (waiting.getAndSet(world) == null) disk.execute { waiting.getAndSet(null)?.let(::write) }
    }

    @Synchronized
    private fun write(world: World) {
        try {
            store.save(world)
        } catch (e: IOException) {
            Log.w("World", "Not saved: ${e.message}")
        }
    }

    private fun hear(world: World) {
        if (sounds.sound != world.sound) sounds.sound = world.sound
        if (sounds.music != world.music) sounds.music = world.music
    }

    override fun grownUps() {
        sounds.motor(0f)
        page = true
    }

    override fun finished() = Ads.onTaskFinished(this)

    override fun share(photo: Photo) {
        gated = {
            val picture = createBitmap(1160, 1380)
            val pen = CanvasPen(Drawer(), making = true)
            pen.canvas = Canvas(picture)
            pen.polaroidPage(photo, 1160f, 1380f)
            val file = File(File(cacheDir, "pages").apply { mkdirs() }, "photo.png")
            try {
                file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
                val uri = FileProvider.getUriForFile(this, "$packageName.pages", file)
                val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                send.clipData = ClipData.newRawUri(null, uri)
                startActivity(Intent.createChooser(send, null))
            } catch (e: IOException) {
                Log.w("Share", "No picture: ${e.message}")
            } catch (e: ActivityNotFoundException) {
                Log.w("Share", "Nothing to share with: ${e.message}")
            }
        }
    }

    private companion object {
        val Cut = Shapes(extraLarge = RoundedCornerShape(14.dp), extraSmall = RoundedCornerShape(8.dp))
        val Bold = Typography().run { copy(headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Black), bodyMedium = bodyLarge.copy(fontWeight = FontWeight.Medium), labelLarge = labelLarge.copy(fontWeight = FontWeight.Black, fontSize = bodyLarge.fontSize)) }
        val Light = lightColorScheme(primary = Color(0xFF2C6BA4), surface = Color(0xFFF8EDD6), surfaceContainerHigh = Color(0xFFF8EDD6), onSurface = Color(0xFF33302F), onSurfaceVariant = Color(0xFF5B4637))
        val Dark = darkColorScheme(primary = Color(0xFFF3B12E), surface = Color(0xFF4A3B32), surfaceContainerHigh = Color(0xFF4A3B32), onSurface = Color(0xFFF8EDD6), onSurfaceVariant = Color(0xFFDCC7A8))
    }
}
