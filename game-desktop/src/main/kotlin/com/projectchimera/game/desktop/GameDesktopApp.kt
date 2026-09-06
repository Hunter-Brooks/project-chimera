package com.projectchimera.game.desktop

import com.projectchimera.game.core.DraftCard
import com.projectchimera.game.core.RunFlowFacade
import com.projectchimera.game.core.RunFlowScreen
import com.projectchimera.game.core.RunFlowState
import com.projectchimera.game.core.RunSession
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.nio.file.Path
import javax.swing.DefaultComboBoxModel
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.JTextField
import javax.swing.SwingUtilities
import javax.swing.WindowConstants

fun main(args: Array<String>) {
    // Headless smoke-test mode: run interactive combat sequence and exit
    if (args.contains("smoke")) {
        val flow = RunFlowFacade()
        println("Starting smoke test run...")
        val s1 = flow.startNewRun(42)
        println(s1.message)
        val s2 = flow.startInteractiveCombatSession()
        println(s2.message)
        val combat = flow.getActiveCombat()
        if (combat == null) {
            println("Failed to start combat")
            return
        }

        println("Hand: ${combat.hand.map { it.id + ":" + it.name }}")
        // Prefer playing a defend (no target required). Otherwise skip targeted attacks.
        val defend = combat.hand.firstOrNull { it.id.contains("defend") }
        if (defend != null) {
            val r1 = flow.executeCombatAction(defend.id, null)
            println(r1.message)
        } else {
            println("No defend in hand; skipping immediate play")
        }

        val r2 = flow.endPlayerTurnCombat()
        println(r2.message)

        val r3 = flow.autoResolveCombat()
        println(r3.message)

        println("Smoke test complete. Run status: ${flow.state().session?.status}")
        return
    }

    SwingUtilities.invokeLater {
        GameDesktopWindow().isVisible = true
    }
}

private class GameDesktopWindow : JFrame("Project Chimera MVP Desktop") {
    private val flow = RunFlowFacade()

    private val seedField = JTextField("42", 8)
    private val savePathField = JTextField("run-save.json", 20)

    private val newRunButton = JButton("New Run")
    private val playButton = JButton("Play / Continue")
    private val combatStartButton = JButton("Start Combat")
    private val combatActionsButton = JButton("Actions")
    private val useCardField = JTextField(12)
    private val targetField = JTextField(8)
    private val useButton = JButton("Use")
    private val endTurnButton = JButton("EndTurn")
    private val autoButton = JButton("Auto")
    private val draftCombo = JComboBox<String>()
    private val draftButton = JButton("Draft Selected")
    private val saveButton = JButton("Save")
    private val loadButton = JButton("Load")
    private val menuButton = JButton("Main Menu")
    private val refreshButton = JButton("Refresh")
    private val cardPanel = JPanel(FlowLayout(FlowLayout.LEFT, 8, 6))
    private val enemyPanel = JPanel()

    private val statusLabel = JLabel("Ready")
    private val energyLabel = JLabel("Energy: -")
    private val detailsArea = JTextArea()

    private var currentDraftOptions: List<DraftCard> = emptyList()

    private var lastDraftKey: String? = null
    init {
        defaultCloseOperation = WindowConstants.EXIT_ON_CLOSE
        minimumSize = Dimension(1000, 700)

        layout = BorderLayout(8, 8)

        val topPanel = JPanel(BorderLayout(8, 8))
        topPanel.add(controlPanel(), BorderLayout.NORTH)
        val statusPanel = JPanel(FlowLayout(FlowLayout.LEFT, 8, 6))
        statusPanel.add(statusLabel)
        statusPanel.add(energyLabel)
        topPanel.add(statusPanel, BorderLayout.SOUTH)

        detailsArea.isEditable = false
        detailsArea.lineWrap = true
        detailsArea.wrapStyleWord = true

        add(topPanel, BorderLayout.NORTH)
        add(JScrollPane(detailsArea), BorderLayout.CENTER)
        add(cardPanel, BorderLayout.SOUTH)
        // Right-side enemy stats panel
        enemyPanel.layout = javax.swing.BoxLayout(enemyPanel, javax.swing.BoxLayout.Y_AXIS)
        enemyPanel.border = javax.swing.BorderFactory.createEmptyBorder(8,8,8,8)
        enemyPanel.preferredSize = Dimension(260, 0)
        add(enemyPanel, BorderLayout.EAST)

        wireActions()
        render(flow.state(message = "Desktop UI ready"))
    }

