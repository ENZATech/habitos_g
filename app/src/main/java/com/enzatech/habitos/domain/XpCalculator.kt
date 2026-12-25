package com.enzatech.habitos.domain

object XpCalculator {
    const val XP_TASK = 10
    const val XP_BIG3_BONUS = 10
    const val XP_FOCUS = 15
    const val XP_ROUTINE = 25
    const val XP_PER_LEVEL = 200

    fun xpForTask(isBig3: Boolean): Int =
        XP_TASK + if (isBig3) XP_BIG3_BONUS else 0

    fun levelForXp(xp: Int): Int =
        1 + (xp.coerceAtLeast(0) / XP_PER_LEVEL)

    fun xpIntoCurrentLevel(xp: Int): Int =
        xp.coerceAtLeast(0) % XP_PER_LEVEL

    fun levelProgress(xp: Int): Float =
        xpIntoCurrentLevel(xp).toFloat() / XP_PER_LEVEL.toFloat()
}