plugins {
    application
}

dependencies {
    implementation(project(":game-core"))
    implementation(project(":engine-core"))
    implementation(project(":game-cli"))
}

application {
    mainClass.set("com.projectchimera.game.desktop.GameDesktopAppKt")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}