    private fun updateEnemyPanel(state: RunFlowState) {
        enemyPanel.removeAll()
        val combat = flow.getActiveCombat()
        if (combat != null) {
            val enemies = combat.battleState.enemies
            enemies.forEachIndexed { idx, e: com.projectchimera.engine.core.CombatantState ->
                val p = JPanel(FlowLayout(FlowLayout.LEFT))
                val title = JLabel("[${idx}] ${e.id}")
                title.font = title.font.deriveFont(12f)
                p.add(title)
                p.add(JLabel("HP: ${e.health}/${e.maxHealth}"))
                p.add(JLabel("Armor: ${e.armor}"))
                val statusText = if (e.statuses.isEmpty()) "-" else e.statuses.joinToString(",")
                p.add(JLabel("Status: $statusText"))
                if (!e.isAlive) {
                    p.add(JLabel("(dead)"))
                }
                enemyPanel.add(p)
            }
        } else {
            enemyPanel.add(JLabel("(No active combat)"))
        }
        enemyPanel.revalidate()
        enemyPanel.repaint()
    }

    private fun controlPanel(): JPanel {
        val panel = JPanel(FlowLayout(FlowLayout.LEFT, 8, 6))
        panel.add(JLabel("Seed:"))
        panel.add(seedField)
        panel.add(newRunButton)
        panel.add(playButton)
        panel.add(combatStartButton)
        panel.add(combatActionsButton)
        panel.add(JLabel("Card:"))
        panel.add(useCardField)
        panel.add(JLabel("Target:"))
        panel.add(targetField)
        panel.add(useButton)
        panel.add(endTurnButton)
        panel.add(autoButton)
        panel.add(JLabel("Draft:"))
        panel.add(draftCombo)
        panel.add(draftButton)
        panel.add(JLabel("Path:"))
        panel.add(savePathField)
        panel.add(saveButton)
        panel.add(loadButton)
        panel.add(menuButton)
        panel.add(refreshButton)
        return panel
    }

    private fun wireActions() {
        newRunButton.addActionListener {
            val seed = seedField.text.trim().toLongOrNull() ?: 42L
            safely { flow.startNewRun(seed) }
        }

        playButton.addActionListener {
            safely { flow.playEncounter() }
        }

        combatStartButton.addActionListener {
            safely { flow.startInteractiveCombatSession() }
        }

        combatActionsButton.addActionListener {
            val combat = flow.getActiveCombat()
            if (combat == null) {
                showWarning("No active combat. Start a combat first.")
            } else {
                val actions = run {
                    val avail = (flow.getActiveCombat()?.let { com ->
                        // reuse RunController formatting via RunController.getAvailableActions if needed
                        // Here just list hand
                        com.hand.map { c -> "${c.id} | ${c.name} | cost=${c.energyCost} dmg=${c.damage} block=${c.block}" }
                    } ?: emptyList())
                    avail.joinToString("\n")
                }
                JOptionPane.showMessageDialog(this, "Hand:\n$actions", "Hand", JOptionPane.INFORMATION_MESSAGE)
            }
        }

        useButton.addActionListener {
            val cardId = useCardField.text.trim()
            val target = targetField.text.trim().ifBlank { null }
            if (cardId.isBlank()) {
                showWarning("Enter card id to use (e.g. card-strike)")
                return@addActionListener
            }
            safely { flow.executeCombatAction(cardId, target) }
        }

        endTurnButton.addActionListener {
            safely { flow.endPlayerTurnCombat() }
        }

        autoButton.addActionListener {
            safely { flow.autoResolveCombat() }
        }

        draftButton.addActionListener {
            val index = draftCombo.selectedIndex
            if (index < 0 || currentDraftOptions.isEmpty()) {
                showWarning("No draft option selected.")
                return@addActionListener
            }
            safely { flow.chooseDraftByIndex(index) }
        }

        saveButton.addActionListener {
            val text = savePathField.text.trim()
            if (text.isBlank()) {
                showWarning("Provide a save path.")
                return@addActionListener
            }
            safely { flow.save(Path.of(text)) }
        }

        loadButton.addActionListener {
            val text = savePathField.text.trim()
            if (text.isBlank()) {
                showWarning("Provide a load path.")
                return@addActionListener
            }
            safely { flow.load(Path.of(text)) }
        }

        menuButton.addActionListener {
            safely { flow.clearToMenu() }
        }

        refreshButton.addActionListener {
            render(flow.state())
        }
    }

