package com.github.mhlavac.intellijobsidian.startup

import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.github.mhlavac.intellijobsidian.services.ObsidianVaultService

class MyProjectActivity : ProjectActivity {

    override suspend fun execute(project: Project) {
        // Eagerly instantiate the vault service so its init{} runs on project open.
        // No need to call detectVault() again — init{} already does it.
        project.service<ObsidianVaultService>()
    }
}
