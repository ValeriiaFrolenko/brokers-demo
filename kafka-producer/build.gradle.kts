plugins {
    id("stand.java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

description = "kafka-producer"

dependencies {
    implementation(project(":kafka-common"))
}
