package com.projectchimera.game.cli

import com.projectchimera.game.core.*
import java.nio.file.Path

class GameCliEngine(
    private val runController: RunController = RunController(),
    private val persistence: RunSessionPersistence = RunSessionPersistence(),
    private val output: (String) -> Unit
) {
    private val flow = RunFlowFacade(runController = runController, persistence = persistence)
    
    // Track active combat session for interactive mode
    private var activeCombat: CombatSession? = null

    val session: RunSession?
        get() = flow.state().session
    
    val inCombat: Boolean
        get() = activeCombat != null

    fun handle(rawCommand: String): Boolean {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return true

        val (command, tail) = splitHead(trimmed)

        return when (command.lowercase()) {
            "help" -> {
                printHelp()
                true
            }

            "new" -> {
                startRun(tail)
                true
            }

            "status" -> {
                printStatus()
                true
            }

            "play" -> {
                playEncounter()
                true
            }

            "continue" -> {
                playEncounter()
                true
            }
            
            // Interactive combat commands
            "actions" -> {
                showActions()
                true
            }
            
            "targets" -> {
                showTargets(tail)
                true
            }
            
            "use" -> {
                useAction(tail)
                true
            }
            
            "endturn" -> {
                endPlayerTurn()
                true
            }
            
            "advance" -> {
                advanceCombat()
                true
            }
            
            "auto" -> {
                autoResolveCombat()
                true
            }

            "draft" -> {
                chooseDraft(tail)
                true
            }

            "save" -> {
                saveSession(tail)
                true
            }

            "load" -> {
                loadSession(tail)
                true
            }

            "menu" -> {
                returnToMainMenu()
                true
            }

            "exit", "quit" -> {
                output("Exiting Chimera MVP CLI.")
                false
            }

            else -> {
                output("Unknown command '$command'. Type 'help'.")
                true
            }
        }
    }

    fun printWelcome() {
        output("Project Chimera MVP CLI")
        output("Type 'help' for commands.")
        renderScreen()
    }

    private fun printHelp() {
        output("Global commands:")
        output("  new [seed]            Start a new run (default seed=42)")
        output("  status                Show current run status")
        output("  play | continue       Start encounter (enter interactive combat)")
        output("  draft <index|cardId>  Choose reward draft option")
        output("  save <path>           Save current run to JSON")
        output("  load <path>           Load run from JSON")
        output("  menu                  Return to main menu (clears active run)")
        output("  exit                  Quit")
        
        output("\nInteractive Combat commands:")
        output("  actions               List available actions")
        output("  targets <actionId>    Show valid targets for an action")
        output("  use <actionId> [target] Use an action (turn auto-ends when energy = 0)")
        output("  endturn               Manually end your turn (enemy responds, next turn begins)")
        output("  advance               Skip to next player turn (if stuck)")
        output("  auto                  Auto-resolve remainder of combat")

        output("\nContext:")
        if (activeCombat != null) {
            output("  In Combat: actions, targets, use, endturn, advance, auto")
        } else {
            when (flow.state().screen) {
                RunFlowScreen.MAIN_MENU -> output("  Main Menu: new, load, help, exit")
                RunFlowScreen.RUN_STATUS -> output("  In Run: play, status, save, menu")
                RunFlowScreen.REWARD_DRAFT -> output("  Reward Draft: draft, status, save")
                RunFlowScreen.RUN_COMPLETE -> output("  Run Complete: new, save, menu")
            }
        }
    }

    private fun startRun(tail: String) {
        val seed = tail.toLongOrNull() ?: 42L
        val state = flow.startNewRun(seed)
        emitMessage(state)
        renderScreen(state)
    }

    private fun printStatus() {
        val current = flow.state().session
        if (current == null) {
            output("No active run. Use 'new [seed]'.")
            return
        }

        output(
            "Run ${current.runId} | status=${current.status} | node=${current.currentNodeIndex}/${current.map.size} | " +
                "hp=${current.playerHealth}/${current.playerMaxHealth} | gold=${current.gold} | deck=${current.deck.size} | relics=${current.relics.size}"
        )

        if (current.status == RunStatus.IN_PROGRESS) {
            output("Current encounter: ${current.currentEncounter}")
        }

        val reward = current.pendingReward
        if (reward != null) {
            output("Pending reward: +${reward.gold} gold${if (reward.relicId != null) ", relic=${reward.relicId}" else ""}")
            reward.draftOptions.forEachIndexed { index, card ->
                val effect = if (card.damage > 0) "dmg=${card.damage}" else "block=${card.block}"
                output("  [$index] ${card.id} | ${card.name} | ${card.cardType} | cost=${card.energyCost} | $effect")
            }
        }

        output("Screen: ${flow.state().screen.name}")
    }

    private fun playEncounter() {
        val currentState = flow.state()
        val current = currentState.session
        if (current == null) {
            output("No active run. Use 'new [seed]'.")
            return
        }

        if (current.status != RunStatus.IN_PROGRESS) {
            output("Run already terminal: ${current.status}")
            return
        }

        if (current.pendingReward != null) {
            output("Choose draft reward first with 'draft <index|cardId>'.")
            printStatus()
            return
        }
        
        if (activeCombat != null) {
            output("Already in combat. Use 'actions', 'advance', or 'auto'.")
            return
        }

        try {
            // Start interactive combat
            val combat = runController.startInteractiveCombat(current)
            
            output("=== COMBAT STARTED ===")
            output("Encounter: ${current.currentEncounter}")
            
            // Auto-advance to first player turn
            val advanced = runController.advanceToNextPlayerTurn(combat)
            when (advanced) {
                is CombatStepResult.TurnAdvanced -> {
                    activeCombat = advanced.session
                    if (advanced.eventsEmitted.isNotEmpty()) {
                        output("\nInitial turn events: ${advanced.eventsEmitted.take(5).joinToString(", ")}")
                    }
                    printCombatStatus(advanced.session)
                    output("\nType 'actions' to see available actions, or 'help' for all commands.")
                }
                is CombatStepResult.BattleComplete -> {
                    handleBattleComplete(advanced)
                }
                else -> {
                    output("Unexpected combat state")
                }
            }
        } catch (ex: IllegalStateException) {
            output(ex.message ?: "Cannot start combat.")
        }
    }
    
    private fun showActions() {
        val combat = activeCombat
        if (combat == null) {
            output("Not in combat. Use 'play' to start an encounter.")
            return
        }
        
        val actions = runController.getAvailableActions(combat)
        if (actions.isEmpty()) {
            output("No actions available (not your turn?).")
            return
        }
        
        output("=== HAND (${combat.hand.size} cards) ===")
        actions.forEach { action ->
            val affordable = if (action.isAffordable) "✓" else "✗"
            val target = if (action.requiresTarget) " [needs target]" else ""
            val effect = when {
                action.damage > 0 -> "Dmg: ${action.damage}"
                else -> "Block: ${combat.hand.first { it.id == action.actionId }.block}"
            }
            output("  ${action.actionId}: ${action.name} | Cost: ${action.energyCost} | $effect $affordable$target")
        }
        output("\nCurrent energy: ${combat.battleState.energy}/${combat.battleState.maxEnergy}")
        output("Current armor: ${combat.playerArmor}")
        output("\nDeck: ${combat.drawPile.size} | Discard: ${combat.discardPile.size}")
        output("Use 'use <actionId> [targetId]' to execute an action")
    }
    
    private fun showTargets(actionId: String) {
        val combat = activeCombat
        if (combat == null) {
            output("Not in combat.")
            return
        }
        
        if (actionId.isBlank()) {
            output("Usage: targets <actionId>")
            return
        }
        
        val targets = runController.getValidTargets(combat, actionId)
        if (targets.isEmpty()) {
            output("No valid targets for action '$actionId'.")
            return
        }
        
        output("=== VALID TARGETS FOR $actionId ===")
        targets.forEach { target ->
            output("  ${target.id}: ${target.name} | HP: ${target.health}/${target.maxHealth}")
        }
    }
    
    private fun useAction(tail: String) {
        val combat = activeCombat
        if (combat == null) {
            output("Not in combat. Use 'play' to start an encounter.")
            return
        }
        
        if (tail.isBlank()) {
            output("Usage: use <actionId> [targetId]")
            return
        }
        
        val parts = tail.split(" ", limit = 2)
        val actionId = parts[0]
        val targetId = parts.getOrNull(1)?.trim()
        
        val command = CombatCommand(actionId = actionId, targetId = targetId)
        val result = runController.executePlayerAction(combat, command)
        
        when (result) {
            is CombatStepResult.ActionExecuted -> {
                activeCombat = result.session
                output("✓ Action executed")
                if (result.eventsEmitted.isNotEmpty()) {
                    output("${result.eventsEmitted.joinToString(" | ")}")
                }
                printCombatStatus(result.session)
                
                // Auto-end turn if energy is exhausted
                if (result.session.battleState.energy == 0) {
                    output("\n[Energy exhausted - ending turn]")
                    endPlayerTurn()
                }
            }
            is CombatStepResult.TurnAdvanced -> {
                activeCombat = result.session
                output("✓ Action executed")
                output("\n[Hand empty - turn ended automatically]")
                if (result.eventsEmitted.isNotEmpty()) {
                    output("Events: ${result.eventsEmitted.take(15).joinToString(", ")}")
                }
                printCombatStatus(result.session)
            }
            is CombatStepResult.BattleComplete -> {
                handleBattleComplete(result)
            }
            is CombatStepResult.InvalidAction -> {
                output("✗ Invalid action: ${result.message}")
            }
            else -> {
                output("Unexpected result")
            }
        }
    }
    
    private fun endPlayerTurn() {
        val combat = activeCombat
        if (combat == null) {
            output("Not in combat. Use 'play' to start an encounter.")
            return
        }
        
        val result = runController.endPlayerTurn(combat)
        
        when (result) {
            is CombatStepResult.TurnAdvanced -> {
                activeCombat = result.session
                output("✓ Turn complete | Enemy responded")
                if (result.eventsEmitted.isNotEmpty()) {
                    output("Events: ${result.eventsEmitted.take(15).joinToString(", ")}")
                }
                printCombatStatus(result.session)
            }
            is CombatStepResult.BattleComplete -> {
                handleBattleComplete(result)
            }
            is CombatStepResult.InvalidAction -> {
                output("✗ ${result.message}")
            }
            else -> {
                output("Unexpected result")
            }
        }
    }
    
    private fun advanceCombat() {
        val combat = activeCombat
        if (combat == null) {
            output("Not in combat.")
            return
        }
        
        val result = runController.advanceToNextPlayerTurn(combat)
        
        when (result) {
            is CombatStepResult.TurnAdvanced -> {
                activeCombat = result.session
                if (result.eventsEmitted.isNotEmpty()) {
                    output("Events: ${result.eventsEmitted.take(10).joinToString(", ")}")
                }
                printCombatStatus(result.session)
            }
            is CombatStepResult.BattleComplete -> {
                handleBattleComplete(result)
            }
            else -> {
                output("Unexpected result")
            }
        }
    }
    
    private fun autoResolveCombat() {
        val combat = activeCombat
        if (combat == null) {
            output("Not in combat.")
            return
        }
        
        output("Auto-resolving combat... [instant victory for testing]")
        
        // Force instant victory for quick testing
        val result = runController.instantVictory(combat)
        handleBattleComplete(result)
        
        // Old auto-resolve logic (disabled for quick testing)
        /*
        var currentCombat: CombatSession = combat
        var iterations = 0
        val maxIterations = 100
        
        while (!currentCombat.isComplete && iterations < maxIterations) {
            // Execute all affordable actions
            var actionsThisTurn = 0
            var turnAutoEnded = false
            while (true) {
                val actions = runController.getAvailableActions(currentCombat)
                val action = actions.firstOrNull { it.isAffordable }
                
                if (action != null) {
                    val targets = runController.getValidTargets(currentCombat, action.actionId)
                    val target = targets.firstOrNull()
                    val command = CombatCommand(action.actionId, target?.id)
                    
                    val result = runController.executePlayerAction(currentCombat, command)
                    when (result) {
                        is CombatStepResult.ActionExecuted -> {
                            currentCombat = result.session
                            actionsThisTurn++
                        }
                        is CombatStepResult.TurnAdvanced -> {
                            // Hand was empty, turn auto-ended
                            currentCombat = result.session
                            actionsThisTurn++
                            turnAutoEnded = true
                            break
                        }
                        is CombatStepResult.BattleComplete -> {
                            handleBattleComplete(result)
                            return
                        }
                        else -> break
                    }
                } else {
                    break // No more affordable actions
                }
            }
            
            // End turn if actions were taken and turn didn't auto-end
            if (actionsThisTurn > 0 && !turnAutoEnded) {
                val endTurnResult = runController.endPlayerTurn(currentCombat)
                when (endTurnResult) {
                    is CombatStepResult.TurnAdvanced -> currentCombat = endTurnResult.session
                    is CombatStepResult.BattleComplete -> {
                        handleBattleComplete(endTurnResult)
                        return
                    }
                    else -> break
                }
            } else if (actionsThisTurn == 0 && !turnAutoEnded) {
                // No actions taken (no affordable actions), end turn to proceed
                val endTurnResult = runController.endPlayerTurn(currentCombat)
                when (endTurnResult) {
                    is CombatStepResult.TurnAdvanced -> currentCombat = endTurnResult.session
                    is CombatStepResult.BattleComplete -> {
                        handleBattleComplete(endTurnResult)
                        return
                    }
                    else -> break
                }
            }
            // If turnAutoEnded is true, turn already advanced, just continue to next iteration
            
            iterations++
        }
        
        if (iterations >= maxIterations) {
            output("Combat exceeded iteration limit. Ending combat.")
            activeCombat = null
        }
        */
    }
    
    private fun handleBattleComplete(result: CombatStepResult.BattleComplete) {
        activeCombat = null
        
        if (result.victory) {
            output("\n=== VICTORY ===")
            output("Battle won in ${result.session.turnCount} turns!")
        } else {
            output("\n=== DEFEAT ===")
            output("You were defeated.")
        }
        
        // Update the flow state with the new session
        val updatedSession = result.updatedRunSession
        flow.updateSession(updatedSession)
        
        when (updatedSession.status) {
            RunStatus.VICTORY -> {
                output("Run complete: VICTORY")
                renderScreen()
            }
            RunStatus.DEFEAT -> {
                output("Run complete: DEFEAT")
                renderScreen()
            }
            RunStatus.IN_PROGRESS -> {
                if (updatedSession.pendingReward != null) {
                    output("Reward available. Choose with 'draft <index|cardId>'.")
                }
                renderScreen()
            }
        }
    }
    
    private fun printCombatStatus(combat: CombatSession) {
        val state = combat.battleState
        output("\n--- Combat Status ---")
        output("Turn: ${combat.turnCount} | Phase: ${state.phase}")
        output("Player: HP ${state.player.health}/${state.player.maxHealth} | Energy: ${state.energy}/${state.maxEnergy} | Armor: ${combat.playerArmor}")
        output("Hand: ${combat.hand.size} | Deck: ${combat.drawPile.size} | Discard: ${combat.discardPile.size}")
        
        state.enemies.forEach { enemy ->
            val status = if (enemy.isAlive) "ALIVE" else "DEAD"
            output("Enemy ${enemy.id}: HP ${enemy.health}/${enemy.maxHealth} [$status]")
        }
    }

    private fun chooseDraft(tail: String) {
        val current = flow.state().session
        if (current == null) {
            output("No active run. Use 'new [seed]'.")
            return
        }

        val reward = current.pendingReward
        if (reward == null) {
            output("No pending reward to draft.")
            return
        }

        if (tail.isBlank()) {
            output("Usage: draft <index|cardId>")
            return
        }

        val cardId = tail.toIntOrNull()?.let { index ->
            reward.draftOptions.getOrNull(index)?.id
        } ?: tail

        try {
            val state = flow.chooseDraftByCardId(cardId)
            emitMessage(state)
            renderScreen(state)
        } catch (ex: IllegalArgumentException) {
            output(ex.message ?: "Invalid draft choice.")
        }
    }

    private fun saveSession(tail: String) {
        if (flow.state().session == null) {
            output("No active run. Use 'new [seed]'.")
            return
        }

        if (tail.isBlank()) {
            output("Usage: save <path>")
            return
        }

        val path = Path.of(tail)
        val state = flow.save(path)
        emitMessage(state)
    }

    private fun loadSession(tail: String) {
        if (tail.isBlank()) {
            output("Usage: load <path>")
            return
        }

        val path = Path.of(tail)
        val state = flow.load(path)
        emitMessage(state)
        renderScreen(state)
    }

    private fun returnToMainMenu() {
        activeCombat = null
        val state = flow.clearToMenu()
        emitMessage(state)
        renderScreen(state)
    }

    private fun renderScreen(state: RunFlowState = flow.state()) {
        when (state.screen) {
            RunFlowScreen.MAIN_MENU -> {
                output("=== MAIN MENU ===")
                output("Use 'new [seed]' to start or 'load <path>' to continue a saved run.")
            }

            RunFlowScreen.RUN_STATUS -> {
                output("=== RUN STATUS ===")
                printStatus()
                output("Action: 'play' to continue encounter progression.")
            }

            RunFlowScreen.REWARD_DRAFT -> {
                output("=== REWARD DRAFT ===")
                printStatus()
                output("Action: 'draft <index|cardId>' to claim reward and continue.")
            }

            RunFlowScreen.RUN_COMPLETE -> {
                output("=== RUN COMPLETE ===")
                printStatus()
                output("Action: 'new [seed]' for another run, or 'menu' to clear state.")
            }
        }
    }

    private fun emitMessage(state: RunFlowState) {
        state.message?.let { message -> output(message) }
    }

    private fun splitHead(text: String): Pair<String, String> {
        val firstSpace = text.indexOf(' ')
        return if (firstSpace < 0) {
            text to ""
        } else {
            text.substring(0, firstSpace) to text.substring(firstSpace + 1).trim()
        }
    }
}
