package com.balencio.app.data.slip

/**
 * Puts many quick looks at one slip together. A single look can be blurred, so a value counts once
 * [needed] looks agree on it. Moving on to another slip starts again from nothing.
 */
class SlipVotes(private val needed: Int = 2) {
    private val tracking = HashMap<String, Int>()
    private val price = HashMap<Double, Int>()
    private val kg = HashMap<Double, Int>()
    private var other = 0

    var settled = SlipDetails()
        private set

    fun add(look: SlipDetails): SlipDetails {
        val current = settled.tracking
        if (current != null && look.tracking != null && look.tracking != current) {
            // One odd look is a mistake. Several in a row is a different slip.
            if (++other < needed) return settled
            tracking.clear(); price.clear(); kg.clear()
            tracking[look.tracking] = needed - 1
            settled = SlipDetails()
        }
        other = 0
        tracking.count(look.tracking); price.count(look.price); kg.count(look.kg)
        settled = SlipDetails(
            tracking.winner(settled.tracking), price.winner(settled.price), kg.winner(settled.kg)
        )
        return settled
    }

    private fun <T : Any> HashMap<T, Int>.count(value: T?) { if (value != null) this[value] = (this[value] ?: 0) + 1 }

    private fun <T : Any> HashMap<T, Int>.winner(now: T?): T? {
        val (value, votes) = maxByOrNull { it.value } ?: return null
        if (votes < needed) return null
        // On a tie the one already showing stays, so the page does not flicker between two.
        return if (now != null && this[now] == votes) now else value
    }
}
