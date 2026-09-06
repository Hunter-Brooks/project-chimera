package com.projectchimera.game.core

import com.projectchimera.engine.core.ActionRuntimeDefinition
import com.projectchimera.engine.core.ActionType
import com.projectchimera.engine.core.CombatTurnRunner
import com.projectchimera.engine.core.CombatantState
import com.projectchimera.engine.core.DeterministicRng
import com.projectchimera.engine.core.EventPipeline
import com.projectchimera.engine.core.GameState
import com.projectchimera.engine.core.PlayerActionCommand
import com.projectchimera.engine.core.PlayerTurnDecision
import com.projectchimera.engine.core.TurnPhase
import java.util.UUID

class RunController(
    private val combatRunner: CombatTurnRunner = CombatTurnRunner(EventPipeline(com.projectchimera.engine.core.CombatRulebook.defaultRules())),
    private val draftService: DraftService = DraftService(MvpRunDefaults.draftPool),
    private val maxTurnsPerEncounter: Int = 80
) {
    fun startRun(seed: Long): RunSession {
        return RunSession(
            runId = "run-${UUID.randomUUID()}",
            map = MvpRunDefaults.linearMap,
            currentNodeIndex = 0,
            status = RunStatus.IN_PROGRESS,
            playerHealth = 40,
            playerMaxHealth = 40,
            gold = 0,
            deck = MvpRunDefaults.starterDeck,
            relics = emptySet(),
            rng = DeterministicRng(seed = seed)
        )
    }

    fun playCurrentEncounter(session: RunSession): EncounterResolution {
        require(session.status == RunStatus.IN_PROGRESS) { "Run is already complete" }
        require(session.pendingReward == null) { "Claim reward before starting the next encounter" }

        val encounter = requireNotNull(session.currentEncounter) { "No encounter remaining" }
        val initialState = createEncounterState(session, encounter)
        val afterStart = combatRunner.runBattleStart(initialState).finalState

        var state = afterStart
        var turns = 0

        while (state.phase != TurnPhase.BATTLE_END && turns < maxTurnsPerEncounter) {
            val decision = defaultDecisionFor(state)
            val turnResult = combatRunner.runSingleTurn(state, decision)
            state = turnResult.finalState
            turns += 1
        }

        if (state.phase != TurnPhase.BATTLE_END) {
            val failed = session.copy(status = RunStatus.DEFEAT)
            return EncounterResolution(session = failed, wonEncounter = false, turnsExecuted = turns)
        }

        val playerWon = state.enemies.none { enemy -> enemy.isAlive }
        if (!playerWon) {
            // Debug: report end-state for failed encounter
            try {
                val enemiesStr = state.enemies.map { e -> "${e.id}:${e.health}" }.joinToString(",")
                println("[DEBUG] playCurrentEncounter defeat: playerHealth=${state.player.health}, enemies=$enemiesStr")
            } catch (ex: Exception) {
            }
            val failed = session.copy(
                status = RunStatus.DEFEAT,
                playerHealth = state.player.health.coerceAtLeast(0),
                rng = state.rng,
                lastEncounter = encounter
            )
            return EncounterResolution(session = failed, wonEncounter = false, turnsExecuted = turns)
        }

        val nextNodeIndex = session.currentNodeIndex + 1
        val baseSession = session.copy(
            currentNodeIndex = nextNodeIndex,
            playerHealth = state.player.health.coerceAtLeast(0),
            rng = state.rng,
            lastEncounter = encounter
        )

        if (encounter == EncounterType.BOSS) {
            return EncounterResolution(
                session = baseSession.copy(status = RunStatus.VICTORY),
                wonEncounter = true,
                turnsExecuted = turns
            )
        }

        val rewardResult = createReward(baseSession, encounter)
        return EncounterResolution(
            session = rewardResult,
            wonEncounter = true,
            turnsExecuted = turns
        )
    }

    fun chooseDraftCard(session: RunSession, cardId: String): RunSession {
        val reward = requireNotNull(session.pendingReward) { "No pending reward to choose from" }
        val selected = reward.draftOptions.firstOrNull { option -> option.id == cardId }
            ?: throw IllegalArgumentException("Unknown draft card '$cardId'")

        val nextRelics = if (reward.relicId == null) session.relics else session.relics + reward.relicId

        return session.copy(
            deck = session.deck + selected,
            gold = session.gold + reward.gold,
            relics = nextRelics,
            pendingReward = null
        )
    }

    private fun createEncounterState(
        session: RunSession,
        encounter: EncounterType
    ): GameState {
        val enemyTemplate = enemyTemplateFor(encounter)

        return GameState(
            battleId = "${session.runId}-node-${session.currentNodeIndex}",
            player = CombatantState(
                id = "player",
                health = session.playerHealth,
                maxHealth = session.playerMaxHealth
            ),
            enemies = listOf(
                CombatantState(
                    id = enemyTemplate.id,
                    health = enemyTemplate.health,
                    maxHealth = enemyTemplate.health
                )
            ),
            phase = TurnPhase.TURN_START,
            energy = 0,
            maxEnergy = 3,
            plannedPlayerActions = emptyList(), // Interactive mode - no pre-planned actions
            playerActionDefinitions = mapOf(
                "action-free-1" to ActionRuntimeDefinition(
                    actionId = "action-free-1",
                    actionType = ActionType.FREE,
                    energyCost = 0,
                    baseDamage = 2
                ),
                "action-primary-1" to MvpRunDefaults.playerActionDefinition(session.deck),
                "action-heavy-1" to ActionRuntimeDefinition(
                    actionId = "action-heavy-1",
                    actionType = ActionType.PRIMARY,
                    energyCost = 3,
                    baseDamage = 10
                )
            ),
            enemyActionDefinitions = mapOf(
                enemyTemplate.actionId to ActionRuntimeDefinition(
                    actionId = enemyTemplate.actionId,
                    actionType = ActionType.PRIMARY,
                    energyCost = 0,
                    baseDamage = enemyTemplate.damage
                )
            ),
            rng = session.rng
        )
    }

    private fun defaultDecisionFor(state: GameState): PlayerTurnDecision {
        val target = state.enemies.firstOrNull { enemy -> enemy.isAlive }?.id

        val commands = state.playerActionDefinitions.values
            .sortedWith(compareBy<ActionRuntimeDefinition>({ definition -> definition.actionType.ordinal }, { definition -> definition.actionId }))
            .map { definition ->
                PlayerActionCommand(actionId = definition.actionId, targetId = target)
            }

        return PlayerTurnDecision(plannedActions = commands)
    }

    private fun createReward(session: RunSession, encounter: EncounterType): RunSession {
        val (options, nextRng) = draftService.generateOptions(session.rng, optionCount = 3)
        val recoveredHealth = (session.playerHealth + 5).coerceAtMost(session.playerMaxHealth)
        val gold = when (encounter) {
            EncounterType.COMBAT -> 12
            EncounterType.ELITE -> 20
            EncounterType.BOSS -> 0
        }

        val (relicId, finalRng) = if (encounter == EncounterType.ELITE) {
            val (roll, rolledRng) = nextRng.nextDeterministicInt(MvpRunDefaults.eliteRelics.size)
            MvpRunDefaults.eliteRelics[roll] to rolledRng
        } else {
            null to nextRng
        }

        return session.copy(
            playerHealth = recoveredHealth,
            pendingReward = RunReward(
                gold = gold,
                draftOptions = options,
                relicId = relicId
            ),
            rng = finalRng
        )
    }

    private fun enemyTemplateFor(encounter: EncounterType): EnemyTemplate {
        return when (encounter) {
            EncounterType.COMBAT -> EnemyTemplate(id = "enemy-grunt", health = 14, damage = 2, actionId = "action-enemy-grunt")
            EncounterType.ELITE -> EnemyTemplate(id = "enemy-elite", health = 24, damage = 3, actionId = "action-enemy-elite")
            EncounterType.BOSS -> EnemyTemplate(id = "enemy-boss", health = 32, damage = 4, actionId = "action-enemy-boss")
        }
    }

    // ========== Interactive Combat API ==========

    /**
     * Start an interactive combat session for the current encounter.
     * Returns a CombatSession that can be advanced turn-by-turn.
     */
    fun startInteractiveCombat(session: RunSession): CombatSession {
        require(session.status == RunStatus.IN_PROGRESS) { "Run is already complete" }
        require(session.pendingReward == null) { "Claim reward before starting the next encounter" }

        val encounter = requireNotNull(session.currentEncounter) { "No encounter remaining" }
        val initialState = createEncounterState(session, encounter)
        val afterStart = combatRunner.runBattleStart(initialState).finalState

        val combat = CombatSession(
            runSession = session,
            battleState = afterStart,
            turnCount = 0,
            eventLog = emptyList()
        )

        // Initialize deck and draw 3 cards
        val withDeck = initializeDeck(combat, session.deck)
        val drawn = drawCards(withDeck, 3)

        // Advance to the first player action phase so the player can act immediately.
        return when (val advance = advanceToNextPlayerTurn(drawn)) {
            is CombatStepResult.TurnAdvanced -> advance.session
            is CombatStepResult.ActionExecuted -> advance.session
            is CombatStepResult.BattleComplete -> advance.session
            is CombatStepResult.InvalidAction -> drawn
        }
    }

    /**
     * Instantly complete combat with victory (for testing/auto-resolve).
     */
    fun instantVictory(combat: CombatSession): CombatStepResult.BattleComplete {
        val encounter = combat.runSession.currentEncounter
            ?: throw IllegalStateException("No current encounter")
        
        // Create victory state
        val victoryState = combat.battleState.copy(
            phase = TurnPhase.BATTLE_END,
            enemies = combat.battleState.enemies.map { it.copy(health = 0, isAlive = false) }
        )
        val victoriousCombat = combat.copy(battleState = victoryState)
        
        return finalizeBattleResult(victoriousCombat)
    }

    /**
     * Get all available actions the player can take this turn.
     */
    fun getAvailableActions(combat: CombatSession): List<AvailableAction> {
        if (!combat.isPlayerTurn) return emptyList()

        val state = combat.battleState
        return combat.hand.map { card ->
            AvailableAction(
                actionId = card.id,
                name = card.name,
                actionType = if (card.cardType == CardType.ATTACK) ActionType.PRIMARY else ActionType.FREE,
                energyCost = card.energyCost,
                damage = card.damage,
                isAffordable = state.energy >= card.energyCost,
                requiresTarget = card.damage > 0
            )
        }
    }

    /**
     * Get valid targets for an action.
     */
    fun getValidTargets(combat: CombatSession, actionId: String): List<CombatTarget> {
        val state = combat.battleState
        val definition = state.playerActionDefinitions[actionId]
            ?: return emptyList()

        // Primary actions and damaging actions target enemies
        if (definition.actionType == ActionType.PRIMARY || definition.baseDamage > 0) {
            return state.enemies.filter { it.isAlive }.map { enemy ->
                CombatTarget(
                    id = enemy.id,
                    name = formatEnemyName(enemy.id),
                    health = enemy.health,
                    maxHealth = enemy.maxHealth,
                    isAlive = enemy.isAlive
                )
            }
        }

        return emptyList()
    }

    /**
     * Execute a single player action during the player's turn.
     * Applies immediate effects (energy cost, damage) and accumulates the action.
     * Does NOT trigger enemy response - call endPlayerTurn() for that.
     */
    fun executePlayerAction(combat: CombatSession, command: CombatCommand): CombatStepResult {
        if (!combat.isPlayerTurn) {
            return CombatStepResult.InvalidAction("Not player's turn")
        }

        // Find the card in hand
        val card = combat.hand.firstOrNull { it.id == command.actionId }
            ?: return CombatStepResult.InvalidAction("Card not in hand: ${command.actionId}")

        val state = combat.battleState

        // Check energy cost
        if (state.energy < card.energyCost) {
            return CombatStepResult.InvalidAction("Not enough energy (need ${card.energyCost}, have ${state.energy})")
        }

        // Validate target if card deals damage
        if (card.damage > 0 && command.targetId == null) {
            return CombatStepResult.InvalidAction("Attack card requires a target")
        }

        if (command.targetId != null) {
            val targetExists = state.enemies.any { it.id == command.targetId && it.isAlive }
            if (!targetExists) {
                return CombatStepResult.InvalidAction("Invalid target: ${command.targetId}")
            }
        }

        // Apply immediate effects: spend energy
        var newState = state.copy(energy = state.energy - card.energyCost)
        
        val events = mutableListOf<String>()
        events.add("${card.name} used (cost: ${card.energyCost})")
        
        // Apply damage immediately
        if (card.damage > 0 && command.targetId != null) {
            val updatedEnemies = newState.enemies.map { enemy ->
                if (enemy.id == command.targetId) {
                    val newHealth = (enemy.health - card.damage).coerceAtLeast(0)
                    events.add("${enemy.id} takes ${card.damage} damage (${enemy.health} -> $newHealth)")
                    enemy.copy(health = newHealth, isAlive = newHealth > 0)
                } else {
                    enemy
                }
            }
            newState = newState.copy(enemies = updatedEnemies)
        }

        // Apply block (armor)
        var newArmor = combat.playerArmor
        if (card.block > 0) {
            newArmor += card.block
            events.add("Gained ${card.block} armor (${combat.playerArmor} -> $newArmor)")
        }

        // Remove card from hand and add to discard pile
        val updatedHand = combat.hand.filter { it !== card }
        val updatedDiscard = combat.discardPile + card

        // Track that an action was taken (for turn end validation)
        val actionCommand = PlayerActionCommand(actionId = command.actionId, targetId = command.targetId)
        
        val updatedCombat = combat.copy(
            battleState = newState,
            accumulatedActions = combat.accumulatedActions + actionCommand,
            eventLog = combat.eventLog + events,
            hand = updatedHand,
            discardPile = updatedDiscard,
            playerArmor = newArmor
        )

        // Check if all enemies are dead (battle won)
        if (newState.enemies.all { !it.isAlive }) {
            val finalState = newState.copy(phase = TurnPhase.BATTLE_END)
            val finalCombat = updatedCombat.copy(
                battleState = finalState,
                eventLog = updatedCombat.eventLog + "Victory!"
            )
            return finalizeBattleResult(finalCombat)
        }

        // Auto-end turn if hand is empty
        if (updatedHand.isEmpty()) {
            events.add("Hand empty - ending turn")
            return endPlayerTurn(updatedCombat)
        }

        return CombatStepResult.ActionExecuted(updatedCombat, events)
    }
    
    /**
     * End the player's turn and process enemy response.
     * Player actions already executed - just trigger enemy turn and advance.
     */
    fun endPlayerTurn(combat: CombatSession): CombatStepResult {
        if (!combat.isPlayerTurn) {
            return CombatStepResult.InvalidAction("Not player's turn")
        }

        var state = combat.battleState
        val allEvents = mutableListOf<String>()
        
        // Discard remaining hand cards
        var updatedCombat = discardHand(combat)
        allEvents.add("Discarded ${combat.hand.size} cards")
        
        // Check if all enemies are dead (battle won)
        if (state.enemies.all { !it.isAlive }) {
            val finalState = state.copy(phase = TurnPhase.BATTLE_END)
            val finalCombat = updatedCombat.copy(
                battleState = finalState,
                turnCount = finalState.turnNumber,
                eventLog = updatedCombat.eventLog + allEvents + "Victory!",
                accumulatedActions = emptyList()
            )
            return finalizeBattleResult(finalCombat)
        }
        
        // Enemy turn: each alive enemy attacks (armor blocks damage)
        val aliveEnemies = state.enemies.filter { it.isAlive }
        var updatedPlayer = state.player
        var currentArmor = updatedCombat.playerArmor
        
        aliveEnemies.forEach { enemy ->
            val enemyAction = state.enemyActionDefinitions.values.firstOrNull()
            if (enemyAction != null && updatedPlayer.isAlive) {
                val rawDamage = enemyAction.baseDamage
                val blockedDamage = minOf(rawDamage, currentArmor)
                val actualDamage = rawDamage - blockedDamage
                currentArmor -= blockedDamage
                
                if (blockedDamage > 0) {
                    allEvents.add("${enemy.id} attacks for $rawDamage damage ($blockedDamage blocked by armor)")
                } else {
                    allEvents.add("${enemy.id} attacks for $rawDamage damage")
                }
                
                val newHealth = (updatedPlayer.health - actualDamage).coerceAtLeast(0)
                if (actualDamage > 0) {
                    allEvents.add("Player takes $actualDamage damage (${updatedPlayer.health} -> $newHealth)")
                }
                updatedPlayer = updatedPlayer.copy(health = newHealth, isAlive = newHealth > 0)
            }
        }
        
        state = state.copy(player = updatedPlayer)
        
        // Check if player died (battle lost)
        if (!state.player.isAlive) {
            val finalState = state.copy(phase = TurnPhase.BATTLE_END)
            val finalCombat = updatedCombat.copy(
                battleState = finalState,
                turnCount = finalState.turnNumber,
                eventLog = updatedCombat.eventLog + allEvents + "Defeat!",
                accumulatedActions = emptyList(),
                playerArmor = currentArmor
            )
            return finalizeBattleResult(finalCombat)
        }
        
        // Start next turn: increment turn number, restore energy, move to PLAYER_ACTION
        val nextTurnNumber = state.turnNumber + 1
        val nextState = state.copy(
            turnNumber = nextTurnNumber,
            energy = state.maxEnergy,
            phase = TurnPhase.PLAYER_ACTION
        )
        allEvents.add("Turn $nextTurnNumber started")
        
        // Clear armor at start of player turn
        if (currentArmor > 0) {
            allEvents.add("Armor expired ($currentArmor -> 0)")
        }
        currentArmor = 0
        
        allEvents.add("Energy restored (${nextState.energy}/${nextState.maxEnergy})")

        updatedCombat = updatedCombat.copy(
            battleState = nextState,
            turnCount = nextTurnNumber,
            eventLog = updatedCombat.eventLog + allEvents,
            accumulatedActions = emptyList(),
            playerArmor = currentArmor
        )
        
        // Draw 3 new cards for next turn
        updatedCombat = drawCards(updatedCombat, 3)
        val drawEvents = listOf("Drew ${updatedCombat.hand.size} cards")
        updatedCombat = updatedCombat.copy(
            eventLog = updatedCombat.eventLog + drawEvents
        )

        return CombatStepResult.TurnAdvanced(updatedCombat, allEvents + drawEvents)
    }

    /**
     * Advance combat state to the next player turn (processes enemy turns and turn transitions).
     */
    fun advanceToNextPlayerTurn(combat: CombatSession): CombatStepResult {
        if (combat.isComplete) {
            return finalizeBattleResult(combat)
        }

        // If already player turn, nothing to advance
        if (combat.isPlayerTurn) {
            return CombatStepResult.TurnAdvanced(
                session = combat,
                eventsEmitted = emptyList()
            )
        }

        // Continue processing turns until we reach player action phase or battle ends
        var state = combat.battleState
        var allEvents = mutableListOf<String>()
        var iterations = 0
        val maxIterations = 50

        while (state.phase != TurnPhase.PLAYER_ACTION && state.phase != TurnPhase.BATTLE_END && iterations < maxIterations) {
            // If we're past player action phase, provide default decision to continue
            // Otherwise, just process the turn to get to player action
            val result = if (state.phase == TurnPhase.ENEMY_ACTION || state.phase == TurnPhase.TURN_END) {
                val decision = defaultDecisionFor(state)
                combatRunner.runSingleTurn(state, decision)
            } else {
                // For BATTLE_START or TURN_START, just emit the turn event
                combatRunner.runSingleTurn(state)
            }
            state = result.finalState
            allEvents.addAll(formatEvents(result.processedEvents))
            iterations++
        }

        val updatedCombat = combat.copy(
            battleState = state,
            turnCount = state.turnNumber,
            eventLog = combat.eventLog + allEvents
        )

        if (updatedCombat.isComplete) {
            return finalizeBattleResult(updatedCombat)
        }

        return CombatStepResult.TurnAdvanced(
            session = updatedCombat,
            eventsEmitted = allEvents
        )
    }

    private fun finalizeBattleResult(combat: CombatSession): CombatStepResult.BattleComplete {
        val encounter = combat.runSession.currentEncounter
            ?: throw IllegalStateException("No current encounter")

        val victory = combat.playerWon
        if (!victory) {
            // Debug: print combat end-state to help diagnose unexpected defeats
            try {
                val enemiesStr = combat.battleState.enemies.map { e -> "${e.id}:${e.health}" }.joinToString(",")
                println("[DEBUG] Battle complete: playerHealth=${combat.battleState.player.health}, enemies=$enemiesStr")
            } catch (ex: Exception) {
                // ignore
            }
            val failedSession = combat.runSession.copy(
                status = RunStatus.DEFEAT,
                playerHealth = combat.battleState.player.health.coerceAtLeast(0),
                rng = combat.battleState.rng,
                lastEncounter = encounter
            )
            return CombatStepResult.BattleComplete(combat, false, failedSession)
        }

        // Victory: update session and create reward
        val nextNodeIndex = combat.runSession.currentNodeIndex + 1
        val baseSession = combat.runSession.copy(
            currentNodeIndex = nextNodeIndex,
            playerHealth = combat.battleState.player.health.coerceAtLeast(0),
            rng = combat.battleState.rng,
            lastEncounter = encounter
        )

        if (encounter == EncounterType.BOSS) {
            val victorySession = baseSession.copy(status = RunStatus.VICTORY)
            return CombatStepResult.BattleComplete(combat, true, victorySession)
        }

        val rewardSession = createReward(baseSession, encounter)
        return CombatStepResult.BattleComplete(combat, true, rewardSession)
    }

    private fun formatActionName(actionId: String): String {
        return when {
            actionId.contains("free") -> "Free Action"
            actionId.contains("primary") -> "Primary Attack"
            actionId.contains("heavy") -> "Heavy Strike"
            else -> actionId.replace("-", " ").split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
        }
    }

    private fun formatEnemyName(enemyId: String): String {
        return when {
            enemyId.contains("grunt") -> "Grunt"
            enemyId.contains("elite") -> "Elite"
            enemyId.contains("boss") -> "Boss"
            else -> enemyId.replace("-", " ").split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
        }
    }

    /**
     * Draw cards from the draw pile. If draw pile is empty, shuffle discard pile into draw pile.
     */
    private fun drawCards(combat: CombatSession, count: Int): CombatSession {
        var currentDrawPile = combat.drawPile
        var currentDiscardPile = combat.discardPile
        val currentHand = combat.hand.toMutableList()

        repeat(count) {
            // If draw pile is empty, shuffle discard into draw pile
            if (currentDrawPile.isEmpty() && currentDiscardPile.isNotEmpty()) {
                currentDrawPile = currentDiscardPile.shuffled()
                currentDiscardPile = emptyList()
            }

            // Draw one card
            if (currentDrawPile.isNotEmpty()) {
                currentHand.add(currentDrawPile.first())
                currentDrawPile = currentDrawPile.drop(1)
            }
        }

        return combat.copy(
            drawPile = currentDrawPile,
            hand = currentHand,
            discardPile = currentDiscardPile
        )
    }

    /**
     * Discard all cards from hand.
     */
    private fun discardHand(combat: CombatSession): CombatSession {
        return combat.copy(
            hand = emptyList(),
            discardPile = combat.discardPile + combat.hand
        )
    }

    /**
     * Initialize the deck at the start of combat.
     */
    private fun initializeDeck(combat: CombatSession, deck: List<DraftCard>): CombatSession {
        val shuffledDeck = deck.shuffled()
        return combat.copy(
            drawPile = shuffledDeck,
            hand = emptyList(),
            discardPile = emptyList()
        )
    }

    private fun formatEvents(events: List<com.projectchimera.engine.events.Event>): List<String> {
        return events.map { event ->
            val name = event::class.simpleName ?: "UnknownEvent"
            "$name"
        }
    }
}

private data class EnemyTemplate(
    val id: String,
    val health: Int,
    val damage: Int,
    val actionId: String
)
