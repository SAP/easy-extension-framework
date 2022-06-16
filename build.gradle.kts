plugins {
  id("sap.commerce.build") version("3.7.1")
}

import org.apache.tools.ant.taskdefs.condition.Os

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

  antTaskDependencies.set(listOf("bootstrapPlatform", "symlinkCustom"))
}

val customExtensions = listOf("easycore")
val localCustom = file("hybris/bin/custom")
val symlink = tasks.register("symlinkCustom") {
    mustRunAfter("bootstrapPlatform")
}

customExtensions.forEach {
    project.logger.debug("localCustom.resolve=" + localCustom.resolve("${it}"))
    if (!localCustom.resolve("${it}").exists()) {
        val singleLink = tasks.register<Exec>("symlink${it}") {
            val path = file(it).relativeTo(localCustom)
            project.logger.debug("path" + path)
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
