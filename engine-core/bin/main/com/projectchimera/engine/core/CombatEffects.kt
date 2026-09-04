package com.projectchimera.engine.core

import com.projectchimera.engine.content.LifecycleContext
import com.projectchimera.engine.content.StatusLifecycleEngine
import com.projectchimera.engine.effects.Effect
import com.projectchimera.engine.effects.EffectContext
import com.projectchimera.engine.effects.EffectPriority
import com.projectchimera.engine.effects.EffectResult
import com.projectchimera.engine.events.*

class SetPhaseEffect(
    private val phase: TurnPhase,
    override val priority: EffectPriority = EffectPriority.CLEANUP
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> = EffectResult(state.copy(phase = phase))
}

class ResolveStartTurnStatusAndPassiveEffect(
    override val priority: EffectPriority = EffectPriority.RESOURCE_VALIDATION
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        if (state.player.appliedStatuses.isEmpty() || state.statusDefinitionsById.isEmpty()) {
            return EffectResult(state = state)
        }

        val lifecycle = StatusLifecycleEngine(state.statusDefinitionsById)
        val tick = lifecycle.tick(
            statuses = state.player.appliedStatuses,
            context = LifecycleContext(
                eventName = triggeringEvent::class.simpleName.orEmpty(),
                ownerId = state.player.id,
                ownerKeywords = state.player.keywords
            )
        )

        val emittedEvents = tick.emittedEffects.mapNotNull { descriptor ->
            val parts = descriptor.split(":")
            if (parts.size < 2) return@mapNotNull null
            val effectType = parts[0]
            val amount = parts[1].toIntOrNull() ?: 0
            when (effectType) {
                "damage" -> DamageApplied(
                    targetId = state.player.id,
                    amount = amount,
                    metadata = context.nextMetadata(source = "status", target = state.player.id)
                )

                "passive" -> PassiveTriggered(
                    actorId = state.player.id,
                    passiveId = parts.getOrNull(2)?.substringAfter("status=") ?: "status-passive",
                    metadata = context.nextMetadata(source = "status", target = state.player.id)
                )

                else -> null
            }
        }

        val nextPlayer = state.player.copy(
            appliedStatuses = tick.nextStatuses,
            statuses = tick.nextStatuses.map { it.statusId }
        )

        return EffectResult(
            state = state.copy(player = nextPlayer),
            emittedEvents = emittedEvents
        )
    }
}

class RestoreEnergyEffect(
    override val priority: EffectPriority = EffectPriority.HEALTH_MODIFICATION
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val restored = state.maxEnergy - state.energy
        if (restored <= 0) return EffectResult(state)
        return EffectResult(
            state = state.copy(energy = state.maxEnergy),
            emittedEvents = listOf(
                EnergyRestored(
                    amount = restored,
                    metadata = context.nextMetadata(source = "engine", target = state.player.id)
                ),
                EnergyChanged(
                    actorId = state.player.id,
                    amount = restored,
                    metadata = context.nextMetadata(source = "engine", target = state.player.id)
                )
            )
        )
    }
}

class ReduceCooldownsEffect(
    override val priority: EffectPriority = EffectPriority.RESOURCE_VALIDATION
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        if (state.cooldowns.isEmpty()) return EffectResult(state)

        val reduced = state.cooldowns.mapValues { (_, value) -> (value - 1).coerceAtLeast(0) }
        val reducedIds = reduced.filterValues { it == 0 }.keys.toList()
        val nextState = state.copy(cooldowns = reduced)

        return EffectResult(
            state = nextState,
            emittedEvents = listOf(
                CooldownsReduced(
                    actorId = state.player.id,
                    reducedAbilityIds = reducedIds,
                    metadata = context.nextMetadata(source = "engine", target = state.player.id)
                )
            )
        )
    }
}

