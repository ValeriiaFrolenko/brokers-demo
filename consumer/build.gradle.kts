plugins {
    id("stand.java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

description = "consumer"

dependencies {
    implementation(project(":common"))
}
