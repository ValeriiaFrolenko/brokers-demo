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
include("rabbit-common", "rabbit-producer", "rabbit-consumer")
include("kafka-common", "kafka-producer", "kafka-consumer")
