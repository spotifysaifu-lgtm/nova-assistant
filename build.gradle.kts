/* Root build.gradle.kts - minimal, plugins defined in module-level files */
dependencyResolutionManagement {
    repositoriesMode.set("fail")
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "nova-ai-v16"