import java.io.File

plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}

val shareEaseGradleHome =
    providers.gradleProperty("shareeaseGradleHome")
        .orElse("C:/AndroidProjects/.shareease-gradle")

allprojects {
    val buildFolderName =
        if (project.path == ":") {
            "root"
        } else {
            project.path.removePrefix(":").replace(':', '/')
        }

    // Keep Gradle's delete-heavy build output outside OneDrive to avoid file lock conflicts.
    layout.buildDirectory.set(File(shareEaseGradleHome.get(), "build/$buildFolderName"))
}
