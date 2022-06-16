plugins {
    id("sap.commerce.build") version("3.7.1")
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

hybris {
    //SAP Commerce version to use
    version.value("2105.11")
}

