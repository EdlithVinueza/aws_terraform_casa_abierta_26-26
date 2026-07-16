plugins {
    id("java")
    id("io.quarkus") version "3.35.2"
    id("io.freefair.lombok") version "9.2.0"
}

group = "org.cloudlauncher"
version = "1.0.0-SNAPSHOT"

repositories {
    mavenCentral()
}
val quarkusVersion =  "3.35.2"

dependencies {
    implementation(enforcedPlatform("io.quarkus.platform:quarkus-bom:${quarkusVersion}"))

    // REST API & JSON
    implementation("io.quarkus:quarkus-rest-jackson")

    // Database (JPA + Panache + H2)
    implementation("io.quarkus:quarkus-hibernate-orm-panache")
    implementation("io.quarkus:quarkus-jdbc-h2")

    // Scheduler (Cron Jobs)
    implementation("io.quarkus:quarkus-scheduler")

    // DI Container
    implementation("io.quarkus:quarkus-arc")

    // Testing
    testImplementation("io.quarkus:quarkus-junit5")
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}
