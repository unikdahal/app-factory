import com.inkfernstudio.streettospace.art.*
import java.awt.*; import java.awt.geom.*; import java.awt.image.BufferedImage; import java.io.File; import javax.imageio.ImageIO
class Desk(val g: Graphics2D) : Pen {
    init { g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE) }
    private fun col(c: Int) { g.paint = Color(c, true) }
    override fun poly(color: Int, vararg xy: Float) { col(color); val p = Path2D.Float(); for (i in xy.indices step 2) if (i == 0) p.moveTo(xy[0], xy[1]) else p.lineTo(xy[i], xy[i + 1]); p.closePath(); g.fill(p) }
    override fun oval(color: Int, cx: Float, cy: Float, rx: Float, ry: Float) { col(color); g.fill(Ellipse2D.Float(cx - rx, cy - ry, rx * 2, ry * 2)) }
    override fun line(color: Int, width: Float, vararg xy: Float) { col(color); g.stroke = BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); val p = Path2D.Float(); for (i in xy.indices step 2) if (i == 0) p.moveTo(xy[0], xy[1]) else p.lineTo(xy[i], xy[i + 1]); g.draw(p) }
    override fun blob(color: Int, vararg xy: Float) { col(color); val n = xy.size / 2; val p = Path2D.Float(); 
        fun x(i: Int): Float { return xy[Math.floorMod(i, n) * 2] }
        fun y(i: Int): Float { return xy[Math.floorMod(i, n) * 2 + 1] }
        p.moveTo(x(0), y(0)); for (i in 0 until n) p.curveTo(x(i) + (x(i + 1) - x(i - 1)) / 6, y(i) + (y(i + 1) - y(i - 1)) / 6, x(i + 1) - (x(i + 2) - x(i)) / 6, y(i + 1) - (y(i + 2) - y(i)) / 6, x(i + 1), y(i + 1)); p.closePath(); g.fill(p) }
    override fun fade(top: Int, bottom: Int, l: Float, t: Float, r: Float, b: Float) { g.paint = GradientPaint(0f, t, Color(top, true), 0f, b, Color(bottom, true)); g.fill(Rectangle2D.Float(l, t, r - l, b - t)) }
    override fun glow(color: Int, cx: Float, cy: Float, r: Float) { g.paint = RadialGradientPaint(cx, cy, r, floatArrayOf(0f, 1f), arrayOf(Color(color, true), Color(color and 0xFFFFFF, true))); g.fill(Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2)) }
    override fun round(color: Int, l: Float, t: Float, r: Float, b: Float, corner: Float) { col(color); g.fill(RoundRectangle2D.Float(l, t, r - l, b - t, corner * 2, corner * 2)) }
}
fun image(w: Int, h: Int, name: String, draw: (Desk) -> Unit) { val im = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); val g = im.createGraphics(); draw(Desk(g)); File("/tmp/pic").mkdirs(); ImageIO.write(im, "png", File("/tmp/pic/$name.png")) }
