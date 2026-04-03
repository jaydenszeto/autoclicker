plugins {
    java
    id("com.gradleup.shadow") version "8.3.5"
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.github.kwhat:jnativehook:2.2.2")
    implementation("net.java.dev.jna:jna:5.14.0")
    implementation("com.formdev:flatlaf:3.4.1")
}

tasks.shadowJar {
    archiveBaseName.set("autoclicker")
    archiveClassifier.set("")
    manifest {
        attributes("Main-Class" to "autoclicker.AutoClicker")
    }
}
