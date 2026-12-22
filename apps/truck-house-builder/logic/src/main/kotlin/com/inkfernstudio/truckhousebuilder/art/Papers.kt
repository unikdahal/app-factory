package com.inkfernstudio.truckhousebuilder.art

import com.inkfernstudio.truckhousebuilder.paper.*

/** The few strong colours of the app, on a lot of brown cardboard. */
object Tint {
    val kraft = rgb(0xCB9C67)
    val kraftLight = rgb(0xE0BB8A)
    val kraftPale = rgb(0xEDD3AB)
    val kraftDark = rgb(0x9A6B3F)
    val cream = rgb(0xF8EDD6)
    val coal = rgb(0x3B3634)
    val ink = rgb(0x33302F)
    val tomato = rgb(0xDB4631)
    val sun = rgb(0xF3B12E)
    val cobalt = rgb(0x2C6BA4)
    val leaf = rgb(0x5A9150)
    val orange = rgb(0xEB7B2C)
    val berry = rgb(0xC04C74)
    val mint = rgb(0x8CC3AC)
    val sky = rgb(0xB9DCD9)
    val glass = rgb(0xCFE6E4)
    val brass = rgb(0xE4B545)
    val soil = rgb(0x7A4E2D)
    val white = rgb(0xFFFBF2)
}

/** A sheet from the paper drawer: a colour, what is printed on it, and a second colour that goes with it. */
data class Sheet(val color: Int, val print: Print, val ink: Int, val pair: Int)

val SHEETS = listOf(
    Sheet(Tint.tomato, Print.PLAIN, 0, Tint.cream),
    Sheet(Tint.sun, Print.PLAIN, 0, Tint.cobalt),
    Sheet(Tint.cobalt, Print.PLAIN, 0, Tint.sun),
    Sheet(Tint.leaf, Print.PLAIN, 0, Tint.cream),
    Sheet(Tint.orange, Print.PLAIN, 0, Tint.cream),
    Sheet(Tint.berry, Print.DOTS, rgb(0xF6D9DD), Tint.cream),
    Sheet(Tint.mint, Print.ZIGZAG, rgb(0xE9F5EA), Tint.tomato),
    Sheet(Tint.cream, Print.STRIPES, Tint.tomato, Tint.cobalt),
    Sheet(Tint.cobalt, Print.STARS, rgb(0xF9DF8E), Tint.sun),
    Sheet(Tint.cream, Print.NEWS, rgb(0x6B645C), Tint.tomato),
    Sheet(Tint.sun, Print.CHECKS, rgb(0xFBE7B5), Tint.leaf),
    Sheet(Tint.kraftLight, Print.WAVES, Tint.cobalt, Tint.cobalt),
)

fun sheet(i: Int) = SHEETS[((i % SHEETS.size) + SHEETS.size) % SHEETS.size]

fun Pen.paper(s: Shape, sheet: Sheet, lift: Float = 1f, scale: Float = 1f) = paper(s, sheet.color, lift, sheet.print, sheet.ink, scale)
