plugins {
    id("stand.java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

description = "kafka-consumer"

dependencies {
    implementation(project(":kafka-config"))
}
