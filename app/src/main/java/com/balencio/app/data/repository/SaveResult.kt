package com.balencio.app.data.repository

sealed class SaveResult {
    data class Saved(val id: Long) : SaveResult()
    /** Nothing was saved, because [existingId] already uses this tracking number or name. */
    data class Duplicate(val existingId: Long) : SaveResult()
}
