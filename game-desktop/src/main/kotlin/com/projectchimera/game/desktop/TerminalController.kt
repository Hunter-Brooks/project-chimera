package com.projectchimera.game.desktop

import com.projectchimera.game.cli.GameCliEngine
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption
import javax.swing.JButton
import javax.swing.JFrame
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.JTextField
import javax.swing.SwingUtilities

/**
 * A simple Swing "terminal" window that delegates command handling to GameCliEngine.
 * This provides an in-window terminal experience (not the system terminal).
 */
class TerminalController : JFrame("Project Chimera — Terminal Mode") {
    private val textArea = JTextArea()
    private val inputField = JTextField()
    private val engine: GameCliEngine

    private val history = mutableListOf<String>()
    private var historyIndex = -1
    private val historyFile: Path = Paths.get(System.getProperty("user.dir"), ".cmnd_history")
    private val commands = listOf(
        "help","new","status","play","continue","actions","targets","use","endturn",
        "advance","auto","draft","save","load","menu","exit","quit","draw","show-hand",
        "inspect","shuffle","dump-state","spawn","show-hand","inspect","show-hand"
    ).distinct()

    init {
        defaultCloseOperation = EXIT_ON_CLOSE
        minimumSize = Dimension(800, 600)
        layout = BorderLayout(6, 6)

        textArea.isEditable = false
        textArea.lineWrap = true

        val bottom = JPanel(BorderLayout())
        inputField.columns = 80
        val exitButton = JButton("Exit")
        exitButton.addActionListener { dispose() }
        bottom.add(inputField, BorderLayout.CENTER)
        bottom.add(exitButton, BorderLayout.EAST)

        add(JScrollPane(textArea), BorderLayout.CENTER)
        add(bottom, BorderLayout.SOUTH)

        // Wire up CLI engine to append output into text area
        engine = GameCliEngine(output = { appendOutput(it) })

        inputField.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                when (e.keyCode) {
                    KeyEvent.VK_ENTER -> {
                        val line = inputField.text.trim()
                        if (line.isNotEmpty()) {
                            appendOutput("\n> $line")
                            history.add(line)
                            historyIndex = history.size
                            inputField.text = ""
                            // Handle command on background thread to keep UI responsive
                            Thread {
                                val cont = engine.handle(line)
                                if (!cont) {
                                    SwingUtilities.invokeLater { dispose() }
                                }
                            }.start()
                        }
                        e.consume()
                    }
                    KeyEvent.VK_UP -> {
                        if (history.isNotEmpty()) {
                            if (historyIndex == -1) historyIndex = history.size
                            if (historyIndex > 0) historyIndex--
                            if (historyIndex in history.indices) inputField.text = history[historyIndex]
                        }
                        e.consume()
                    }
                    KeyEvent.VK_DOWN -> {
                        if (history.isNotEmpty()) {
                            if (historyIndex < history.size) historyIndex++
                            inputField.text = if (historyIndex in history.indices) history[historyIndex] else ""
                        }
                        e.consume()
                    }
                    KeyEvent.VK_TAB -> {
                        // Tab-complete the current token
                        val text = inputField.text
                        val cursor = inputField.caretPosition
                        val prefix = text.substring(0, cursor)
                        val token = prefix.trimStart().split(" ").lastOrNull() ?: ""
                        val beforeToken = prefix.removeSuffix(token)
                        val lowerToken = token.lowercase()
                        val matches = commands.filter { it.startsWith(lowerToken) }
                        when (matches.size) {
                            0 -> { /* no-op */ }
                            1 -> {
                                inputField.text = beforeToken + matches.first() + " "
                                inputField.caretPosition = inputField.text.length
                            }
                            else -> {
                                appendOutput("Matches: ${matches.joinToString(", ")}")
                            }
                        }
                        e.consume()
                    }
                }
            }
        })

        // Load persisted history
        loadHistory()

        // Show welcome and initial render
        appendOutput("Project Chimera — Terminal Mode")
        appendOutput("Type 'help' for commands.")
        engine.printWelcome()
    }

    private fun appendOutput(text: String) {
        SwingUtilities.invokeLater {
            textArea.append(text + "\n")
            textArea.caretPosition = textArea.document.length
        }
    }

    private fun loadHistory() {
        try {
            if (Files.exists(historyFile)) {
                Files.readAllLines(historyFile, StandardCharsets.UTF_8).forEach { line ->
                    if (line.isNotBlank()) history.add(line)
                }
                historyIndex = history.size
            }
        } catch (ex: Exception) {
            appendOutput("(Could not load history: ${ex.message})")
        }
    }

    private fun saveHistory() {
        try {
            val toWrite = history.takeLast(500) // keep last 500 entries
            Files.write(historyFile, toWrite, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)
        } catch (ex: Exception) {
            appendOutput("(Could not save history: ${ex.message})")
        }
    }

    override fun dispose() {
        saveHistory()
        super.dispose()
    }
}
