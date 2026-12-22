package com.inkfernstudio.babyphoneanimals.logic

import com.inkfernstudio.babyphoneanimals.logic.clay.Affine
import com.inkfernstudio.babyphoneanimals.logic.clay.Dent
import com.inkfernstudio.babyphoneanimals.logic.clay.Kiln
import com.inkfernstudio.babyphoneanimals.logic.clay.Mood
import com.inkfernstudio.babyphoneanimals.logic.clay.Motion
import com.inkfernstudio.babyphoneanimals.logic.clay.Part
import com.inkfernstudio.babyphoneanimals.logic.clay.Piece
import com.inkfernstudio.babyphoneanimals.logic.clay.Sprite
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.Zoo
import com.inkfernstudio.babyphoneanimals.logic.clay.ball
import com.inkfernstudio.babyphoneanimals.logic.clay.both
import com.inkfernstudio.babyphoneanimals.logic.clay.crescent
import com.inkfernstudio.babyphoneanimals.logic.clay.cushion
import com.inkfernstudio.babyphoneanimals.logic.clay.cut
import com.inkfernstudio.babyphoneanimals.logic.clay.ell
import com.inkfernstudio.babyphoneanimals.logic.clay.join
import com.inkfernstudio.babyphoneanimals.logic.clay.mirror
import com.inkfernstudio.babyphoneanimals.logic.clay.poly
import com.inkfernstudio.babyphoneanimals.logic.clay.roll
import com.inkfernstudio.babyphoneanimals.logic.clay.slab
import com.inkfernstudio.babyphoneanimals.logic.clay.snake
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ClayTest {
    private fun alpha(s: Sprite, ux: Float, uy: Float): Int {
        val x = ((ux - s.left) * s.scale).toInt()
        val y = ((uy - s.top) * s.scale).toInt()
        return s.pixels[y * s.width + x] ushr 24
    }

    @Test fun `distances are negative inside, zero on the edge and right outside`() {
        assertEquals(-10f, ball(0f, 0f, 10f).at(0f, 0f), 0.01f)
        assertEquals(0f, ball(0f, 0f, 10f).at(10f, 0f), 0.01f)
        assertEquals(5f, ball(0f, 0f, 10f).at(0f, 15f), 0.01f)
        assertEquals(5f, roll(0f, 0f, 100f, 0f, 10f).at(50f, 15f), 0.01f)
        assertEquals(10f, slab(0f, 0f, 40f, 40f, 5f).at(30f, 0f), 0.01f)
        assertEquals(10f, slab(0f, 0f, 40f, 80f, 5f, 90f).at(0f, 30f), 0.01f)
        val square = poly(0f, 0f, 0f, 10f, 0f, 10f, 10f, 0f, 10f)
        assertTrue(square.at(5f, 5f) < 0)
        assertEquals(5f, square.at(15f, 5f), 0.01f)
        assertTrue(snake(5f, 5f, 0f, 0f, 50f, 50f, 100f, 0f).at(50f, 50f) < 0)
    }

    @Test fun `shapes can be joined, cut, crossed and mirrored`() {
        val a = ball(-10f, 0f, 12f)
        val b = ball(10f, 0f, 12f)
        assertTrue(join(0f, a, b).at(0f, 0f) < 0)
        assertTrue("squeezed clay fills the seam", join(10f, a, b).at(0f, 8f) < join(0f, a, b).at(0f, 8f))
        assertTrue(cut(a, b).at(0f, 0f) > 0)
        assertTrue(both(a, b).at(-15f, 0f) > 0)
        assertEquals(a.at(-3f, 4f), mirror(a).at(3f, 4f), 0f)
    }

    @Test fun `a cushion has an even edge and one smooth top`() {
        val c = cushion(0f, 0f, 120f, 60f, 3.4f)
        assertEquals(0f, c.at(60f, 0f), 0.05f)
        assertEquals(0f, c.at(0f, 30f), 0.05f)
        assertEquals(5f, c.at(65f, 0f), 0.4f)
        assertEquals(5f, c.at(0f, 35f), 0.4f)
        assertEquals(-30f, c.at(0f, 0f), 0.01f)
        for (x in 1 until 60) assertTrue("it only falls towards the edge", c.at(x.toFloat(), 0f) < c.at(x + 1f, 0f))
    }

    @Test fun `a moon is fat in the middle, thin at the tips and open on one side`() {
        val moon = crescent(0f, 0f, 70f, 30f, 180f)
        assertEquals(-30f, moon.at(-70f, 0f), 0.01f)
        assertTrue(moon.at(0f, 0f) > 0)
        assertTrue(moon.at(70f, 0f) > 0)
        assertEquals("both halves are the same", moon.at(-20f, 60f), moon.at(-20f, -60f), 0.01f)
    }

    @Test fun `too few points are refused`() {
        assertThrows(IllegalArgumentException::class.java) { snake(3f, 3f, 1f, 1f) }
        assertThrows(IllegalArgumentException::class.java) { poly(3f, 1f, 1f, 2f, 2f) }
        assertThrows(IllegalArgumentException::class.java) { Kiln.bake(1f, emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { Kiln.bake(0f, listOf(Piece(ball(0f, 0f, 9f), 0))) }
    }

    @Test fun `a baked ball is solid, soft at the rim and lit from the upper left`() {
        val s = Kiln.bake(0.5f, listOf(Piece(ball(0f, 0f, 100f), 0xFF808080.toInt(), 100f)))
        assertEquals(255, alpha(s, 0f, 0f))
        assertEquals(0, alpha(s, -140f, -140f))
        assertTrue("it throws a shadow down and right", alpha(s, 20f, 108f) in 1..200)
        fun light(x: Float, y: Float) = s.pixels[((y - s.top) * s.scale).toInt() * s.width + ((x - s.left) * s.scale).toInt()] and 255
        assertTrue(light(-40f, -50f) > light(50f, 60f) + 40)
    }

    @Test fun `the same clay bakes to the same picture, also when it is tiny`() {
        val pieces = listOf(Piece(ell(3f, 4f, 50f, 30f, 20f), 0xFFE9816A.toInt()))
        assertArrayEquals(Kiln.bake(0.7f, pieces).pixels, Kiln.bake(0.7f, pieces).pixels)
        assertTrue(Kiln.bake(0.001f, pieces).pixels.isNotEmpty())
    }

    @Test fun `every animal has a face that can talk, blink and sleep`() {
        Animal.entries.forEach { animal ->
            val puppet = Zoo.puppet(animal)
            val parts = puppet.limbs.map { it.part }.toSet()
            listOf(Part.BODY, Part.HEAD, Part.EYES, Part.LIDS, Part.MOUTH, Part.SMILE, Part.ARM_LEFT, Part.ARM_RIGHT, Part.FOOT_LEFT, Part.FOOT_RIGHT)
                .forEach { assertTrue("$animal needs $it", it in parts) }
            val box = puppet.limbs.flatMap { it.pieces }.map { it.shape }
            assertTrue("$animal fits its stage", box.all { it.left > -560 && it.right < 560 && it.top > -20 && it.bottom < 1040 })
        }
    }

    @Test fun `every food and every dot pattern is drawn`() {
        Food.entries.forEach { food -> assertTrue(Toys.food(food).all { it.shape.left > -125 && it.shape.right < 125 }) }
        (0..9).forEach { assertEquals(it, Toys.pips(it).size) }
        assertEquals(9, Toys.pips(9).toSet().size)
        (0..9).forEach { assertTrue(Toys.numeral(it).left > -70) }
    }

    @Test fun `stitches follow the edge all the way round`() {
        val seams = Kiln.stitches(ball(0f, 0f, 100f), 20f, 15f, 10f, 2f)
        assertTrue(seams.size in 15..25)
        assertTrue(seams.any { it.left > 40 } && seams.any { it.right < -40 })
        assertEquals("too small to sew", 0, Kiln.stitches(ball(0f, 0f, 10f), 20f).size)
    }

    @Test fun `closed eyes and open eyes are never both there`() {
        val puppet = Zoo.puppet(Animal.CAT)
        val eyes = puppet.limbs.first { it.part == Part.EYES }
        val lids = puppet.limbs.first { it.part == Part.LIDS }
        for (i in 0..400) for (sleep in listOf(0f, 0.5f, 1f)) {
            val mood = Mood(time = i * 0.02f, sleep = sleep)
            assertEquals(1f, Motion.place(Animal.CAT, eyes, mood).alpha + Motion.place(Animal.CAT, lids, mood).alpha, 0f)
        }
        assertEquals(0f, Motion.place(Animal.CAT, eyes, Mood(sleep = 1f)).alpha, 0f)
    }

    @Test fun `with movement off nothing moves with time`() {
        Zoo.puppet(Animal.ELEPHANT).limbs.forEach { limb ->
            val a = Motion.place(Animal.ELEPHANT, limb, Mood(time = 1f, alive = 0f))
            val b = Motion.place(Animal.ELEPHANT, limb, Mood(time = 47.3f, alive = 0f))
            assertEquals(a.matrix.x(30f, 70f), b.matrix.x(30f, 70f), 0.001f)
            assertEquals(a.matrix.y(30f, 70f), b.matrix.y(30f, 70f), 0.001f)
        }
    }

    @Test fun `matrices turn around their point and follow each other`() {
        val quarter = Affine.around(10f, 10f, 90f)
        assertEquals(10f, quarter.x(10f, 10f), 0.001f)
        assertEquals(10f, quarter.x(20f, 10f), 0.001f)
        assertEquals(20f, quarter.y(20f, 10f), 0.001f)
        val twice = quarter.then(quarter)
        assertEquals(0f, twice.x(20f, 10f), 0.001f)
    }

    @Test fun `a finger pulls near clay in and leaves far clay alone`() {
        val points = floatArrayOf(0f, 0f, 20f, 0f, 200f, 0f)
        Dent.press(points, 0f, 0f, 100f, 1f)
        assertEquals(0f, points[0], 0f)
        assertTrue(points[2] < 20f && points[2] > 8f)
        assertEquals(200f, points[4], 0f)
        val same = floatArrayOf(5f, 5f)
        Dent.press(same, 0f, 0f, 0f, 1f)
        assertEquals(5f, same[0], 0f)
    }
}