class ValidateResourceEffect(
    override val priority: EffectPriority = EffectPriority.RESOURCE_VALIDATION
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val action = triggeringEvent as? ActionStarted ?: return EffectResult(state)
        if (action.actorId != state.player.id) return EffectResult(state)

        val actionDefinition = state.playerActionDefinitions[action.actionId] ?: return EffectResult(state)

        if (actionDefinition.actionType == ActionType.FREE) {
            if (state.freeActionsUsed >= state.maxFreeActionsPerTurn) return EffectResult(state)
            return EffectResult(state.copy(freeActionsUsed = state.freeActionsUsed + 1))
        }

        if (state.primaryActionsUsed >= state.maxPrimaryActionsPerTurn) return EffectResult(state)
        if (state.energy < actionDefinition.energyCost) return EffectResult(state)

        val nextState = state.copy(
            energy = state.energy - actionDefinition.energyCost,
            primaryActionsUsed = state.primaryActionsUsed + 1
        )

        return EffectResult(
            state = nextState,
            emittedEvents = listOf(
                EnergyChanged(
                    actorId = state.player.id,
                    amount = -actionDefinition.energyCost,
                    metadata = context.nextMetadata(source = state.player.id, target = state.player.id)
                )
            )
        )
    }
}

class EmitPlayerActionWindowEffect(
    override val priority: EffectPriority = EffectPriority.PASSIVE_TRIGGERS
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        if (!state.player.isAlive) return EffectResult(state)
        if (state.enemies.none { it.isAlive }) return EffectResult(state)

        val events = state.plannedPlayerActions.map { actionId ->
            ActionStarted(
                actorId = state.player.id,
                actionId = actionId,
                metadata = context.nextMetadata(source = state.player.id, target = state.player.id)
            )
        }
        return EffectResult(state = state, emittedEvents = events)
    }
}

class EmitPlayerAttackIfAllowedEffect(
    override val priority: EffectPriority = EffectPriority.DAMAGE_CALCULATION
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val action = triggeringEvent as? ActionStarted ?: return EffectResult(state)
        if (action.actorId != state.player.id) return EffectResult(state)
        if (state.enemies.none { it.isAlive }) return EffectResult(state)

        val actionDefinition = state.playerActionDefinitions[action.actionId] ?: return EffectResult(state)

        val isAttackAction = actionDefinition.baseDamage > 0
        if (!isAttackAction) {
            return EffectResult(
                state = state,
                emittedEvents = listOf(
                    AbilityActivated(
                        actorId = state.player.id,
                        abilityId = action.actionId,
                        metadata = context.nextMetadata(source = state.player.id, target = state.player.id)
                    ),
                    AbilityResolved(
                        actorId = state.player.id,
                        abilityId = action.actionId,
                        metadata = context.nextMetadata(source = state.player.id, target = state.player.id)
                    ),
                    ActionCompleted(
                        actorId = state.player.id,
                        actionId = action.actionId,
                        metadata = context.nextMetadata(source = state.player.id, target = state.player.id)
                    )
                )
            )
        }

        val target = state.plannedTargetsByActionId[action.actionId]
            ?.let { plannedId -> state.enemies.firstOrNull { it.id == plannedId && it.isAlive } }
            ?: state.enemies.first { it.isAlive }

        val actionAllowed = state.primaryActionsUsed > 0
        if (!actionAllowed) return EffectResult(state)

        return EffectResult(
            state = state,
            emittedEvents = listOf(
                AbilityActivated(
                    actorId = state.player.id,
                    abilityId = action.actionId,
                    metadata = context.nextMetadata(source = state.player.id, target = target.id)
                ),
                AttackDeclared(
                    sourceId = state.player.id,
                    targetId = target.id,
                    baseDamage = actionDefinition.baseDamage,
                    metadata = context.nextMetadata(source = state.player.id, target = target.id)
                ),
                AbilityResolved(
                    actorId = state.player.id,
                    abilityId = action.actionId,
                    metadata = context.nextMetadata(source = state.player.id, target = target.id)
                ),
                ActionCompleted(
                    actorId = state.player.id,
                    actionId = action.actionId,
                    metadata = context.nextMetadata(source = state.player.id, target = state.player.id)
                )
            )
        )
    }
}

