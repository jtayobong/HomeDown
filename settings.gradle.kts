pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
// SESL (Samsung) libraries are published to GitHub Packages, which requires a token
// even for public packages (scope: read:packages). Never commit credentials:
//   local: gpr.user / gpr.key in ~/.gradle/gradle.properties
//   CI:    GITHUB_ACTOR / GITHUB_TOKEN environment variables
val gprUser: String? = providers.gradleProperty("gpr.user")
    .orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
val gprKey: String? = providers.gradleProperty("gpr.key")
    .orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
if (gprUser == null || gprKey == null) {
    logger.warn(
        "HomeDown: GitHub Packages credentials missing. Set gpr.user and gpr.key in " +
            "~/.gradle/gradle.properties (token scope read:packages) or SESL dependencies will fail to resolve."
    )
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Each GitHub Packages repo serves only its own groups, so lookups (and the token) go
        // nowhere else, and SESL artifacts are never requested from google()/mavenCentral().
        mapOf(
            "sesl-androidx" to "sesl\\.androidx\\..*",
            "sesl-material-components-android" to "sesl\\.com\\.google\\.android\\.material",
            "oneui-design" to "io\\.github\\.tribalfs",
        ).forEach { (repo, groupRegex) ->
            exclusiveContent {
                forRepository {
                    maven {
                        name = repo
                        url = uri("https://maven.pkg.github.com/tribalfs/$repo")
                        credentials {
                            username = gprUser
                            password = gprKey
                        }
                    }
                }
                filter { includeGroupByRegex(groupRegex) }
            }
        }
    }
}

rootProject.name = "HomeDown"
include(":app")
