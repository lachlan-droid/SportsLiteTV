// Keep the pure Kotlin policies testable without Android, a TV or a provider login.
plugins {
    kotlin("jvm") version "2.3.0"
}

repositories { mavenCentral() }

dependencies {
    testImplementation(kotlin("test-junit"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
}

kotlin.sourceSets.named("test") {
    kotlin.srcDirs("../app/src/main/java", "../app/src/test/java")
    for (policy in listOf("data/LiteRefreshPolicy", "data/GuideRefreshQueue", "player/LiveTvBufferPolicy")) {
        kotlin.include("com/nuvio/tv/livetv/$policy.kt", "com/nuvio/tv/livetv/${policy}Test.kt")
    }
}

tasks.test {
    testLogging.events("passed", "failed")
}
