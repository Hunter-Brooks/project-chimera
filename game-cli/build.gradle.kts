plugins {
    application
}

dependencies {
    implementation(project(":game-core"))
    implementation(project(":engine-core"))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.1")
}

application {
    mainClass.set("com.projectchimera.game.cli.GameCliAppKt")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}
