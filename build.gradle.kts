plugins {
    id("com.sap.cx.boosters.commerce-gradle-plugin") version ("0.1.0-SNAPSHOT")
    id("pl.allegro.tech.build.axion-release") version ("1.14.0")
}

// Booster group
group = "com.sap.cx.boosters"

cxBooster {
    commerceVersion.set("2105.11")
    commerceVersionRange.set("[1905,]")
    customExtensions.set(listOf("easycore"))
}

repositories {
    mavenCentral()
    maven {
        // https://wiki.wdf.sap.corp/wiki/x/NIstlg
        name = "sapRepository"
        url = uri("https://common.repositories.cloud.sap/artifactory/deploy-releases-cx-commerce-maven")
        credentials(PasswordCredentials::class)
    }
}

version = scmVersion.version
