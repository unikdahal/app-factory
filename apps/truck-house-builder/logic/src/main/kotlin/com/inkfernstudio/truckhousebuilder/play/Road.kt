package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Out for a drive: a paper landscape, three jobs, puddles, and a cardboard dashboard. */
class DriveScene(d: Director, private val t: Truck) : Scene(d) {
    private var drive = Drive(Trip.of(world.trips, t))
    private val trip = drive.trip
    private val land = land(trip.season)
    private val livery = world.truck(t).livery
    private var go = false
    private var leaving: Int? = null
    private var roll = 0f
    private var work = -1f
    private var worked = false
    private var hop = -1f
    private var wheel = 0f
    private var idle = 0f
    private var honked = -9f
    private var arrived = -1f
    private val shown = FloatArray(Trip.JOBS)
    private val drops = ArrayList<FloatArray>()
    private var towed = 0
    private var s = 0.72f
    private var roadY = 0f
    private var dash = Box(0f, 0f, 1f, 1f)
    private var seen = 0f
    private var foundAt = HashMap<Find, Float>()

    override fun layout() {
        dash = if (wide) Box(0f, h - room.bottom - 112, w, h) else Box(0f, h * 0.665f, w, h)
        s = if (wide) (dash.top - top) / 430f else min(w / 520f, (dash.top - top - 60) / 420f)
        roadY = dash.top - 52 * max(s, 0.66f)
        seen = w / s
    }

    private val hornR get() = if (wide) 45f else min(64f, w * 0.155f)
    private val hornX get() = if (wide) left + 62 else w * 0.21f
    private val midY get() = if (wide) dash.top + 56 else dash.top + 14 + (foot - dash.top) * 0.5f
    private val workR get() = if (wide) 40f else min(47f, w * 0.118f)
    private val workX get() = if (wide) w * 0.5f else w * 0.53f
    private val goR get() = if (wide) 43f else min(56f, w * 0.14f)
    private val goX get() = if (wide) right - 56 else w * 0.82f
    private val truckAt get() = if (wide) w * 0.3f - 100 * s else 26f + when (t) { Truck.TIPPER, Truck.MIXER -> 92f; Truck.TOW -> 96f; Truck.FIRE, Truck.VAN, Truck.CRANE -> -10f; else -> 0f }

    private fun act(): Float = if (work < 0) 0f else sin(min(1f, work / WORK) * PI.toFloat())

    override fun update(dt: Float) {
        idle += dt
        val before = drive
        drive = drive.step(dt, go, leaving)
        val moved = drive.x - before.x
        roll += moved / 32f * 57.3f
        wheel += ((trip.road(drive.x + 260) - trip.road(drive.x)) * 1.6f - wheel) * min(1f, dt * 5)
        if (go && drive.job != null && drive.job != leaving) { go = false; idle = 0f; d.phone.play(Sfx.KNOCK) }
        if (leaving?.let { trip.jobs[it].x < drive.x - 20 } == true) leaving = null
        (drive.splashed - before.splashed).forEach { i ->
            d.phone.play(Sfx.SPLASH); d.phone.buzz(true)
            d.change { it.with(it.truck(t).splash(trip.seed * 10 + i)) }
            repeat(14) { k -> drops.add(floatArrayOf(trip.puddles[i] + k * 4, 0f, (k - 5) * 22f + moved / dt * 0.6f, 160f + (k * 53) % 170, 0f)) }
        }
        drops.forEach { it[0] += it[2] * dt; it[1] += it[3] * dt; it[3] -= 640 * dt }
        drops.removeAll { it[1] < -10 }
        if (work >= 0) {
            work += dt
            if (!worked && work > WORK * 0.5f) { worked = true; finishWork() }
            if (work >= WORK) work = -1f
        }
        for (i in shown.indices) shown[i] += (drive.progress(i) - shown[i]) * min(1f, dt * 5)
        if (hop >= 0) { hop += dt; if (hop > 0.6f) hop = -1f }
        d.phone.motor(if (arrived >= 0) 0f else 0.35f + 0.65f * drive.speed / Drive.TOP_SPEED)
        if (drive.home && arrived < 0) {
            arrived = 0f; go = false
            d.phone.play(Sfx.TADA); d.celebrate(w / 2, roadY - 200)
            d.change { it.copy(trips = it.trips + 1) }
        }
        if (arrived >= 0) { val was = arrived; arrived += dt; if (was < 1.5f && arrived >= 1.5f) d.go { WashScene(d, t, trip.season) } }
    }

    private fun finishWork() {
        val i = drive.job ?: return
        drive = drive.work()
        if (drive.finished(i)) {
            d.phone.play(Sfx.TADA); d.phone.buzz(true)
            d.celebrate(sx(trip.jobs[i].x + spot()), roadY - 90, if (d.calm) 8 else 26)
            if (t == Truck.TOW) towed++
            idle = 0f
        }
    }

    /** Where the working end of the truck touches the ground. */
    private fun spot() = when (t) {
        Truck.DIGGER -> 262f; Truck.TIPPER -> -36f; Truck.MIXER -> -44f; Truck.CRANE -> 358f
        Truck.FIRE -> 460f; Truck.TOW -> -66f; Truck.ROLLER -> 290f; Truck.VAN -> 440f
    }

    private fun sx(x: Float) = (x - drive.x) * s + truckAt
    private fun sy(x: Float) = roadY - trip.road(x) * s