    private fun safely(block: () -> RunFlowState) {
        try {
            val state = block()
            render(state)
        } catch (ex: Exception) {
            showWarning(ex.message ?: "Action failed.")
        }
    }

    private fun render(state: RunFlowState) {
        statusLabel.text = buildStatus(state)
        // Update energy display: show current combat energy if active
        val combat = flow.getActiveCombat()
        if (combat != null) {
            val s = combat.battleState
            energyLabel.text = "Energy: ${s.energy}/${s.maxEnergy}"
        } else {
            energyLabel.text = "Energy: -"
        }
        detailsArea.text = buildDetails(state)
        updateDraftModel(state.session)
        updateCardPanel(state)
        updateEnemyPanel(state)
        updateControlEnablement(state.screen, state.session)
        // If there's a pending reward, surface the draft dialog once so users know to pick.
        val session = state.session
        if (state.screen == com.projectchimera.game.core.RunFlowScreen.REWARD_DRAFT && session?.pendingReward != null) {
            val key = "${session.runId}:${session.currentNodeIndex}:${session.pendingReward.hashCode()}"
            if (key != lastDraftKey) {
                lastDraftKey = key
                // If running headless (smoke tests), skip interactive dialog
                if (!java.awt.GraphicsEnvironment.isHeadless()) {
                    // Build option list
                    val opts = session.pendingReward!!.draftOptions
                    val lines = opts.mapIndexed { idx, c -> "[$idx] ${c.name} (cost=${c.energyCost} dmg=${c.damage} block=${c.block})" }
                    val prompt = "A reward draft is available. Type index (0-${opts.size - 1}) to choose, or Cancel to skip:\n\n" + lines.joinToString("\n")
                    val input = JOptionPane.showInputDialog(this, prompt, "Draft Available", JOptionPane.PLAIN_MESSAGE)
                    if (input != null) {
                        val chosen = input.trim().toIntOrNull()
                        if (chosen != null && chosen in 0 until opts.size) {
                            try {
                                val state = flow.chooseDraftByIndex(chosen)
                                render(state)
                            } catch (ex: Exception) {
                                showWarning(ex.message ?: "Failed to draft card")
                            }
                        } else {
                            showWarning("Invalid draft index: $input")
                        }
                    }
                }
            }
        }
    }

    private fun buildStatus(state: RunFlowState): String {
        val session = state.session
        val core = if (session == null) {
            "Screen=${state.screen.name}"
        } else {
            "Screen=${state.screen.name} | ${session.status} | node=${session.currentNodeIndex}/${session.map.size}"
        }
        return if (state.message.isNullOrBlank()) core else "$core | ${state.message}"
    }

    private fun buildDetails(state: RunFlowState): String {
        val session = state.session ?: return "Main Menu\n\nStart a new run or load a save."

        return buildString {
            appendLine("Node: ${session.currentNodeIndex}/${session.map.size}")
            appendLine("Current Encounter: ${session.currentEncounter}")
            appendLine("HP: ${session.playerHealth}/${session.playerMaxHealth}")
            appendLine("Gold: ${session.gold}")
            appendLine("Deck Size: ${session.deck.size}")
            appendLine("Relics: ${if (session.relics.isEmpty()) "(none)" else session.relics.joinToString()}")
            appendLine()
            // Do not show map while in active combat; keep map visible in non-combat run status
            val inCombat = flow.getActiveCombat() != null
            if (!inCombat) {
                appendLine("Map:")
                session.map.forEachIndexed { index, encounter ->
                    val marker = when {
                        index < session.currentNodeIndex -> "✓"
                        index == session.currentNodeIndex && session.status == com.projectchimera.game.core.RunStatus.IN_PROGRESS -> "->"
                        else -> "·"
                    }
                    appendLine("  $marker [$index] $encounter")
                }
            }

            val reward = session.pendingReward
            if (reward != null) {
                appendLine()
                appendLine("Pending Reward")
                appendLine("  Gold: +${reward.gold}")
                if (reward.relicId != null) {
                    appendLine("  Relic: ${reward.relicId}")
                }
                appendLine("  Draft Options:")
                reward.draftOptions.forEachIndexed { idx, card ->
                    val effect = if (card.damage > 0) "dmg=${card.damage}" else "block=${card.block}"
                    appendLine("    [$idx] ${card.id} | ${card.name} | ${card.cardType} | cost=${card.energyCost} | $effect")
                }
            }
        }
    }

