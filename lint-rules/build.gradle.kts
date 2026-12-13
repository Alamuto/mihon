import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    alias(mihonx.plugins.spotless)
}

// Lint versions follow the Android Gradle plugin version, 23 major versions ahead
val agpVersion = libs.versions.android.gradle.get()
val lintMajorVersion = agpVersion.substringBefore('.').toInt() + 23
val lintVersion = "$lintMajorVersion.${agpVersion.substringAfter('.')}"

java {
    sourceCompatibility = JavaVersion.toVersion(mihonx.versions.java.get())
    targetCompatibility = JavaVersion.toVersion(mihonx.versions.java.get())
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.fromTarget(mihonx.versions.java.get()))
    }
}

dependencies {
    compileOnly("com.android.tools.lint:lint-api:$lintVersion")

    testImplementation("com.android.tools.lint:lint-api:$lintVersion")
    testImplementation("com.android.tools.lint:lint-tests:$lintVersion")
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    // The lint test framework is built on JUnit 4
    useJUnit()
}
