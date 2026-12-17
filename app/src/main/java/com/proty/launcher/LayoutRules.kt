package com.proty.launcher

object LayoutRules {
    fun columns(widthDp: Int, requested: Int): Int {
        val automatic = when {
            widthDp < 340 -> 3
            widthDp < 600 -> 4
            widthDp < 840 -> 6
            else -> 8
        }
        val max = ((widthDp - 32) / 64).coerceIn(2, 10)
        return (if (requested == 0) automatic else requested).coerceIn(2, max)
    }

    fun reconcile(previous: List<String>, installed: List<String>): List<String> {
        val set = installed.toSet()
        return (previous.filter { it in set } + installed.filter { it !in previous }).distinct()
    }

    fun move(order: List<String>, from: String, to: String): List<String> {
        if (from == to || from !in order || to !in order) return order
        val next = order.toMutableList()
        val destination = next.indexOf(to)
        next.remove(from)
        next.add(destination.coerceAtMost(next.size), from)
        return next
    }

    fun recent(previous: List<String>, key: String): List<String> =
        (listOf(key) + previous.filter { it != key }).take(30)
}
