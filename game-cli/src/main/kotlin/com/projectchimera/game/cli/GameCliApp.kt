package com.projectchimera.game.cli

fun main() {
    val engine = GameCliEngine(output = ::println)
    engine.printWelcome()

    while (true) {
        print("> ")
        val line = readlnOrNull() ?: break
        val shouldContinue = engine.handle(line)
        if (!shouldContinue) break
    }
}
