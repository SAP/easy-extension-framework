plugins {
  id("sap.commerce.build") version("3.7.1")
  id("pl.allegro.tech.build.axion-release") version("1.13.14")
  id("distribution")
  id("maven-publish")
  id("jacoco")
}

import mpern.sap.commerce.build.tasks.HybrisAntTask
import mpern.sap.commerce.build.util.Version as HybrisVersion

import pl.allegro.tech.build.axion.release.domain.TagNameSerializer
import pl.allegro.tech.build.axion.release.domain.properties.TagProperties
import pl.allegro.tech.build.axion.release.domain.scm.ScmPosition
import com.github.zafarkhaja.semver.Version

// Booster group
group = "com.sap.cx.boosters"
//SAP Commerce version
val commerceVersion = "2105.11"
// last SAP Commerce version known by booster
val LAST_COMMERCE_VERSION = "2105"
// list of boostersExtensions
val customExtensions = listOf("easycore")

hybris {
  version.value(commerceVersion)

  antTaskDependencies.set(listOf("bootstrapPlatform"))
}

fun decorateVersion(version: String): String {
    val commerceVersion = HybrisVersion.parseVersion(hybris.version.get())
    val commerceVersionWithoutPatch = commerceVersion.getDependencyVersion().substring(0, commerceVersion.getDependencyVersion().lastIndexOf("."))
    return Version.valueOf(version).setBuildMetadata(commerceVersionWithoutPatch).toString()
}

fun checkAndDecorateVersion(version: String, position: ScmPosition): String {
    val commerceVersion = HybrisVersion.parseVersion(hybris.version.get())
    val lastCommerceVersion = HybrisVersion.parseVersion(LAST_COMMERCE_VERSION)
    if (!commerceVersion.equalsIgnorePatch(lastCommerceVersion)) {
        val commerceVersionWithoutPatch = commerceVersion.getDependencyVersion().substring(0, commerceVersion.getDependencyVersion().lastIndexOf("."))
        val branchPrefix = String.format("commerce/%s", commerceVersionWithoutPatch)
        if (commerceVersion.compareTo(lastCommerceVersion) > 0) {
            throw IllegalStateException(String.format("Current SAP Commerce version (%s) must be lower than LAST_COMMERCE_VERSION (%s).", commerceVersion, LAST_COMMERCE_VERSION))
        } 
        else if (!position.getBranch().startsWith(branchPrefix)) {
            throw IllegalStateException(String.format("SAP Commerce version prior to %s must be defined in a dedicated branch prefixed by '%2s', e.g. %2s, %2s/release/1.0.x.",LAST_COMMERCE_VERSION, branchPrefix))
        }
    }
    return decorateVersion(version)
}

scmVersion {
    tag {
        versionCreator { version, position -> checkAndDecorateVersion(version, position) }
        initialVersion = TagProperties.InitialVersionSupplier({ _, _ -> decorateVersion("0.1.0") })
        serialize = TagProperties.Serializer({ tagProperties, version -> TagNameSerializer.DEFAULT.serializer.apply(tagProperties, decorateVersion(version)) })
    }
}

version = scmVersion.version

repositories {
  mavenCentral()
      maven {
          // https://wiki.wdf.sap.corp/wiki/x/NIstlg
          name = "sapRepository"
          url = uri("https://common.repositories.cloud.sap/artifactory/deploy-releases-cx-commerce-maven")
          credentials(PasswordCredentials::class)
      }
}

distributions {
    main {
        contents {
            from("${projectDir}")
            customExtensions.forEach {
                include(it + "/**")
            }
            exclude("**/classes") 
            exclude("**/gensrc")
            exclude("**/lib")
            exclude("**/hmc.xsd")
            exclude("**/build.xml")
            exclude("**/beans.xsd") 
            exclude("**/items.xsd") 
            exclude("**/extensioninfo.xsd")
            exclude("**/*platformhome.properties")
            exclude("**/*hmc.jar")
            exclude("**/*_bof.jar") 
            exclude("**/*-testclasses.xml") 
            exclude("**/*-webtestclasses.xml") 
            exclude("**/*-hmctestclasses.xml") 
            exclude("**/*-hactestclasses.xml")
        }
    }
}

publishing {
    publications {
        create<MavenPublication>("extensions") {
            artifact(tasks.distZip.get())
        }
    }
    repositories {
        maven {
            name= "cxBoosters"
            credentials(PasswordCredentials::class)
            val releasesRepoUrl = uri("https://cgi5u-ccv2inter1-maven.azurewebsites.net/repository/maven-releases")
            val snapshotsRepoUrl = uri("https://cgi5u-ccv2inter1-maven.azurewebsites.net/repository/maven-snapshots/")
            url = uri(if (version.toString().endsWith("SNAPSHOT")) snapshotsRepoUrl else releasesRepoUrl)
        }
    }
}

val failBuildOnError: String? by project

val jacoco by configurations.creating

dependencies {
    jacoco("org.jacoco:org.jacoco.agent:0.8.8:runtime")
}

tasks.register<HybrisAntTask>("alltests") {
    args("alltests")
    antProperty("failbuildonerror", failBuildOnError?.toString() ?: "true")
    antProperty("testclasses.extensions", customExtensions.joinToString())
    antProperty("standalone.javaoptions", "-Xmx2g -Djava.locale.providers=COMPAT,CLDR -Djavax.xml.transform.TransformerFactory=com.sun.org.apache.xalan.internal.xsltc.trax.TransformerFactoryImpl -javaagent:${jacoco.asPath}=destfile=${buildDir}/jacoco/alltests.exec,append=false")
    finalizedBy(tasks.named("jacocoAllTestsReport"))
}

tasks.register<JacocoReport>("jacocoAllTestsReport") {
    executionData("${buildDir}/jacoco/alltests.exec")
    sourceDirectories.from(customExtensions.flatMap { listOf("${projectDir}/${it}/src", "${projectDir}/${it}/hac/src", "${projectDir}/${it}/web/src", "${projectDir}/${it}/backoffice/src") })
    classDirectories.from(customExtensions.flatMap { listOf("${projectDir}/${it}/classes", "${projectDir}/${it}/hac/classes", "${projectDir}/${it}/web/classes", "${projectDir}/${it}/backoffice/classes") })
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.register<HybrisAntTask>("sonarcheck") {
    args("sonarcheck")
    antProperty("sonar.projectVersion", version.toString())
    antProperty("sonar.extensions", customExtensions.joinToString())
    antProperty("sonar.junit.reportPaths", "hybris/log/junit/")
    antProperty("sonar.coverage.jacoco.xmlReportPaths", "${buildDir}/reports/jacoco/jacocoAllTestsReport/jacocoAllTestsReport.xml")
}
