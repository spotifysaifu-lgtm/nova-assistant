pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set("fail")
    repositories {
        mavenCentral()
        google()
        maven { url = "https://maven.fabric.io/public" }
    }
}

rootProject.name = "nova-ai-v16"