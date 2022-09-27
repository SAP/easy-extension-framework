rootProject.name = "easybackoffice"

pluginManagement {
    repositories {
        gradlePluginPortal()
        maven {
            name = "cxBoosters"
            url = uri("https://common.repositories.cloud.sap/artifactory/deploy-releases-cx-boosters-maven/")
            credentials(PasswordCredentials::class)
        }
    }
}
