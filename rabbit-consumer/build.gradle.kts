plugins {
    id("stand.java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

description = "rabbit-consumer"

dependencies {
    implementation(project(":rabbit-common"))
}
