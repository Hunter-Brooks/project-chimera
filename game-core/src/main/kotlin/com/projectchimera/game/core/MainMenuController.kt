package com.projectchimera.game.core

sealed interface MainMenuState {
    data object Idle : MainMenuState
    data class InRun(val session: RunSession) : MainMenuState
    data object Exiting : MainMenuState
}

class MainMenuController(
    private val runController: RunController
) {
    fun startNewRun(seed: Long): MainMenuState =
        MainMenuState.InRun(runController.startRun(seed))

    fun returnToMenu(state: MainMenuState): MainMenuState {
        return when (state) {
            MainMenuState.Exiting,
            MainMenuState.Idle -> MainMenuState.Idle

            is MainMenuState.InRun -> {
                if (state.session.isTerminal()) MainMenuState.Idle else state
            }
        }
    }

    fun exit(): MainMenuState = MainMenuState.Exiting
}
