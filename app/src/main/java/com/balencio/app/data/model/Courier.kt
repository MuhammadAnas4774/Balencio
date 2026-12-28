package com.balencio.app.data.model

/** The couriers offered by name. A parcel sent with any other keeps the name that was typed. */
enum class Courier(val label: String) {
    LEOPARDS("Leopards"), TCS("TCS"), MNP("M&P"), POSTEX("PostEx");

    companion object {
        /** What is saved for any other courier whose name was not typed. */
        const val OTHER = "Other"

        fun named(name: String?): Courier? = values().find { it.label.equals(name?.trim(), ignoreCase = true) }
    }
}
