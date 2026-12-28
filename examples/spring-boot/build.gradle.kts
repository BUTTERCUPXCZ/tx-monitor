plugins {
    java
    id("org.springframework.boot") version "4.2.1"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.example"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

val agent: Configuration by configurations.creating

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    agent("io.opentelemetry.javaagent:opentelemetry-javaagent:2.34.0")
}

// The official OpenTelemetry agent watches the app; the code needs no changes.
tasks.bootRun {
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-javaagent:${agent.singleFile}") })
}