    override fun draw(p: Pen) = with(p) {
        val dusk = d.dusk
        val cam = drive.x * s
        kept {
            clip(card(-1f, -1f, w + 2, dash.top + 26, 0f, 0f))
            sky(land, w, dash.top + 26, dusk, d.time, d.calm)
            clouds(w, top + 96, d.time + drive.x * 0.02f, d.calm, dusk)
            if (!wide) hillRow("peaks", mix(land.far, land.skyLow, 0.5f), cam * 0.08f, w, roadY - 40, 420f, 290f, 9)
            balloons(cam)
            hillRow("dfar", land.far, cam * 0.18f, w, roadY - 20, 340f, 190f * s / 0.72f, 5)
            hillRow("dnear", land.hill, cam * 0.42f, w, roadY + 2, 310f, 104f * s / 0.72f, 6)
            props(front = false)
            ground()
            jobs()
            props(front = true)
            finds()
            finish()
            vehicle()
            for (q in drops) at(sx(q[0]), sy(q[0]) - q[1] * s) { sprite("drop", boxAt(0f, 0f, 20f, 20f)) { paper(disc(0f, 0f, 6f), Tint.soil, 0.5f) } }
            dim(w, dash.top + 26, dusk)
            stars(w, dash.top, dusk, d.time, d.calm)
            sunAndMoon(right - 42, top + 48, 25f, dusk, d.time, d.calm, d.press("sky"))
            if (dusk > 0.02f) night(dusk)
        }
        dashboard()
        route()
        knob("home", left + 30, top + 32, 27f, Tint.cobalt, Icon.HOME)
    }

    private fun Pen.balloons(cam: Float) {
        for (i in 0..1) {
            val span = w + 260
            val x = ((i * 0.55f + 0.62f) * span - cam * (0.10f + 0.03f * i)).mod(span) - 130
            val y = (if (wide) roadY * 0.4f else roadY * 0.46f) + i * 46 + if (d.calm) 0f else sin(d.time * 0.8f + i * 2) * 7
            line(open(x, -10f, x, y - 50), 0x66EFE0C2, 1.4f)
            at(x, y) { camera(if (wide) 0.55f else 0.8f - i * 0.16f); sprite("air$i", boxAt(0f, 10f, 136f, 160f)) { if (i == 0) airship(Tint.tomato, Tint.sun) else airship(Tint.cobalt, Tint.mint) } }
        }
    }

    private fun Pen.ground() {
        val y = Trace()
        val edge = Trace()
        val paint = Trace()
        var x = drive.x - truckAt / s - 60
        val end = x + seen + 140
        y.m(sx(x), dash.top + 60)
        var first = true
        while (x < end) {
            y.l(sx(x), sy(x) - 20 * s)
            if (first) edge.m(sx(x), sy(x)) else edge.l(sx(x), sy(x))
            first = false
            x += 26
        }
        val s1 = y.l(sx(x), dash.top + 60).z().shape()
        at(0f, -3f) { fill(s1, 0x33200A00) }
        at(0f, -1.5f) { fill(s1, 0x33200A00) }
        fill(s1, land.ground)
        // The road is a strip of grey board that follows the hills.
        val mid = edge.shape()
        at(0f, 9 * s) { line(mid, 0x40200A00, 46 * s) }
        at(0f, 5 * s) { line(mid, rgb(0x6E4724), 44 * s) }
        at(0f, 5 * s) { line(mid, rgb(0xC79A64), 44 * s, 1.2f, 4.4f * s + 1.6f) }
        line(mid, rgb(0x8B8178), 41 * s)
        at(0f, -17 * s) { line(mid, 0x40FFF9EC, 2.4f) }
        kept { clip(s1); grain(s1, 0.4f) }
        // White dashes stay where they are on the road.
        var m = kotlin.math.floor((drive.x - truckAt / s) / 90f) * 90
        while (m < end) { paint.m(sx(m), sy(m) + 5 * s).l(sx(m + 40), sy(m + 40) + 5 * s); m += 90 }
        line(paint.shape(), Tint.cream, 4.4f * s)
        for (q in trip.puddles) if (abs(q - drive.x - 200) < seen) at(sx(q), sy(q) + 2 * s) { camera(s); sprite("puddle", boxAt(0f, 0f, 190f, 50f)) { paper(smooth(-80f, 2f, -56f, -13f, 0f, -11f, 60f, -14f, 82f, 1f, 50f, 13f, -44f, 14f), Tint.soil, 0.5f); line(curve(-40f, -3f, -20f, -8f, 4f, -3f), 0x66FFE9C8, 3f) } }
    }

    private fun Pen.props(front: Boolean) {
        for (q in trip.props) {
            val near = q.what == Scenery.CRITTER || q.what == Scenery.PLANT
            if (near != front) continue
            val x = sx(q.x)
            if (x < -150 || x > w + 170) continue
            val y = sy(q.x) - (if (front) 21 else 22) * s
            val v = q.kind
            at(x, y) {
                camera(s)
                when (q.what) {
                    Scenery.TREE -> { val c = land.crowns[v % 3]; val z = 0.95f + 0.45f * q.depth; camera(z); sprite(listOf("tree", c, v % 3, land.snow, z), Box(-60f, -164f, 60f, 14f)) { tree(c, land.snow, v % 3) } }
                    Scenery.HOUSE -> { camera(0.6f); at(-180f, -432f) { houseWhole(House.entries[v % 6], HouseLook(v % 12, v / 7 % 12, v / 3 % 5)) } }
                    Scenery.MILL -> { camera(1.6f); sprite("mill", Box(-44f, -150f, 44f, 10f)) { mill() }; at(0f, -106f, if (d.calm) 12f else d.time * 26) { sprite("sails", boxAt(0f, 0f, 176f, 176f)) { sails() } } }
                    Scenery.CRITTER -> {
                        // Animals jump when they hear the horn.
                        val since = d.time - honked - abs(q.x - drive.x - 200) * 0.0006f
                        val up = if (since in 0f..0.5f) sin(since / 0.5f * PI.toFloat()) * 46 else 0f
                        at(0f, -up) { sprite("critter${v % 4}", Box(-44f, -78f, 62f, 10f)) { critter(v) } }
                    }
                    Scenery.PLANT -> { val kinds = arrayOf(Decor.BUSH, Decor.TULIPS, Decor.SUNFLOWER, Decor.PUMPKIN, Decor.FENCE); val k = if (land.snow) (if (v % 2 == 0) Decor.SNOWMAN else Decor.FENCE) else kinds[v % 5]; sprite(k, decorBox(k)) { decor(k) } }
                }
            }
        }
    }

