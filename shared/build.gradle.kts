plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
}

kotlin {
    // AGP 9 KMP integration: the android target is configured here,
    // via the com.android.kotlin.multiplatform.library plugin.
    androidLibrary {
        namespace = "at.clavierhaus.claviertuner.shared"
        compileSdk = 37
        minSdk = 26

        withHostTestBuilder {}
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// LawWallsTest reads the screens' source from disk (ui/ and androidApp/) to count what scrolls and what cuts text; the
// two folders are named here as the test task's inputs, so that a change to a screen alone runs the check again instead
// of Gradle taking the last green result from its cache (30 Nov 2026: a new scroll in ui/Credits.kt was caught only
// because the same push also changed this module's string table). The same folders stand under core/ in Pro and Plus.
tasks.withType<Test>().configureEach {
    inputs.dir(layout.projectDirectory.dir("../ui/src"))
        .withPropertyName("lawWallsScreens").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(layout.projectDirectory.dir("../androidApp/src/main"))
        .withPropertyName("lawWallsApp").withPathSensitivity(PathSensitivity.RELATIVE)
}
