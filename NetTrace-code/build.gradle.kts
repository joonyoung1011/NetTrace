plugins {
    kotlin("jvm") version "2.4.10"
    application
}

group = "org.example"
version = "0.1.0"

repositories {
    mavenCentral()
}



dependencies {
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    implementation("com.google.code.gson:gson:2.13.2")
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass.set("dev.nettrace.MainKt")
}
tasks.test {
    useJUnitPlatform()
}