    private fun Pen.finds() {
        for (f in trip.finds) {
            val at = foundAt[f.find]
            val x = sx(f.x)
            if (at == null && (x < -60 || x > w + 60)) continue
            val y = sy(f.x) - f.y * s
            val k = at?.let { (d.time - it) / 0.8f } ?: 0f
            if (k >= 1) continue
            // A found thing flies up to the string.
            val bob = if (d.calm) 0f else sin(d.time * 2 + f.x) * 6
            if (at == null) line(open(x, -10f, x, y + bob - 20), 0x99EFE0C2.toInt(), 1.6f)
            at(x + (w / 2 - x) * ease(k), (y + bob) + (top + 40 - y) * ease(k), 0f, 1.25f + k * 0.4f) { camera(1f); sprite(f.find, boxAt(0f, 0f, 92f, 92f), min(1f, (1 - k) * 4)) { find(f.find) } }
        }
    }

    private fun Pen.finish() {
        val x = sx(trip.length + 420)
        if (x > w + 260) return
        at(x, roadY - 18 * s) {
            camera(s)
            sprite("washhouse", Box(-170f, -330f, 180f, 20f)) {
                board(card(-140f, -230f, 280f, 230f, 6f), Tint.mint, 5f, 1.6f)
                fill(svg("M-96 0V-120C-96 -200 96 -200 96 -120V0Z"), rgb(0x4B6F70))
                for (i in 0..5) paper(card(-92f + i * 31, -168f, 27f, 128f, 5f), if (i % 2 == 0) Tint.cobalt else Tint.cream, 0.6f)
                paper(card(-156f, -252f, 312f, 30f, 6f), Tint.tomato, 1.2f)
                at(0f, -276f) { badge(Badge.DROP, 34f, Tint.cobalt, 1.4f) }
            }
        }
    }

    private fun Pen.vehicle() {
        val a = act()
        val shuffle = if (t == Truck.ROLLER && work >= 0) sin(work / WORK * PI.toFloat() * 4) * 46 else 0f
        val x0 = drive.x + shuffle
        val h0 = trip.road(x0 + 70)
        val h1 = trip.road(x0 + 265)
        val tilt = -atan2(h1 - h0, 195f) * 57.3f
        val up = if (hop >= 0) sin(hop / 0.6f * PI.toFloat()) * 62 else 0f
        val shake = if (d.calm) 0f else sin(d.time * 34) * (if (drive.speed > 20) 1.5f else 0.7f)
        if (towed > 0) for (i in 0 until towed) car(drive.x - 74f - i * 104f, trip.road(drive.x - 74f - i * 104f), i)
        shadow(sx(x0 + 170), sy(x0 + 170) + 2, (150 - up * 0.7f) * s)
        at(sx(x0 + 168), sy(x0 + 168) - up * s, tilt) {
            camera(s)
            at(-168f, -GROUND) {
                truck(t, livery, roll = roll + shuffle / 32 * 57.3f, act = a, bounce = shake)
                mud(world.truck(t).mud)
            }
        }
        effects(a)
    }

    private fun Pen.car(x: Float, up: Float, i: Int) = at(sx(x), roadY - up * s) {
        camera(s)
        sprite("car$i", Box(-56f, -76f, 58f, 8f)) {
            val c = intArrayOf(Tint.mint, Tint.sun, Tint.berry)[i % 3]
            paper(smooth(-46f, -14f, -48f, -38f, -26f, -42f, -16f, -66f, 14f, -66f, 24f, -42f, 46f, -36f, 46f, -12f, 0f, -8f), c, 1f)
            fill(poly(-14f, -44f, -8f, -58f, 9f, -58f, 15f, -44f, round = 3f), rgb(0xCFE6E4))
            fill(disc(40f, -28f, 4f), rgb(0xFFD873))
            for (q in floatArrayOf(-26f, 26f)) at(q, -13f) { tyre(14f, Livery(i)) }
        }
    }

    private fun Pen.jobs() {
        for (i in trip.jobs.indices) {
            val x = trip.jobs[i].x + spot()
            val at = sx(x)
            if (at < -240 || at > w + 240) continue
            at(at, sy(x)) { camera(s); job(shown[i], drive.finished(i), i) }
        }
    }

