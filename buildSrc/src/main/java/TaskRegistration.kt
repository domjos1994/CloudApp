import org.gradle.api.Project
import org.gradle.kotlin.dsl.register
import tasks.docker.DockerComposeDownTask
import tasks.docker.DockerComposeUpTask
import tasks.docker.DockerVerifyReady
import tasks.testing.JacocoCoverageTask
import java.io.File
import java.util.Properties

/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

fun Project.registerTasks() {


    val composeUp = tasks.register<DockerComposeUpTask>("composeUp") {
        val p = if(hasProperty("profile")) property("profile").toString() else "nextCloud32"
        profile.set(p)
    }
    val verifyReady = tasks.register<DockerVerifyReady>("verifyReady") {
        val p = if(hasProperty("profile")) property("profile").toString() else "nextCloud32"
        profile.set(p)
    }
    val composeDown = tasks.register<DockerComposeDownTask>("composeDown") {
        val p = if(hasProperty("profile")) property("profile").toString() else "nextCloud32"
        profile.set(p)
    }
    val jacoco = tasks.register<JacocoCoverageTask>("jacocoCoverage") {
        val p = if(hasProperty("profile")) property("profile").toString() else "nextCloud32"
        profile.set(p)
    }

    tasks.named(verifyReady.name) {
        mustRunAfter(composeUp.name)
    }

    tasks.named(composeDown.name) {
        mustRunAfter(verifyReady.name)
    }

    tasks.named(jacoco.name) {
        mustRunAfter("connectedDebugAndroidTest")
    }
}

fun Project.readProperties(): Properties {
    val properties = Properties()
    try {

        // load credentials from properties
        // username, password, n28-n30
        val file = File("${project.rootDir.absolutePath}/.env")
        val stream = file.inputStream()
        properties.load(stream)
        stream.close()
    } catch (_: Exception) {
        throw Exception("Properties-File '.env' doesn't exist in Project Core-Testing!")
    }
    return properties
}