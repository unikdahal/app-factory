package com.inkfernstudio.drawinggrid.logic

import kotlinx.serialization.Serializable

@Serializable data class Item(val id: Long, val text: String, val createdAt: Long)

/** Placeholder logic: an immutable list. Replace it with the rules in SPEC.md. */
@Serializable
data class Items(val all: List<Item> = emptyList()) {
    fun add(text: String, now: Long): Items {
        val clean = text.trim()
        require(clean.isNotEmpty()) { "text is empty" }
        val id = (all.maxOfOrNull { it.id } ?: 0) + 1
        return copy(all = listOf(Item(id, clean, now)) + all)
    }

    fun remove(id: Long): Items = copy(all = all.filterNot { it.id == id })
}