    /** The place where something needs doing. [p] goes from 0 to 1. */
    private fun Pen.job(p: Float, done: Boolean, i: Int) {
        when (t) {
            Truck.DIGGER -> {
                at(0f, -8f - 24 * p, -16f, 0.6f + 0.5f * p) { sprite("bone", boxAt(0f, 0f, 130f, 60f)) { paper(card(-34f, -8f, 68f, 16f, 5f), Tint.white, 1f); for (q in listOf(-38f to -9f, -38f to 9f, 38f to -9f, 38f to 9f)) paper(disc(q.first, q.second, 12f), Tint.white, 0.6f); fill(card(-34f, -7f, 68f, 13f, 4f), Tint.white) } }
                if (p < 0.985f) at(0f, 4f, 0f, 1 - 0.3f * p, max(0.05f, 1 - p)) { sprite("heap", Box(-100f, -96f, 100f, 16f)) { paper(smooth(-92f, 6f, -70f, -28f, -34f, -56f, -8f, -84f, 26f, -66f, 62f, -34f, 92f, 6f, 0f, 14f), Tint.soil, 1.2f); for (k in 0..8) paper(disc(-58f + k * 14.5f, -16f - (k * 17) % 34, 5f), if (k % 2 == 0) Tint.kraftDark else Tint.kraft, 0.3f) } }
            }
            Truck.TIPPER -> {
                if (done) for (k in 0..2) at(-46f + k * 46, -30f, 0f, overshoot((p - 0.8f) * 5)) { sprite(if (k == 1) Decor.SUNFLOWER else Decor.TULIPS, decorBox(if (k == 1) Decor.SUNFLOWER else Decor.TULIPS)) { decor(if (k == 1) Decor.SUNFLOWER else Decor.TULIPS) } }
                fill(card(-78f, -34f, 156f, 34f, 2f), rgb(0x5B4030))
                if (p > 0.02f) fill(smooth(-82f, 4f, -78f, -34 * p, -30f, -42 * p, 26f, -40 * p, 78f, -34 * p, 82f, 4f), rgb(0xA9774A))
                sprite("planter", Box(-94f, -20f, 94f, 16f)) { board(card(-84f, -14f, 168f, 18f, 3f), Tint.kraft, 5f, 1f) }
            }
            Truck.MIXER -> {
                fill(card(-66f, -58f, 132f, 58f, 1f), rgb(0x6B4A35))
                if (p > 0.02f) fill(card(-66f, -56 * p, 132f, 58 * p, 1f), rgb(0xC9C2B4))
                sprite("mould", Box(-86f, -80f, 86f, 16f)) { for (q in floatArrayOf(-74f, 62f)) paper(card(q, -70f, 12f, 74f, 2f), Tint.kraft, 1f); paper(card(-78f, -8f, 156f, 12f, 2f), Tint.kraftLight, 1f) }
                if (done) { at(0f, -30f) { sprite("print", boxAt(0f, 0f, 60f, 60f)) { badge(Badge.HEART, 17f, tone(rgb(0xC9C2B4), 0.86f), 0.2f) } }; at(8f, -58f, 0f, 1.2f * overshoot((p - 0.8f) * 5).coerceAtLeast(0f)) { sprite("duck", boxAt(0f, -10f, 80f, 60f)) { duck() } } }
            }
            Truck.CRANE -> {
                val n = (p * 3 + 0.05f).toInt()
                for (k in 0 until 3) at(0f, -38f * k) {
                    if (k < n) sprite("block$k", Box(-54f, -50f, 54f, 12f)) { board(card(-44f, -38f, 88f, 34f, 4f), PARTY[k], 5f, 1f) }
                    else if (k == n) sprite("blockghost", Box(-54f, -50f, 54f, 12f)) { ghost(Tint.white, 0x55FFF8E8) { paper(card(-44f, -38f, 88f, 38f, 4f), Tint.white) } }
                }
                if (done) at(0f, -116f, 0f, overshoot((p - 0.8f) * 5).coerceAtLeast(0f)) { sprite("flag", Box(-8f, -66f, 56f, 6f)) { line(open(0f, 0f, 0f, -58f), Tint.coal, 4f); paper(poly(1f, -58f, 48f, -44f, 1f, -28f, round = 2f), Tint.sun, 0.8f) } }
            }
            Truck.FIRE -> for (k in 0..2) at(-60f + k * 60, -16f, (1 - p) * (44 - k * 14), 0.5f + 0.75f * p) { sprite(Decor.SUNFLOWER, decorBox(Decor.SUNFLOWER)) { decor(Decor.SUNFLOWER) } }
            Truck.TOW -> if (!done) { sprite("mudpool", boxAt(0f, 0f, 170f, 44f)) { paper(disc(0f, 0f, 72f, 14f), Tint.soil, 0.7f) }; at(0f, 0f, -9f) { kept { sprite("carstuck", Box(-56f, -76f, 58f, 8f)) { val c = intArrayOf(Tint.mint, Tint.sun, Tint.berry)[i % 3]; paper(smooth(-46f, -14f, -48f, -38f, -26f, -42f, -16f, -66f, 14f, -66f, 24f, -42f, 46f, -36f, 46f, -12f, 0f, -8f), c, 1f); fill(poly(-14f, -44f, -8f, -58f, 9f, -58f, 15f, -44f, round = 3f), rgb(0xCFE6E4)); for (q in floatArrayOf(-26f, 26f)) at(q, -13f) { tyre(14f, Livery(i)) } } } } }
            Truck.ROLLER -> {
                val flat = 1 - p
                if (flat > 0.03f) at(0f, -12f, 0f, 1f, flat) { sprite("lumps", Box(-150f, -46f, 150f, 14f)) { paper(smooth(-140f, 8f, -118f, -22f, -92f, 0f, -64f, -36f, -34f, -2f, -6f, -30f, 22f, 0f, 52f, -38f, 84f, -2f, 112f, -24f, 140f, 8f), rgb(0x8B8178), 1f) } }
                if (done) for (k in 0..2) at(-70f + k * 70, -2f) { sprite("chalk$k", boxAt(0f, 0f, 60f, 34f)) { zoom(1f, 0.42f); line(star(0f, 0f, 22f), PARTY[k], 5f) } }
            }
            Truck.VAN -> {
                at(40f, -20f) { sprite(Decor.MAILBOX, decorBox(Decor.MAILBOX)) { decor(Decor.MAILBOX) } }
                val who = Driver.entries[(livery.driver.ordinal + 1 + i) % 6]
                val jump = if (done && !d.calm) abs(sin(d.time * 5)) * 14 else 0f
                at(-28f, -18f - jump) { sprite(listOf("wait", who, done), Box(-44f, -136f, 60f, 10f)) { folk(who, sheet(i + 5), wave = true) } }
                if (done) at(-84f, -20f) { sprite("gift", Box(-46f, -56f, 46f, 14f)) { at(0f, -24f) { board(card(-32f, -18f, 64f, 34f, 3f), Tint.kraftLight, 4f, 0.8f); paper(card(-5f, -18f, 10f, 38f, 1f), Tint.tomato, 0.3f); paper(smooth(0f, -18f, -17f, -28f, -15f, -12f), Tint.tomato, 0.4f); paper(smooth(0f, -18f, 17f, -28f, 15f, -12f), Tint.tomato, 0.4f) } } }
            }
        }
    }

