plugins {
    id("stand.java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

description = "producer"

dependencies {
    implementation(project(":common"))
}