class EmitEnemyAttackEffect(
    override val priority: EffectPriority = EffectPriority.PASSIVE_TRIGGERS
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val completed = triggeringEvent as? ActionCompleted ?: return EffectResult(state)
        if (completed.actorId != state.player.id) return EffectResult(state)
        if (!state.player.isAlive) return EffectResult(state)

        val attacker = state.enemies.firstOrNull { it.isAlive } ?: return EffectResult(state)
        val actions = state.enemyActionDefinitions.keys.sorted()
        if (actions.isEmpty()) return EffectResult(state)

        val (selectedIndex, nextRng) = state.rng.nextDeterministicInt(actions.size)
        val actionId = actions[selectedIndex]
        val actionDefinition = state.enemyActionDefinitions.getValue(actionId)
        val damage = actionDefinition.baseDamage

        val nextState = state.copy(rng = nextRng)
        return EffectResult(
            state = nextState,
            emittedEvents = listOf(
                ActionStarted(
                    actorId = attacker.id,
                    actionId = actionId,
                    metadata = context.nextMetadata(source = attacker.id, target = state.player.id)
                ),
                AbilityActivated(
                    actorId = attacker.id,
                    abilityId = actionId,
                    metadata = context.nextMetadata(source = attacker.id, target = state.player.id)
                ),
                AttackDeclared(
                    sourceId = attacker.id,
                    targetId = state.player.id,
                    baseDamage = damage,
                    metadata = context.nextMetadata(source = attacker.id, target = state.player.id)
                ),
                AbilityResolved(
                    actorId = attacker.id,
                    abilityId = actionId,
                    metadata = context.nextMetadata(source = attacker.id, target = state.player.id)
                ),
                ActionCompleted(
                    actorId = attacker.id,
                    actionId = actionId,
                    metadata = context.nextMetadata(source = attacker.id, target = state.player.id)
                )
            )
        )
    }
}

class CalculateDamageEffect(
    override val priority: EffectPriority = EffectPriority.DAMAGE_CALCULATION
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val attack = triggeringEvent as? AttackDeclared ?: return EffectResult(state)
        return EffectResult(
            state = state,
            emittedEvents = listOf(
                DamageCalculated(
                    sourceId = attack.sourceId,
                    targetId = attack.targetId,
                    calculatedDamage = attack.baseDamage,
                    metadata = context.nextMetadata(source = attack.sourceId, target = attack.targetId)
                )
            )
        )
    }
}

class ApplyArmorAndShieldEffect(
    override val priority: EffectPriority = EffectPriority.ARMOR_AND_BARRIER
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val damage = triggeringEvent as? DamageCalculated ?: return EffectResult(state)
        val target = findCombatant(state, damage.targetId) ?: return EffectResult(state)

        val absorbedByArmor = minOf(target.armor, damage.calculatedDamage)
        val remainingAfterArmor = damage.calculatedDamage - absorbedByArmor
        val absorbedByShield = minOf(target.shield, remainingAfterArmor)
        val finalDamage = remainingAfterArmor - absorbedByShield

        val updatedTarget = target.copy(
            armor = target.armor - absorbedByArmor,
            shield = target.shield - absorbedByShield
        )
        val nextState = updateCombatant(state, updatedTarget)

        val events = buildList {
            if (absorbedByArmor > 0) {
                add(
                    ArmorChanged(
                        targetId = target.id,
                        amount = -absorbedByArmor,
                        metadata = context.nextMetadata(source = damage.sourceId, target = target.id)
                    )
                )
            }
            add(
                DamageApplied(
                    targetId = target.id,
                    amount = finalDamage,
                    metadata = context.nextMetadata(source = damage.sourceId, target = target.id)
                )
            )
        }

        return EffectResult(nextState, emittedEvents = events)
    }
}