    /** Water, gravel and flying parcels while the truck works. */
    private fun Pen.effects(a: Float) {
        if (work < 0) return
        val f = work / WORK
        val x = drive.x
        when (t) {
            Truck.TIPPER -> for (k in 0..9) { val q = (f * 2.4f + k * 0.1f) % 1f; if (a > 0.35f) at(sx(x + 4 - 38 * q - k % 3 * 7), roadY - (118 - 100 * q * q) * s) { sprite("pebble${k % 2}", boxAt(0f, 0f, 20f, 20f)) { paper(disc(0f, 0f, 5.5f), if (k % 2 == 0) Tint.kraftDark else Tint.kraftLight, 0.4f) } } }
            Truck.MIXER -> if (a > 0.3f) line(curve(sx(x - 4), roadY - 68 * s, sx(x - 26), roadY - 60 * s, sx(x - 30), roadY - 22 * s), rgb(0xC9C2B4), 15 * s)
            Truck.FIRE -> if (a > 0.15f) for (k in 0..2) line(curve(sx(x + 228), roadY - (164 + k * 5) * s, sx(x + 350), roadY - (300 + k * 16) * s, sx(x + 420 + k * 44), roadY - 44 * s), if (k == 1) rgb(0xD5EEF0) else rgb(0x77B7C4), 7 * s, 13f, 9f)
            Truck.CRANE -> if (f < 0.5f && drive.job != null) at(sx(x + 284 + 74 * a), roadY - (GROUND - 122 - 80 * a) * s) { camera(s); val k = ((drive.progress(drive.job!!)) * 3 + 0.05f).toInt().coerceIn(0, 2); sprite("load$k", Box(-54f, -14f, 54f, 52f)) { board(card(-44f, 2f, 88f, 34f, 4f), PARTY[k], 5f, 1f) } }
            Truck.VAN -> if (f < 0.55f && drive.job != null) { val q = f / 0.55f; at(sx(x + 100 + 256 * q), roadY - (190 + sin(q * 3.14f) * 90 - 160 * q * q) * s, q * 360) { camera(s); sprite("gift2", boxAt(0f, 0f, 92f, 70f)) { board(card(-32f, -18f, 64f, 34f, 3f), Tint.kraftLight, 4f, 0.8f); paper(card(-5f, -18f, 10f, 38f, 1f), Tint.tomato, 0.3f) } } }
            else -> Unit
        }
    }

    private fun Pen.night(dusk: Float) {
        for (q in trip.props) if (q.what == Scenery.HOUSE) {
            val x = sx(q.x)
            if (x < -150 || x > w + 170) continue
            val house = House.entries[q.kind % 6]
            at(x, sy(q.x) - 22 * s) { camera(s * 0.6f); at(-180f, -432f) { houseLights(house, lights(house).map { it.first }.toSet(), null, dusk) } }
        }
        val h0 = trip.road(drive.x + 70)
        val h1 = trip.road(drive.x + 265)
        at(sx(drive.x + 168), sy(drive.x + 168), -atan2(h1 - h0, 195f) * 57.3f) { camera(s); at(-168f, -GROUND) { beam(t, dusk) } }
    }

