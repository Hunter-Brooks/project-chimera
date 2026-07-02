package com.projectchimera.engine.testkit

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.extension
import kotlin.streams.asSequence
import kotlin.test.Test
import kotlin.test.assertTrue

class Phase4ArchitectureGuardrailTest {

    @Test
    fun `combat engine forbids named content branching patterns`() {
        val root = Paths.get(System.getProperty("user.dir")).toAbsolutePath()
        val projectRoot = if (Files.exists(root.resolve("engine-core"))) {
            root
        } else {
            root.parent
        }
        val sourceRoot = projectRoot.resolve("engine-core").resolve("src").resolve("main").resolve("kotlin")

        val violations = Files.walk(sourceRoot).use { stream ->
            stream.asSequence()
                .filter { path -> path.extension == "kt" }
                .flatMap { path -> scanFile(path).asSequence() }
                .toList()
        }

        assertTrue(
            violations.isEmpty(),
            "Forbidden named-content branching patterns found:\n${violations.joinToString("\n")}" 
        )
    }

    private fun scanFile(path: Path): List<String> {
        val text = Files.readString(path)
        val lower = text.lowercase()
        val patterns = listOf(
            Regex("\\bburn\\b"),
            Regex("\\bgoblin\\b"),
            Regex("\\bfireball\\b"),
            Regex("\\bpoison\\b"),
            Regex("\\bskeleton\\b"),
            Regex("actionid\\.contains\\("),
            Regex("actionid\\.startswith\\("),
            Regex("contains\\(\\\"strike\\\""),
            Regex("contains\\(\\\"free\\\""),
            Regex("startswith\\(\\\"enemy-\\\"")
        )

        return patterns
            .filter { regex -> regex.containsMatchIn(lower) }
            .map { regex -> "${path.toString().replace('\\', '/')}: pattern=${regex.pattern}" }
    }
}
