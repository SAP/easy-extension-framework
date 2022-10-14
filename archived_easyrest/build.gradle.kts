plugins {
    id("com.sap.cx.boosters.commerce-gradle-plugin") version ("0.1.2")
}

import mpern.sap.commerce.build.tasks.HybrisAntTask

group = "com.sap.cx.boosters"

cxBooster {
    commerceVersion.set("2105.11")
    commerceVersionRange.set("[1905,]")
    customExtensions.set(listOf("easyrest"))
    baseStandaloneJavaOptions.set("-Xmx2g -Djava.locale.providers=COMPAT,CLDR -Djavax.xml.transform.TransformerFactory=com.sun.org.apache.xalan.internal.xsltc.trax.TransformerFactoryImpl -Deasyrest.tests.embedded.server.enabled=true")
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

tasks.named<HybrisAntTask>("alltests") {
    antProperty("testclasses.packages", "com.sap.cx.boosters.easyrest.AllEasyRestTests,com.sap.cx.boosters.easyrest.service.impl.EasyRestServiceIntegrationTest")
}