    private fun Pen.dashboard() {
        sprite(listOf("dash", w, dash.top), Box(0f, dash.top - 22, w, h)) {
            board(poly(-20f, dash.top + 8, w * 0.3f, dash.top - 4, w * 0.7f, dash.top - 4, w + 20, dash.top + 8, w + 20, h + 30, -20f, h + 30, round = 20f, rough = 0f), Tint.kraft, 8f, 2.4f)
            line(open(-10f, dash.top + 21, w * 0.3f, dash.top + 9, w * 0.7f, dash.top + 9, w + 10, dash.top + 21), tone(Tint.kraft, 0.8f), 2f, 9f, 7f)
            if (!wide) {
                tape(w * 0.34f, dash.top + 6, 46f, 16f, -8f)
            }
        }
        at(hornX, midY, wheel, 1 - 0.05f * d.press("horn")) {
            sprite(listOf("steer", hornR), boxAt(0f, 4f, hornR * 2.5f, hornR * 2.6f)) {
                val r = hornR
                board(disc(0f, 0f, r) + disc(0f, 0f, r * 0.74f), Tint.coal, 5f, 1.4f)
                for (a in floatArrayOf(90f, 210f, 330f)) at(0f, 0f, a) { paper(card(r * 0.2f, -r * 0.12f, r * 0.64f, r * 0.24f, 2f), Tint.coal, 0.7f) }
                board(disc(0f, 0f, r * 0.46f), Tint.sun, 4f, 1f)
                at(0f, 0f, 0f, r / 74f) { icon(Icon.HORN, Tint.coal) }
            }
        }
        val here = drive.job != null && work < 0
        val beat = if (here && !d.calm) 1 + 0.07f * abs(sin(d.time * 4)) else 1f
        at(workX, midY + if (wide) 0f else -8f, 0f, beat) {
            if (here) sprite(listOf("ring", workR), boxAt(0f, 3f, workR * 3f, workR * 3f)) { paper(star(0f, 2f, workR * 1.42f, 14, 0.86f, 4f), Tint.sun, 1f) }
            kept { move(-workX, -(midY + if (wide) 0f else -8f)); knob("work", workX, midY + if (wide) 0f else -8f, workR, Tint.tomato, workIcon(t)) }
        }
        val ready = !go && drive.job == null && arrived < 0
        at(goX, midY, 0f, if (ready && !d.calm) 1 + 0.045f * abs(sin(d.time * 3.4f)) else 1f) { kept { move(-goX, -midY); knob("go", goX, midY, goR, if (go) Tint.orange else Tint.leaf, if (go) Icon.STOP else Icon.GO) } }
        if (idle > 3f && !go && arrived < 0 && work < 0) at((if (here) workX else goX) + 14, midY + 26 + if (d.calm) 0f else sin(d.time * 5) * 7) { sprite("hand", Box(-40f, -52f, 44f, 48f)) { hand() } }
    }

    /** The whole trip on a string: a bead for every job, and the truck on its way. */
    private fun Pen.route() {
        val x0 = left + 78
        val x1 = right - 104
        val y = top + 30
        string(curve(x0, y, (x0 + x1) / 2, y + 12, x1, y), 3f)
        fun spot(q: Float): Pair<Float, Float> = (x0 + (x1 - x0) * q) to (y + 24 * q * (1 - q))
        trip.jobs.forEachIndexed { i, j ->
            val (x, yy) = spot((j.x + 40) / (trip.length + 100))
            val on = drive.finished(i)
            at(x, yy, 0f, if (on) 1.15f else 1f) { sprite("stop$on", boxAt(0f, 0f, 44f, 44f)) { if (on) paper(star(0f, 0f, 15f), Tint.sun, 0.9f) else { paper(disc(0f, 0f, 10f), Tint.cream, 0.8f); fill(disc(0f, 0f, 5f), Tint.tomato) } } }
        }
        at(x1 + 4, y) { sprite("endbead", boxAt(0f, 0f, 44f, 44f)) { paper(disc(0f, 0f, 14f), Tint.white, 0.8f); badge(Badge.DROP, 9f, Tint.cobalt, 0.3f) } }
        val (x, yy) = spot(drive.x / (trip.length + 100))
        at(x - 170 * 0.16f, yy - GROUND * 0.16f + 3) { camera(0.16f); sprite(listOf("mini", t, livery), Box(-10f, -10f, 350f, 222f)) { truck(t, livery) } }
    }

    override fun targets() = buildList {
        if (arrived >= 0) return@buildList
        trip.finds.forEach { f -> val x = sx(f.x); if (f.find !in foundAt && x > 20 && x < w - 20 && drive.speed < 5) add(Target("find${f.find.name}", say(Word.FOUND), boxAt(x, sy(f.x) - f.y * s, 84f, 84f))) }
        add(Target("truck", say(Word.HOP), Box(sx(drive.x + 20), roadY - 200 * s, sx(drive.x + 320), roadY + 8)))
        add(round("home", Word.HOME, left + 30, top + 32, 28f))
        add(Target("sky", say(if (d.night) Word.DAY else Word.NIGHT), boxAt(right - 42, top + 54, 84f, 104f)))
        add(round("horn", Word.HONK, hornX, midY, hornR))
        add(round("work", Word.WORK, workX, midY + if (wide) 0f else -8f, workR))
        add(round("go", if (go) Word.STOP else Word.DRIVE, goX, midY, goR))
    }

    override fun touch(x: Float, y: Float, down: Boolean) {
        if (!down) return
        // While driving the finds move, so they are caught here.
        trip.finds.firstOrNull { it.find !in foundAt && abs(sx(it.x) - x) < 56 && abs(sy(it.x) - it.y * s - y) < 60 }?.let { catch(it.find) }
    }

    private fun catch(f: Find) {
        foundAt[f] = d.time
        d.phone.play(Sfx.FIND); d.phone.buzz(false)
        d.change { it.copy(finds = it.finds + f) }
    }

