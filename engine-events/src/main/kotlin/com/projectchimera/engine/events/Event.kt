package com.projectchimera.engine.events

data class EventMetadata(
    val id: String,
    val sequence: Long,
    val source: String? = null,
    val target: String? = null
) {
    companion object {
        fun pending(): EventMetadata = EventMetadata(id = "pending", sequence = 0)
    }
}

interface Event {
    val metadata: EventMetadata
}
