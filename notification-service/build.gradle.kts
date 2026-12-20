plugins {
    id("stand.java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

description = "notification-service"

dependencies {
    implementation(project(":common"))
}
