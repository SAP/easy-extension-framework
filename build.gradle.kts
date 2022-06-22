plugins {
  id("sap.commerce.build") version("3.7.1")
  id("distribution")
}

import org.apache.tools.ant.taskdefs.condition.Os
import mpern.sap.commerce.build.tasks.HybrisAntTask

group = "com.sap.cx.boosters"
version="0.0.1-SNAPSHOT"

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
            from(".")
            exclude(".cicd")
            exclude(".gradle")
            exclude("build")
            exclude("gradle")
            exclude("gradlew")
            exclude("gradlew.bat")
            exclude("hybris")
            exclude("*.gradle.kts")
            exclude("*.log")
        }
    }
}

hybris {
  //SAP Commerce version to use
  version.value("2105.11")

  antTaskDependencies.set(listOf("bootstrapPlatform", "symlinkCustom"))
}

val customExtensions = listOf("easycore")
val localCustom = file("hybris/bin/custom")
val symlink = tasks.register("symlinkCustom") {
    mustRunAfter("bootstrapPlatform")
}

customExtensions.forEach {
    if (!localCustom.resolve("${it}").exists()) {
        val singleLink = tasks.register<Exec>("symlink${it}") {
            val path = file(it).relativeTo(localCustom)
            if (Os.isFamily(Os.FAMILY_UNIX)) {
                commandLine("sh", "-c", "ln -sfn ${path} ${it}")
            } else {
                // https://blogs.windows.com/windowsdeveloper/2016/12/02/symlinks-windows-10/
                val windowsPath = path.toString().replace("[/]".toRegex(), "\\")
                commandLine("cmd", "/c", """mklink /h "${it}" "${windowsPath}" """)
            }
            workingDir(localCustom)
        }
        symlink.configure {
            dependsOn(singleLink)
        }
    }
}

tasks.register<HybrisAntTask>("alltests") {
    args("alltests")
    antProperty("testclasses.extensions", customExtensions.joinToString())
}

tasks.register<HybrisAntTask>("sonarcheck") {
    args("sonarcheck")
    antProperty("sonar.extensions", customExtensions.joinToString())
    antProperty("sonar.projectName", project.name.toString())
    antProperty("sonar.projectVersion", project.version.toString())
    antProperty("sonar.junit.reportPaths", "hybris/log/junit/")
}