    private fun updateDraftModel(session: RunSession?) {
        val reward = session?.pendingReward
        currentDraftOptions = reward?.draftOptions ?: emptyList()
        val model = DefaultComboBoxModel<String>()
        currentDraftOptions.forEachIndexed { index, card ->
            model.addElement("[$index] ${card.name} (${card.id})")
        }
        draftCombo.model = model
        if (model.size > 0) {
            draftCombo.selectedIndex = 0
        }
    }

    private fun updateCardPanel(state: RunFlowState) {
        cardPanel.removeAll()
        val session = state.session

        // If reward draft screen, show draft options as clickable cards
        if (state.screen == com.projectchimera.game.core.RunFlowScreen.REWARD_DRAFT && session?.pendingReward != null) {
            val opts = session.pendingReward!!.draftOptions
            opts.forEachIndexed { idx, card ->
                val label = buildString {
                    append("${card.name} (${card.id})")
                    append(" | cost=${card.energyCost}")
                    if (card.damage > 0) append(" dmg=${card.damage}")
                    if (card.block > 0) append(" block=${card.block}")
                }
                val btn = JButton(label)
                btn.addActionListener {
                    safely { flow.chooseDraftByIndex(idx) }
                }
                cardPanel.add(btn)
            }
        } else {
            // If in active combat, show hand cards for quick play
            val combat = flow.getActiveCombat()
            if (combat != null && combat.hand.isNotEmpty()) {
                combat.hand.forEach { card ->
                    val label = buildString {
                        append("${card.name} (${card.id})")
                        append(" | cost=${card.energyCost}")
                        if (card.damage > 0) append(" dmg=${card.damage}")
                        if (card.block > 0) append(" block=${card.block}")
                    }
                    val btn = JButton(label)
                    btn.addActionListener {
                        // Determine if card requires a target: attack cards (damage>0) require a target
                        val requiresTarget = card.damage > 0
                        if (!requiresTarget) {
                            safely { flow.executeCombatAction(card.id, null) }
                        } else {
                            val alive = combat.battleState.enemies.filter { e: com.projectchimera.engine.core.CombatantState -> e.isAlive }
                            if (alive.isEmpty()) {
                                showWarning("No valid targets for ${card.name}.")
                            } else if (alive.size == 1) {
                                // Auto-target single enemy
                                val targetId = alive.first().id
                                safely { flow.executeCombatAction(card.id, targetId) }
                            } else {
                                // Multiple targets: show selection dialog
                                val opts = alive.map { e: com.projectchimera.engine.core.CombatantState -> "${e.id}: ${e.health}/${e.maxHealth}" }.toTypedArray()
                                val choice = JOptionPane.showInputDialog(this, "Select target for ${card.name}", "Select Target", JOptionPane.PLAIN_MESSAGE, null, opts, opts[0])
                                if (choice != null) {
                                    val choiceStr = choice.toString()
                                    val chosenId = choiceStr.split(":").firstOrNull()?.trim()
                                    if (!chosenId.isNullOrBlank()) {
                                        safely { flow.executeCombatAction(card.id, chosenId) }
                                    }
                                }
                            }
                        }
                    }
                    cardPanel.add(btn)
                }
            } else {
                // Fallback: small hint
                cardPanel.add(JLabel("(No cards to show)"))
            }
        }

        cardPanel.revalidate()
        cardPanel.repaint()
    }

    private fun updateControlEnablement(screen: RunFlowScreen, session: RunSession?) {
        val hasSession = session != null
        newRunButton.isEnabled = true
        loadButton.isEnabled = true
        menuButton.isEnabled = hasSession
        refreshButton.isEnabled = true

        playButton.isEnabled = screen == RunFlowScreen.RUN_STATUS
        draftButton.isEnabled = screen == RunFlowScreen.REWARD_DRAFT && currentDraftOptions.isNotEmpty()
        saveButton.isEnabled = hasSession
        draftCombo.isEnabled = draftButton.isEnabled
    }

    private fun showWarning(message: String) {
        JOptionPane.showMessageDialog(this, message, "Chimera", JOptionPane.WARNING_MESSAGE)
    }
}
