plugins {
    application
}

dependencies {
    implementation(project(":game-core"))
}

application {
    mainClass.set("com.projectchimera.game.desktop.GameDesktopAppKt")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}