    override fun tap(id: String) {
        idle = 0f
        when {
            id == "home" -> d.go { TownScene(d) }
            id == "sky" -> d.setNight(!d.night)
            id == "horn" -> { honked = d.time; d.phone.honk(t) }
            id == "truck" -> if (hop < 0) { hop = 0f; d.phone.play(Sfx.HOP) }
            id == "go" -> { if (!go) { leaving = drive.job; if (work >= 0) return }; go = !go; d.phone.play(Sfx.TAP) }
            id == "work" -> if (work < 0) {
                go = false
                work = 0f; worked = false
                d.phone.play(when (t) { Truck.DIGGER -> Sfx.DIG; Truck.TIPPER -> Sfx.GRAVEL; Truck.MIXER -> Sfx.POUR; Truck.CRANE -> Sfx.LIFT; Truck.FIRE -> Sfx.SPRAY; Truck.TOW -> Sfx.HOOK; Truck.ROLLER -> Sfx.ROLL; Truck.VAN -> Sfx.KNOCK })
            }
            id.startsWith("find") -> catch(Find.valueOf(id.removePrefix("find")))
        }
    }

    override fun leave() = d.phone.motor(0f)
    override fun back(): Boolean { d.go { TownScene(d) }; return true }

    private companion object { const val WORK = 1.3f }
}

/** The car wash: rub off the mud with a sponge, then pull the shower. */
class WashScene(d: Director, private val t: Truck, private val season: Season = Season.SUMMER) : Scene(d) {
    private enum class Step { SOAP, RINSE, SHINE }

    private var step = if (world.truck(t).mud.isEmpty()) Step.RINSE else Step.SOAP
    private val began = world.truck(t).mud.isNotEmpty()
    private var k = 1f
    private var ox = 0f
    private var floor = 0f
    private var box = Box(0f, 0f, 1f, 1f)
    private var sponge: Pair<Float, Float>? = null
    private val foam = ArrayList<FloatArray>()
    private var water = -1f
    private var shine = -1f
    private var idle = 0f
    private var squeak = 0f
    override val night get() = false
    private val livery get() = world.truck(t).livery

    override fun layout() {
        k = min((w - room.side * 2 - (if (wide) 210 else 22)) / TRUCK_W, (h - top - (if (wide) 90 else 330)) / 214f)
        ox = (w - (if (wide) 150 else 0)) / 2 - 170 * k
        floor = if (wide) foot - 42 else h * 0.6f
        box = Box(left, floor + 62, right, foot - 6)
    }

    private val homeSponge get() = if (wide) (right - 62) to (foot - 60) else (w * 0.29f) to box.cy
    private val rinseX get() = if (wide) right - 62 else w * 0.73f
    private val rinseY get() = if (wide) top + 70 else box.cy - 3

    override fun update(dt: Float) {
        idle += dt
        squeak -= dt
        foam.forEach { it[3] = min(1f, it[3] + dt * 6) }
        if (water >= 0) {
            water += dt
            foam.forEach { it[1] += dt * 120; it[2] *= 1 - dt * 1.6f }
            foam.removeAll { it[2] < 3 }
            if (water > 1.9f) {
                water = -1f; shine = 0f; step = Step.SHINE; foam.clear()
                d.phone.play(Sfx.TADA); d.phone.play(Sfx.SPARKLE); d.celebrate(w / 2, floor - 120)
                if (began) d.change { it.snap(Photo(0, truck = t, livery = livery, night = d.night, season = season)) }
            }
        }
        if (shine >= 0) shine += dt
    }

    private fun scrub(x: Float, y: Float, strength: Float) {
        sponge = x to y
        idle = 0f
        if (water >= 0 || step == Step.SHINE) return
        val tx = (x - ox) / k
        val ty = GROUND + (y - floor) / k
        if (tx !in -20f..360f || ty !in -10f..230f) return
        if (foam.size < 46 && foam.none { abs(it[0] - x) + abs(it[1] - y) < 13 }) foam.add(floatArrayOf(x + wobble(x, y) * 9, y + wobble(y, x) * 9, 9f + 8 * abs(wobble(x, y, 3)), 0f))
        if (squeak <= 0) { d.phone.play(Sfx.SQUEAK, 0.85f + 0.3f * abs(wobble(x, y, 1))); squeak = 0.2f }
        val now = world.truck(t).scrub(tx, ty, strength = strength)
        if (now.mud != world.truck(t).mud) {
            d.change { it.with(now) }
            if (now.mud.isEmpty()) { step = Step.RINSE; d.phone.play(Sfx.SPARKLE); d.phone.buzz(true) }
        }
    }

    override fun touch(x: Float, y: Float, down: Boolean) { if (down) scrub(x, y, 0.3f) else sponge = null }
    override fun rub(x: Float, y: Float) = scrub(x, y, 0.11f)
    override fun grab(id: String, x: Float, y: Float) { sponge = x to y }
    override fun drag(id: String, x: Float, y: Float) = scrub(x, y, 0.11f)
    override fun drop(id: String, x: Float, y: Float) { sponge = null }

