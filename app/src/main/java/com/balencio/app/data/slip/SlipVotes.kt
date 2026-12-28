package com.balencio.app.data.slip

import com.balencio.app.data.model.Courier

/**
 * Puts many quick looks at one slip together. A single look can be blurred, so a value counts once
 * [needed] looks agree on it. Moving on to another slip starts again from nothing.
 */
class SlipVotes(private val needed: Int = 2) {
    private val tracking = HashMap<String, Int>()
    private val price = HashMap<Double, Int>()
    private val kg = HashMap<Double, Int>()
    private val courier = HashMap<Courier, Int>()
    private var other = 0

    var settled = SlipDetails()
        private set

    fun add(look: SlipDetails): SlipDetails {
        if (look.several) return settled
        val current = settled.tracking
        if (current != null && look.tracking != null && !isSame(look.tracking, current)) {
            // One odd look is a mistake. Several in a row is a different slip.
            if (++other < needed) return settled
            tracking.clear(); price.clear(); kg.clear(); courier.clear()
            tracking[look.tracking] = needed - 1
            settled = SlipDetails()
        }
        other = 0
        tracking.count(look.tracking); price.count(look.price); kg.count(look.kg); courier.count(look.courier)
        val number = tracking.winner(settled.tracking)
        settled = SlipDetails(
            // The code says "LE123456789" and the print beside it only "123456789". The whole one is kept.
            tracking.keys.filter { number != null && isSame(it, number) && tracking.getValue(it) >= needed }.maxByOrNull { it.length },
            price.winner(settled.price), kg.winner(settled.kg), courier.winner(settled.courier)
        )
        return settled
    }

    private fun isSame(one: String, other: String) = one.endsWith(other) || other.endsWith(one)

    private fun <T : Any> HashMap<T, Int>.count(value: T?) { if (value != null) this[value] = (this[value] ?: 0) + 1 }

    private fun <T : Any> HashMap<T, Int>.winner(now: T?): T? {
        val (value, votes) = maxByOrNull { it.value } ?: return null
        if (votes < needed) return null
        // On a tie the one already showing stays, so the page does not flicker between two.
        return if (now != null && this[now] == votes) now else value
    }
}
