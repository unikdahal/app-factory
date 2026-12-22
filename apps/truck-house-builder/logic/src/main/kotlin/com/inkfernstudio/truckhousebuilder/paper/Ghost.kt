package com.inkfernstudio.truckhousebuilder.paper

/** Draws only the outline of a piece: first a dashed edge round every sheet, then one flat colour over the middle. */
private class Ghost(val to: Pen, val edge: Int, val body: Int, val edges: Boolean) : Pen() {
    override fun push() = to.save()
    override fun pop() = to.restore()
    override fun move(x: Float, y: Float) = to.move(x, y)
    override fun turn(degrees: Float) = to.turn(degrees)
    override fun zoom(sx: Float, sy: Float) = to.zoom(sx, sy)
    override fun clip(s: Shape) = Unit
    override fun fill(s: Shape, color: Int) = Unit
    override fun wash(s: Shape, top: Int, bottom: Int) = Unit
    override fun line(s: Shape, color: Int, width: Float, dash: Float, gap: Float) = Unit
    override fun grain(s: Shape, strength: Float) = Unit
    override fun glow(x: Float, y: Float, radius: Float, color: Int) = Unit
    override fun film(s: Shape, color: Int) = Unit
    override fun sprite(key: Any, box: Box, alpha: Float, draw: Pen.() -> Unit) = draw()
    override fun blur(s: Shape, color: Int, radius: Float) = if (edges) to.line(s, edge, 5.5f, 8f, 8f) else to.fill(s, body)
}

fun Pen.ghost(edge: Int, body: Int, draw: Pen.() -> Unit) {
    Ghost(this, edge, body, true).draw()
    Ghost(this, edge, body, false).draw()
}
