import com.inkfernstudio.streettospace.art.*
import com.inkfernstudio.streettospace.logic.*
fun look(p: Int, s: Int): Look = Look(p, listOf(s, s, (s-1), s, -1).map { minOf(4, maxOf(-1, it)) }, listOf(true, true, true, true, true), s > 3, if (p > 0) listOf(look(p - 1, 4)) else emptyList())
fun whole(d: Desk, x: Float, y: Float, w: Float, h: Float, p: Int, s: Int, night: Float, t: Float) {
    val g = d.g.transform; d.g.translate(x.toDouble(), y.toDouble()); d.g.clip = java.awt.geom.Rectangle2D.Float(0f, 0f, w, h)
    World.sky(d, w, h, p, night, t); val k = w / 66f; val i = Iso(d, w / 2, h * .30f, k, if (p < 5) night else 0f); World.land(i, p)
    val l = look(p, s); val m = World.movers(p, t, s).sortedBy { it.depth }; var n = 0
    for (c in World.order) { while (n < m.size && m[n].depth < World.depth(c)) m[n++].draw(i); val (a, b) = World.corner(c); val q = i.at(a, b); World.cell(q, l, c); for (z in 0 until 5) if (World.slot(z) == c && l.plots[z] >= 0) Models.live(q, p * 5 + z, l.plots[z], t) }
    while (n < m.size) m[n++].draw(i)
    d.g.transform = g; d.g.clip = null
}
fun main() {
    image(1620, 1720, "places") { d -> for (p in 0..5) whole(d, (p % 3) * 540f, (p / 3) * 570f, 536f, 566f, p, p % 3 + 1, 0f, 7f); whole(d, 0f, 1140f, 536f, 566f, 6, 4, 0f, 7f); whole(d, 540f, 1140f, 536f, 566f, 2, 4, 1f, 7f); whole(d, 1080f, 1140f, 536f, 566f, 0, 0, 0f, 3f) }
    image(1600, 760, "faces") { d -> d.fade(rgb(0xF4F1FF), rgb(0xF4F1FF), 0f, 0f, 1600f, 760f); for (n in 0..15) Faces.draw(d, Faces.cast[n], 100f + n % 8 * 200f, 100f + n / 8 * 195f, 88f, listOf(.5f, 1f, -.6f, .8f)[n % 4]); for (n in 0..15) Faces.draw(d, Faces.anyone(n), 100f + n % 8 * 200f, 480f + n / 8 * 190f, 85f, .5f) }
    image(1840, 1700, "homes") { d -> d.fade(rgb(0x7CC8F2), rgb(0xE3F7D4), 0f, 0f, 1840f, 1700f); for (h in 0..7) { val i = Iso(d, 230f + h % 4 * 460f, 260f + h / 4 * 480f, 11.5f); Homes.ground(i, h); Homes.house(i, h); for (t in (0 until 14).sortedBy { Homes.spots[it].let { q -> q.first + q.second } }) if (h >= 4 || t < h * 2) { val (x, y) = Homes.spots[t]; Homes.treasure(i, t, x, y) } }
        for (t in 0..13) { val i = Iso(d, 130f + t % 7 * 262f, 1230f + t / 7 * 240f, 46f); Homes.treasure(i, t, 0f, 0f) } }
}