class ApplyHealthChangeEffect(
    override val priority: EffectPriority = EffectPriority.HEALTH_MODIFICATION
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val applied = triggeringEvent as? DamageApplied ?: return EffectResult(state)
        val target = findCombatant(state, applied.targetId) ?: return EffectResult(state)

        val newHealth = (target.health - applied.amount).coerceAtLeast(0)
        val updated = target.copy(health = newHealth, isAlive = newHealth > 0)
        val nextState = updateCombatant(state, updated)
        return EffectResult(
            state = nextState,
            emittedEvents = listOf(
                HealthChanged(
                    actorId = target.id,
                    amount = -applied.amount,
                    metadata = context.nextMetadata(source = "engine", target = target.id)
                )
            )
        )
    }
}

class RunDeathCheckEffect(
    override val priority: EffectPriority = EffectPriority.DEATH_CHECK
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val healthChanged = triggeringEvent as? HealthChanged ?: return EffectResult(state)
        val target = findCombatant(state, healthChanged.actorId) ?: return EffectResult(state)
        if (target.isAlive) return EffectResult(state)

        return EffectResult(
            state = state,
            emittedEvents = listOf(
                CharacterDied(
                    characterId = target.id,
                    metadata = context.nextMetadata(source = "engine", target = target.id)
                )
            )
        )
    }
}

class ApplyStatusEffect(
    override val priority: EffectPriority = EffectPriority.STATUS_APPLICATION
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val statusApplied = triggeringEvent as? StatusApplied ?: return EffectResult(state)
        val target = findCombatant(state, statusApplied.targetId) ?: return EffectResult(state)
        if (statusApplied.statusId in target.statuses) return EffectResult(state)
        val updated = target.copy(statuses = target.statuses + statusApplied.statusId)
        return EffectResult(updateCombatant(state, updated))
    }
}

class ResolveBattleOutcomeEffect(
    override val priority: EffectPriority = EffectPriority.CLEANUP
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val death = triggeringEvent as? CharacterDied ?: return EffectResult(state)
        return when {
            death.characterId == state.player.id -> {
                EffectResult(
                    state = state.copy(phase = TurnPhase.BATTLE_END),
                    emittedEvents = listOf(
                        Defeat(state.battleId, metadata = context.nextMetadata(source = "engine", target = state.player.id)),
                        BattleEnded(state.battleId, metadata = context.nextMetadata(source = "engine", target = state.player.id))
                    )
                )
            }

            state.enemies.none { it.isAlive } -> {
                EffectResult(
                    state = state.copy(phase = TurnPhase.BATTLE_END),
                    emittedEvents = listOf(
                        Victory(state.battleId, metadata = context.nextMetadata(source = "engine", target = state.player.id)),
                        BattleEnded(state.battleId, metadata = context.nextMetadata(source = "engine", target = state.player.id))
                    )
                )
            }

            else -> EffectResult(state)
        }
    }
}

class EndTurnEffect(
    override val priority: EffectPriority = EffectPriority.CLEANUP
) : Effect<GameState> {
    override fun apply(
        state: GameState,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<GameState> {
        val completed = triggeringEvent as? ActionCompleted ?: return EffectResult(state)
        if (completed.actorId == state.player.id) return EffectResult(state)

        val nextState = state.copy(
            phase = TurnPhase.TURN_END,
            turnNumber = state.turnNumber + 1,
            primaryActionsUsed = 0,
            freeActionsUsed = 0
        )
        return EffectResult(
            state = nextState,
            emittedEvents = listOf(
                TurnEnded(
                    turnNumber = state.turnNumber,
                    metadata = context.nextMetadata(source = "engine", target = state.player.id)
                )
            )
        )
    }
}

private fun findCombatant(state: GameState, id: String): CombatantState? {
    return if (state.player.id == id) state.player else state.enemies.firstOrNull { it.id == id }
}

private fun updateCombatant(state: GameState, updated: CombatantState): GameState {
    return if (state.player.id == updated.id) {
        state.copy(player = updated)
    } else {
        state.copy(enemies = state.enemies.map { enemy -> if (enemy.id == updated.id) updated else enemy })
    }
}