    override fun draw(p: Pen) = with(p) {
        sprite(listOf("washroom", w, h, floor), Box(0f, 0f, w, h)) {
            fill(page(w, h), Tint.mint)
            var y = 0f
            var r = 0
            while (y < floor) { var x = if (r % 2 == 0) 0f else -24f; while (x < w) { paper(card(x + 1.5f, y + 1.5f, 45f, 27f, 3f), if ((r * 7 + (x / 48).toInt() * 3) % 11 == 0) rgb(0x77B7C4) else rgb(0xB5DBCB), 0.35f); x += 48 }; y += 30; r++ }
            board(card(-20f, floor - 22, w + 40, h, 0f), rgb(0xA9B5B0), 0f, 2f)
            for (i in 0..14) line(open(w * i / 14f, floor + 26, w * i / 14f + (i - 7) * 14, h), 0x26203030, 3f)
            if (!wide) board(card(-20f, floor + 40, w + 40, h, 0f), DESK, 0f, 2f)
        }
        if (!wide) tray(box)
        // The shower rail.
        sprite(listOf("rail", w, top), Box(0f, 0f, w, top + 120)) {
            string(open(w * 0.2f, -10f, w * 0.2f, top + 74), 3f); string(open(w * 0.8f, -10f, w * 0.8f, top + 74), 3f)
            board(card(w * 0.1f, top + 70, w * 0.8f, 15f, 6f), Tint.cobalt, 5f, 1.4f)
            for (i in 0..4) paper(poly(w * (0.18f + i * 0.16f) - 8, top + 88, w * (0.18f + i * 0.16f) + 8, top + 88, w * (0.18f + i * 0.16f) + 13, top + 102, w * (0.18f + i * 0.16f) - 13, top + 102, round = 3f), Tint.sun, 0.8f)
        }
        shadow(ox + 170 * k, floor + 2, 158 * k)
        val hop = if (shine in 0f..1f) -abs(sin(shine * 9)) * 18 * (1 - shine) else 0f
        at(ox, floor - GROUND * k + hop) { camera(k); truck(t, livery); mud(world.truck(t).mud) }
        for (f in foam) at(f[0], f[1], 0f, f[2] / 14f * overshoot(f[3])) { sprite("foam", boxAt(0f, 0f, 42f, 42f)) { paper(disc(0f, 0f, 14f), rgb(0xFBFFFE), 0.8f); line(curve(-8f, -3f, -6f, -9f, 0f, -9f), 0xFFBFDDE2.toInt(), 2f) } }
        if (water >= 0) for (i in 0..34) {
            val x = w * (0.14f + 0.72f * ((i * 37) % 35) / 35f)
            val y = top + 104 + ((water * 620 + i * 61) % (floor - top - 100))
            line(open(x, y, x - 3, y + 24), if (i % 3 == 0) rgb(0xE6F6F7) else rgb(0x6FB2C6), 4f)
        }
        if (shine >= 0) for (i in 0..6) {
            val a = sin(shine * 3.2f + i * 1.7f)
            if (a > 0) at(ox + (30 + (i * 97) % 290) * k, floor - (60 + (i * 53) % 130) * k, shine * 40, a) { sprite("spark", boxAt(0f, 0f, 44f, 44f)) { paper(star(0f, 0f, 17f, 4, 0.3f), Tint.white, 0.7f) } }
        }
        val (hx, hy) = homeSponge
        if (step != Step.SHINE) {
            val s = sponge
            at(s?.first ?: hx, (s?.second ?: hy), if (s != null) sin(d.time * 14) * 9 else 0f, 1 + 0.06f * d.press("sponge")) { sprite("sponge", boxAt(0f, 0f, 112f, 96f)) { camera(2f); icon(Icon.SPONGE, lift = 1f) } }
            val ready = step == Step.RINSE && water < 0
            val beat = if (ready && !d.calm) 1 + 0.06f * abs(sin(d.time * 4)) else 1f
            at(rinseX, rinseY, 0f, beat) { kept { move(-rinseX, -rinseY); knob("rinse", rinseX, rinseY, 46f, Tint.cobalt, Icon.DROP) } }
            if (idle > 3f && water < 0) {
                val m = world.truck(t).mud.firstOrNull()
                val wob = if (d.calm) 0f else sin(d.time * 5) * 12
                if (m != null) at(ox + m.x * k + wob, floor - (GROUND - m.y) * k + 24) { sprite("hand", Box(-40f, -52f, 44f, 48f)) { hand() } }
                else at(rinseX + 10, rinseY + 30 + wob * 0.6f) { sprite("hand", Box(-40f, -52f, 44f, 48f)) { hand() } }
            }
        } else {
            knob("town", hx, hy, 40f, Tint.cobalt, Icon.HOME)
            at(rinseX, rinseY, 0f, if (d.calm) 1f else 1 + 0.045f * abs(sin(d.time * 3.4f))) { kept { move(-rinseX, -rinseY); knob("go", rinseX, rinseY, 46f, Tint.leaf, Icon.GO) } }
        }
        if (step != Step.SHINE) knob("home", left + 30, top + 32, 27f, Tint.cobalt, Icon.HOME)
    }

    override fun targets() = buildList {
        val (hx, hy) = homeSponge
        if (step == Step.SHINE) {
            add(round("town", Word.HOME, hx, hy, 40f)); add(round("go", Word.DRIVE, rinseX, rinseY, 46f))
        } else {
            add(Target("sponge", say(Word.SPONGE), boxAt(hx, hy, 96f, 84f), drags = true))
            add(round("rinse", Word.RINSE, rinseX, rinseY, 44f))
            add(round("home", Word.HOME, left + 30, top + 32, 28f))
        }
    }

    override fun tap(id: String) {
        idle = 0f
        when (id) {
            // One tap on the sponge cleans the next splash, for anyone who can't rub.
            "sponge" -> world.truck(t).mud.firstOrNull()?.let { scrub(ox + it.x * k, floor - (GROUND - it.y) * k, 1f); sponge = null }
            "rinse" -> if (water < 0) { water = 0f; d.change { it.with(it.truck(t).copy(mud = emptyList())) }; d.phone.play(Sfx.SHOWER) }
            "home" -> d.go { TownScene(d) }
            "town" -> { d.go { TownScene(d) }; d.phone.finished() }
            "go" -> d.go { DriveScene(d, t) }
        }
    }

    override fun back(): Boolean { d.go { TownScene(d) }; return true }
}
