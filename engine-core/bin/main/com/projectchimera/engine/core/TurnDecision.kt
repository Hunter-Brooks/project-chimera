package com.projectchimera.engine.core

data class PlayerActionCommand(
    val actionId: String,
    val targetId: String? = null
)

data class PlayerTurnDecision(
    val plannedActions: List<PlayerActionCommand>
) {
    init {
        require(plannedActions.isNotEmpty()) { "plannedActions cannot be empty" }
    }

    companion object {
        fun fromActionIds(actionIds: List<String>): PlayerTurnDecision {
            return PlayerTurnDecision(
                plannedActions = actionIds.map { actionId -> PlayerActionCommand(actionId = actionId) }
            )
        }

        fun fromRuntimeDefinitions(actionDefinitions: Collection<ActionRuntimeDefinition>): PlayerTurnDecision {
            val orderedActions = actionDefinitions
                .sortedWith(compareBy<ActionRuntimeDefinition>({ it.actionType.ordinal }, { it.actionId }))
                .map { definition -> PlayerActionCommand(actionId = definition.actionId) }

            return PlayerTurnDecision(plannedActions = orderedActions)
        }
    }
}
