plugins {
    id("stand.java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

description = "rabbit-producer"

dependencies {
    implementation(project(":rabbit-config"))
}
