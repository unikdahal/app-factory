import com.inkfernstudio.streettospace.art.*
import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import javax.imageio.ImageIO
fun art(d: Desk, cx: Float, cy: Float, k: Float) { val i = Iso(d, cx, cy, k)
    i.box(rgb(0x7CC46A), -.6f, -.6f, -2.1f, 11.2f, 11.2f, 2.1f, rgb(0xA8DA7C)); World.rocks(i, rgb(0x9C6B43), -.6f, 10.6f, 5f)
    val c = i.at(-3.4f, -4.2f).sized(1.62f); Models.business(c, 0, 0)
    }
fun back(d: Desk, w: Float, h: Float) { d.fade(rgb(0x2A1A6E), rgb(0xC94F8E), 0f, 0f, w, h); d.glow(rgb(0xFFB02E).alpha(.95f), w * .5f, h * .40f, w * .62f); d.oval(rgb(0xFFC233), w * .5f, h * .40f, w * .30f, w * .30f); d.oval(rgb(0xFFE07A), w * .5f, h * .40f, w * .25f, w * .25f)
    for ((x, y, r) in listOf(Triple(.14f, .16f, .03f), Triple(.86f, .2f, .04f), Triple(.1f, .5f, .02f), Triple(.9f, .52f, .024f), Triple(.24f, .07f, .016f))) World.star(d, rgb(0xFFF3C9), w * x, h * y, w * r) }
fun main(a: Array<String>) {
    val out = a[0]
    image(512, 512, "icon") { d -> back(d, 512f, 512f); art(d, 256f, 250f, 19.5f) }
    val im = BufferedImage(432, 432, BufferedImage.TYPE_INT_ARGB); art(Desk(im.createGraphics()), 216f, 212f, 11.4f); ImageIO.write(im, "png", File("$out/fore.png"))
    val bg = BufferedImage(432, 432, BufferedImage.TYPE_INT_RGB); back(Desk(bg.createGraphics()), 432f, 432f); ImageIO.write(bg, "png", File("$out/back.png"))
    image(1024, 500, "feature") { d -> d.fade(rgb(0x1A0E3C), rgb(0xD0588A), 0f, 0f, 1024f, 500f); d.glow(rgb(0xFFB02E).alpha(.9f), 905f, 90f, 330f)
        fun lk(p: Int): Look = Look(p, listOf(3, 3, 3, 3, 2), List(5) { true }, true, if (p > 0) listOf(lk(p - 1)) else emptyList())
        fun isl(p: Int, x: Float, y: Float, k: Float) { val i = Iso(d, x, y, k); World.land(i, p); for (c in World.order) { val (q, r) = World.corner(c); World.cell(i.at(q, r), lk(p), c) } }
        for (n in 0 until 70) d.oval(rgb(0xFFFFFF).alpha(.6f), (n * 197 % 1024).toFloat(), (n * 83 % 300).toFloat(), 1f + n % 3 * .6f, 1f + n % 3 * .6f)
        isl(5, 905f, 62f, 3.1f); isl(2, 690f, 150f, 5.6f); isl(0, 330f, 232f, 7.4f)
        d.g.font = Font.createFont(Font.TRUETYPE_FONT, File("$out/rubik_900.ttf")).deriveFont(68f); d.g.paint = Color(0x24, 0x14, 0x58); d.g.drawString("Street to Space", 44, 96); d.g.paint = Color.WHITE; d.g.drawString("Street to Space", 44, 90)
        d.g.font = d.g.font.deriveFont(27f); d.g.paint = Color(0xFF, 0xE2, 0x7A); d.g.drawString("From one fruit cart to the Sun", 48, 134) }
}
