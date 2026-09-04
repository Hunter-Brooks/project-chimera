package com.projectchimera.game.desktop

import com.projectchimera.game.cli.GameCliEngine
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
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
                        if (history.isNotEmpty() && historyIndex > 0) {
                            historyIndex--
                            inputField.text = history[historyIndex]
                        } else if (history.isNotEmpty() && historyIndex == -1) {
                            historyIndex = history.size - 1
                            inputField.text = history[historyIndex]
                        }
                        e.consume()
                    }
                    KeyEvent.VK_DOWN -> {
                        if (history.isNotEmpty() && historyIndex < history.size - 1) {
                            historyIndex++
                            inputField.text = history[historyIndex]
                        } else {
                            historyIndex = history.size
                            inputField.text = ""
                        }
                        e.consume()
                    }
                }
            }
        })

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
}
