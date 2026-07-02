package com.projectchimera.engine.core

import com.projectchimera.engine.effects.Effect
import com.projectchimera.engine.events.*
import com.projectchimera.engine.rules.Condition
import com.projectchimera.engine.rules.EffectFactory
import com.projectchimera.engine.rules.Rule

object CombatRulebook {
    fun defaultRules(
        playerBaseDamage: Int = 6,
        enemyBaseDamage: Int = 3,
        playerPrimaryCost: Int = 1
    ): List<Rule<GameState>> {
        // Legacy parameters retained for compatibility with existing call sites/tests.
        // Runtime action data is provided through GameState action definitions.
        @Suppress("UNUSED_VARIABLE")
        val ignored = Triple(playerBaseDamage, enemyBaseDamage, playerPrimaryCost)

        return listOf(
            Rule(
                name = "phase-on-battle-start",
                trigger = BattleStarted::class,
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(SetPhaseEffect(TurnPhase.TURN_START))
                    }
                )
            ),
            Rule(
                name = "start-turn-reset-phase",
                trigger = TurnStarted::class,
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(
                            SetPhaseEffect(TurnPhase.TURN_START),
                            ResolveStartTurnStatusAndPassiveEffect(),
                            ReduceCooldownsEffect(),
                            RestoreEnergyEffect()
                        )
                    }
                )
            ),
            Rule(
                name = "auto-player-primary-action",
                trigger = EnergyRestored::class,
                conditions = listOf(Condition { state: GameState, _ ->
                    state.player.isAlive && state.enemies.any { it.isAlive }
                }),
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(
                            SetPhaseEffect(TurnPhase.PLAYER_ACTION),
                            EmitPlayerActionWindowEffect()
                        )
                    }
                )
            ),
            Rule(
                name = "validate-player-resource-and-attack",
                trigger = ActionStarted::class,
                conditions = listOf(Condition { state: GameState, event ->
                    val action = event as ActionStarted
                    action.actorId == state.player.id && action.actionId in state.playerActionDefinitions
                }),
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf(
                            ValidateResourceEffect(),
                            EmitPlayerAttackIfAllowedEffect()
                        )
                    }
                )
            ),
            Rule(
                name = "enemy-follow-up-action",
                trigger = ActionCompleted::class,
                conditions = listOf(Condition { state: GameState, event ->
                    val completed = event as ActionCompleted
                    completed.actorId == state.player.id && state.enemies.any { it.isAlive } && state.player.isAlive
                }),
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(
                            SetPhaseEffect(TurnPhase.ENEMY_ACTION),
                            EmitEnemyAttackEffect()
                        )
                    }
                )
            ),
            Rule(
                name = "calculate-damage",
                trigger = AttackDeclared::class,
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(CalculateDamageEffect())
                    }
                )
            ),
            Rule(
                name = "apply-armor-shield",
                trigger = DamageCalculated::class,
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(ApplyArmorAndShieldEffect())
                    }
                )
            ),
            Rule(
                name = "apply-health-change",
                trigger = DamageApplied::class,
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(ApplyHealthChangeEffect())
                    }
                )
            ),
            Rule(
                name = "death-check",
                trigger = HealthChanged::class,
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(RunDeathCheckEffect())
                    }
                )
            ),
            Rule(
                name = "status-application",
                trigger = StatusApplied::class,
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(ApplyStatusEffect())
                    }
                )
            ),
            Rule(
                name = "resolve-battle-outcome",
                trigger = CharacterDied::class,
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(ResolveBattleOutcomeEffect())
                    }
                )
            ),
            Rule(
                name = "end-turn-after-enemy-action",
                trigger = ActionCompleted::class,
                conditions = listOf(Condition { state: GameState, event ->
                    val completed = event as ActionCompleted
                    completed.actorId != state.player.id
                }),
                effectFactories = listOf(
                    EffectFactory { _, _ ->
                        listOf<Effect<GameState>>(EndTurnEffect())
                    }
                )
            )
        )
    }
}
