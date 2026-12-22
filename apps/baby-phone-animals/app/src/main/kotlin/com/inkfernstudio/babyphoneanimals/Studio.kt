package com.inkfernstudio.babyphoneanimals

import android.graphics.Bitmap
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.clay.Kiln
import com.inkfernstudio.babyphoneanimals.logic.clay.Limb
import com.inkfernstudio.babyphoneanimals.logic.clay.Motion
import com.inkfernstudio.babyphoneanimals.logic.clay.Piece
import com.inkfernstudio.babyphoneanimals.logic.clay.Puppet
import com.inkfernstudio.babyphoneanimals.logic.clay.Sprite
import com.inkfernstudio.babyphoneanimals.logic.clay.Zoo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A baked picture that knows where it belongs, in design units. */
class ClayImage(val bitmap: Bitmap, val left: Float, val top: Float, val scale: Float) {
    val width get() = bitmap.width / scale
    val height get() = bitmap.height / scale
}

/** A puppet with a picture for each limb, back to front. */
class LivePuppet(val puppet: Puppet, val limbs: List<Pair<Limb, ClayImage>>, val scale: Float)

/**
 * Bakes clay away from the main thread and keeps it while the app runs, also when the phone is turned.
 * Every picture has its own state, so one that is ready redraws only the place that waits for it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
object Studio {
    private val workers = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(2, 6)
    private val bench = Dispatchers.Default.limitedParallelism(workers)
    /** Rough versions have their own way past everything that is still being refined. */
    private val sketch = Dispatchers.IO.limitedParallelism(2)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val shelf = HashMap<String, MutableState<ClayImage?>>()
    private val small = HashMap<Animal, MutableState<LivePuppet?>>()
    private val large = LinkedHashMap<Animal, MutableState<LivePuppet?>>(8, 0.75f, true)
    private const val LARGE_KEPT = 3
    private const val ROUGH = 0.3f

    /** Call on the main thread. The same [name] has to mean the same pieces. */
    fun image(name: String, scale: Float, grain: Float = 1f, pieces: () -> List<Piece>): MutableState<ClayImage?> = shelf.getOrPut("$name@${(scale * 100).toInt()}") {
        mutableStateOf<ClayImage?>(null).also { state ->
            scope.launch {
                val parts = withContext(sketch) { pieces() }
                // First a rough one, there almost at once, then the fine one in the same place. Nobody looks at a gap.
                state.value = withContext(sketch) { develop(Kiln.bake(scale * ROUGH, parts, grain)) }
                state.value = withContext(bench) { develop(Kiln.bake(scale, parts, grain)) }
            }
        }
    }

    fun small(animal: Animal, scale: Float): MutableState<LivePuppet?> = small.getOrPut(animal) { puppet(animal, scale) }

    /** The measures of a puppet that is already made. */
    fun known(animal: Animal): Puppet? = small[animal]?.value?.puppet

    fun large(animal: Animal, scale: Float): MutableState<LivePuppet?> {
        val state = large.getOrPut(animal) { puppet(animal, scale) }
        while (large.size > LARGE_KEPT) large.remove(large.keys.first())
        return state
    }

    private fun puppet(animal: Animal, scale: Float): MutableState<LivePuppet?> = mutableStateOf<LivePuppet?>(null).also { state ->
        scope.launch {
            val puppet = withContext(bench) { Zoo.puppet(animal) }
            val limbs = Motion.order(puppet.limbs).filter { it.pieces.isNotEmpty() }
                .map { limb -> async(bench) { limb to develop(Kiln.bake(scale, limb.pieces), mipmaps = true) } }.awaitAll()
            state.value = LivePuppet(puppet, limbs, scale)
        }
    }

    private fun develop(s: Sprite, mipmaps: Boolean = false): ClayImage {
        val bitmap = Bitmap.createBitmap(s.pixels, s.width, s.height, Bitmap.Config.ARGB_8888)
        if (mipmaps) bitmap.setHasMipMap(true)
        bitmap.prepareToDraw()
        return ClayImage(bitmap, s.left, s.top, s.scale)
    }
}
