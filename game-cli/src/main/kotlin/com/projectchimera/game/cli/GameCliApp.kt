package com.projectchimera.game.cli

fun main(args: Array<String>) {
    val engine = GameCliEngine(output = ::println)
    // Batch mode: run full run automatically for debugging
    if (args.contains("batch")) {
        val facade = com.projectchimera.game.core.RunFlowFacade()
        println("Starting automated run (batch mode) ...")
        var state = facade.startNewRun(42)
        println(state.message)
        while (state.session?.status == com.projectchimera.game.core.RunStatus.IN_PROGRESS) {
            // Play encounter
            val play = facade.playEncounter()
            println(play.message)
            // If reward pending, choose first option
            if (play.session?.pendingReward != null) {
                println("Draft available, auto-choosing index 0")
                state = facade.chooseDraftByIndex(0)
                println(state.message)
            } else {
                state = play
            }
        }
        println("Final status: ${state.session?.status} | node=${state.session?.currentNodeIndex}/${state.session?.map?.size}")
        return
    }

    engine.printWelcome()

    while (true) {
        print("> ")
        val line = readlnOrNull() ?: break
        val shouldContinue = engine.handle(line)
        if (!shouldContinue) break
    }
}
