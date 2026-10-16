/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package tasks.testing

import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.testing.jacoco.tasks.JacocoReport
import java.io.File

abstract class JacocoCoverageTask : JacocoReport() {

    @get:Input
    abstract val profile: Property<String>

    private var buildDir: String

    init {
        group = "reporting"
        description = "Create a Jacoco coverage report by profile."
        buildDir = project.layout.buildDirectory.asFile.get().path

        // set default value
        profile.convention("nextcloud28")

        dependsOn("connectedDebugAndroidTest")

        val projectName = project.name
        val path = projectName.replace("-", "/").lowercase().trim()

        // Kotlin compiled classes
        val exclusions = listOf(
            "**/DB_*", "**/*Companion*", "**/BuildConfig*", "**/di/**", "**/migrations/**",
            "**/*_Impl$*Adapter*", "**/*_Impl$*", "**/*Companion*", "**/BuildConfig*",
            $$"**/*$Function*", "**/*$*Function*.class", "**/model**", $$"**/*$*$*.class"
        )
        val inclusions = listOf("de/domjos/cloudapp2/$path/**")

        val kotlinClasses = project.fileTree("${buildDir}/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes") {
            include(inclusions)
            exclude(exclusions)
        }

        // Java compiled classes
        val javaClasses = project.fileTree("${buildDir}/intermediates/javac/debug/compileDebugJavaWithJavac/classes") {
            include(inclusions)
            exclude(exclusions)
        }

        classDirectories.setFrom(project.files(kotlinClasses, javaClasses))
        sourceDirectories.setFrom(project.files("src/main/java", "src/main/kotlin"))

        executionData.setFrom(
            project.fileTree(buildDir) {
                include("outputs/code_coverage/debugAndroidTest/connected/**/*.ec")
                include("outputs/unit_test_code_coverage/debugUnitTest/*.exec")
            }
        )

        reports {
            html.required.set(true)
            xml.required.set(true)
            html.outputLocation.set(File("${project.projectDir}/../Data/Reports/$path/Html"))
            xml.outputLocation.set(File("${project.projectDir}/../Data/Reports/$path/Xml"))
        }
    }
}