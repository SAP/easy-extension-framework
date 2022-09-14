rootProject.name = "easybackoffice"

pluginManagement {
    repositories {
        gradlePluginPortal()
        maven {
            name = "cxBoosters"
            url = uri("https://cgi5u-ccv2inter1-maven.azurewebsites.net/repository/maven-public")
            credentials(PasswordCredentials::class)
        }
    }
}
