package com.projectchimera.engine.core

data class RuntimeAction(
    val actionId: String,
    val targetId: String? = null
)

fun interface ActionProvider {
    fun chooseAction(state: GameState): RuntimeAction?
}
