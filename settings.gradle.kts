rootProject.name = "easy-extensibility-framework"

pluginManagement {
    repositories {
        gradlePluginPortal()
        maven {
            name = "cxBoosters"
            url = uri("https://common.repositories.cloud.sap/artifactory/deploy-cx-boosters-maven/")
            credentials(PasswordCredentials::class)
        }
    }
}
