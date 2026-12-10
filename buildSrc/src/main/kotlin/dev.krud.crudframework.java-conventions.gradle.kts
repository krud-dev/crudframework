plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
}

repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:${Versions.SPRING_BOOT}"))
    // Kotlin
    implementation("org.jetbrains.kotlin:kotlin-stdlib")
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    // Misc
    api("org.jetbrains:annotations:23.0.0")

    // Test
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.mockito.kotlin:mockito-kotlin:6.4.0")
    testImplementation("io.strikt:strikt-core:0.35.1")
    testImplementation("org.springframework.boot:spring-boot-starter-test")

    constraints {
        // KRUD
        implementation("dev.krud:shapeshift:${Versions.SHAPESHIFT}")
        implementation("dev.krud:spring-boot-starter-shapeshift:${Versions.SHAPESHIFT}")

        // Others
        implementation("com.google.code.gson:gson:${Versions.GSON}")
        implementation("com.github.tomas-langer:chalk:${Versions.CHALK}")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.named<Jar>("jar") {
    enabled = true
    archiveClassifier.set("")
}

kotlin {
    jvmToolchain(17)
}