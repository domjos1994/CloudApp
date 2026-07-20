/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package tasks.docker

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.internal.extensions.core.serviceOf
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream

abstract class DockerVerifyReady : DefaultTask() {

    @get:Input
    abstract val profile: Property<String>

    init {
        group = "Docker"
        description = "Verify container is ready."

        // set default value
        profile.convention("nextcloud28")

        dependsOn("composeUp")
    }

    @TaskAction
    fun exec() {
        val fileName = "/var/www/html/init_finished.txt"
        val timeoutMinutes = 5
        val endTime = System.currentTimeMillis() + (timeoutMinutes * 60 * 1000)

        val serviceName = profile.get()

        println("Check for ${serviceName}...")
        val execOps = project.serviceOf<ExecOperations>()

        var isReady = false
        println("Wait for $serviceName...")

        while (!isReady && System.currentTimeMillis() < endTime) {
            val outputStream = ByteArrayOutputStream()
            val result = execOps.exec {
                commandLine("docker", "exec", serviceName, "ls", fileName)
                isIgnoreExitValue = true
                standardOutput = outputStream
                errorOutput = ByteArrayOutputStream()
            }

            if (result.exitValue == 0) {
                isReady = true
                println("[OK] $serviceName is ready!")
            } else {
                print(".")
                Thread.sleep(5000)
            }
        }

        if (!isReady) {
            throw GradleException("Timeout: Service $serviceName $fileName .")
        }
    }
}