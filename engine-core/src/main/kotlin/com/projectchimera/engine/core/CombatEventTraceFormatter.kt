package com.projectchimera.engine.core

import com.projectchimera.engine.events.*

object CombatEventTraceFormatter {
    fun format(events: List<Event>): List<String> {
        return events.mapIndexed { index, event ->
            val step = (index + 1).toString().padStart(3, '0')
            "$step ${describe(event)}"
        }
    }

    private fun describe(event: Event): String {
        return when (event) {
            is BattleStarted -> "BattleStarted battle=${event.battleId}"
            is BattleEnded -> "BattleEnded battle=${event.battleId}"
            is Victory -> "Victory battle=${event.battleId}"
            is Defeat -> "Defeat battle=${event.battleId}"
            is TurnStarted -> "TurnStarted turn=${event.turnNumber}"
            is TurnEnded -> "TurnEnded turn=${event.turnNumber}"
            is CooldownsReduced -> "CooldownsReduced actor=${event.actorId} reduced=${event.reducedAbilityIds}"
            is PassiveTriggered -> "PassiveTriggered actor=${event.actorId} passive=${event.passiveId}"
            is EnergyRestored -> "EnergyRestored amount=${event.amount}"
            is EnergyChanged -> "EnergyChanged actor=${event.actorId} amount=${event.amount}"
            is ActionStarted -> "ActionStarted actor=${event.actorId} action=${event.actionId}"
            is AbilityActivated -> "AbilityActivated actor=${event.actorId} ability=${event.abilityId}"
            is AttackDeclared -> "AttackDeclared source=${event.sourceId} target=${event.targetId} base=${event.baseDamage}"
            is DamageCalculated -> "DamageCalculated source=${event.sourceId} target=${event.targetId} amount=${event.calculatedDamage}"
            is DamageApplied -> "DamageApplied target=${event.targetId} amount=${event.amount}"
            is HealthChanged -> "HealthChanged actor=${event.actorId} amount=${event.amount}"
            is CharacterDied -> "CharacterDied actor=${event.characterId}"
            is AbilityResolved -> "AbilityResolved actor=${event.actorId} ability=${event.abilityId}"
            is ActionCompleted -> "ActionCompleted actor=${event.actorId} action=${event.actionId}"
            is StatusApplied -> "StatusApplied target=${event.targetId} status=${event.statusId}"
            is StatusRemoved -> "StatusRemoved target=${event.targetId} status=${event.statusId}"
            is CriticalHit -> "CriticalHit source=${event.sourceId} target=${event.targetId}"
            is ArmorChanged -> "ArmorChanged target=${event.targetId} amount=${event.amount}"
            else -> event::class.simpleName.orEmpty()
        }
    }
}
