/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package tasks.docker

import org.gradle.api.provider.Property
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Input
import java.io.File

abstract class DockerComposeUpTask : Exec() {

    @get:Input
    abstract val profile: Property<String>

    init {
        group = "Docker"
        description = "Starts docker-compose with a specific profile."

        // set default value
        profile.convention("nextcloud28")
    }

    override fun exec() {
        workingDir = File("${project.rootDir.path}/Data/Docker")

        val selectedProfile = profile.get()

        commandLine("docker", "compose", "--profile", selectedProfile, "up", "-d")

        println("Working-Directory is ${workingDir.path}")
        println("Executing: docker compose --profile $selectedProfile up -d")

        super.exec()
    }
}