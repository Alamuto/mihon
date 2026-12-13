plugins {
    alias(mihonx.plugins.android.library)
    alias(mihonx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "mihon.core.archive"
}

dependencies {
    lintChecks(projects.lintRules)

    implementation(libs.jsoup)
    implementation(libs.archive)
    implementation(libs.unifile)
}
