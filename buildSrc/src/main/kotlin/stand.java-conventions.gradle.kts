plugins {
    java
}

group = "vfrolenko"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// constructor binding of @ConfigurationProperties records needs parameter names
tasks.withType<JavaCompile> {
    options.compilerArgs.add("-parameters")
}

dependencies {
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
}
