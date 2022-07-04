plugins {
  id("sap.commerce.build") version("3.7.1")
  id("pl.allegro.tech.build.axion-release") version("1.13.14")
  id("distribution")
  id("maven-publish")
}

import mpern.sap.commerce.build.tasks.HybrisAntTask

import pl.allegro.tech.build.axion.release.domain.TagNameSerializer
import pl.allegro.tech.build.axion.release.domain.properties.TagProperties
import pl.allegro.tech.build.axion.release.domain.scm.ScmPosition
import com.github.zafarkhaja.semver.Version

hybris {
  //SAP Commerce version to use
  version.value("2105.11")

  antTaskDependencies.set(listOf("bootstrapPlatform"))
}

// last SAP Commerce can be on any branch 
val LAST_COMMERCE_VERSION = "2105"

fun decorateVersion(version: String): String {
    return Version.valueOf(version).setBuildMetadata(hybris.version.get()).toString()
}

fun checkAndDecorateVersion(version: String, position: ScmPosition): String {
    val commerceVersion = mpern.sap.commerce.build.util.Version.parseVersion(hybris.version.get())
    val lastCommerceVersion = mpern.sap.commerce.build.util.Version.parseVersion(LAST_COMMERCE_VERSION)
    if (!commerceVersion.equalsIgnorePatch(lastCommerceVersion)) {
        if (commerceVersion.compareTo(lastCommerceVersion) > 0) {
            throw IllegalStateException(String.format("Current SAP Commerce version (%s) must be lower than LAST_COMMERCE_VERSION (%s)", commerceVersion, LAST_COMMERCE_VERSION))
        } 
        else if (!position.getBranch().endsWith(commerceVersion.toString())) {
            val commerceDepencyVersionWithoutPatch = commerceVersion.getDependencyVersion().substring(0, commerceVersion.getDependencyVersion().lastIndexOf("."))
            throw IllegalStateException(String.format("SAP Commerce version prior to %s must be defined in a dedicated branch suffixed by '%s', e.g. release/%s",LAST_COMMERCE_VERSION, commerceDepencyVersionWithoutPatch, commerceDepencyVersionWithoutPatch))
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
    hooks {
        pre {context -> logger.info("currentVersion=" + context.currentVersion) ; logger.info("position=" + context.position) }
    }
}

group = "com.sap.cx.boosters"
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

val customExtensions = listOf("easycore")

distributions {
    main {
        contents {
            from(".")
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

tasks.register<HybrisAntTask>("alltests") {
    args("alltests")
    antProperty("failbuildonerror", failBuildOnError?.toString() ?: "true")
    antProperty("testclasses.extensions", customExtensions.joinToString())
}

tasks.register<HybrisAntTask>("sonarcheck") {
    args("sonarcheck")
    antProperty("sonar.extensions", customExtensions.joinToString())
    antProperty("sonar.junit.reportPaths", "hybris/log/junit/")
}
