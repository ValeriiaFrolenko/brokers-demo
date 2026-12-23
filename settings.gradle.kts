plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "brokers-demo"

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

include("common")
include("rabbit-config", "rabbit-producer", "rabbit-consumer")
include("kafka-config", "kafka-producer", "kafka-consumer")
