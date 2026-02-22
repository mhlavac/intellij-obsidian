package com.github.mhlavac.obsidianbridge.services

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import java.io.File

/**
 * Service for detecting and working with Obsidian vaults.
 *
 * Delegates to PeriodicNotesConfigService for unified vault detection logic.
 * This ensures consistent behavior across all plugin components.
 */
@Service(Service.Level.PROJECT)
class ObsidianVaultService(private val project: Project) {

    private val configService: PeriodicNotesConfigService
        get() = project.service()

    /**
     * Detects if the current project contains any Obsidian vault
     * Uses unified detection logic that scans content roots recursively
     */
    fun detectVault(): Boolean {
        val hasVault = configService.hasAnyObsidianVault()
        if (hasVault) {
            thisLogger().info("Obsidian vault detected in project: ${project.name}")
        }
        return hasVault
    }

    /**
     * Returns true if the current project contains any Obsidian vault
     */
    fun isObsidianVault(): Boolean = configService.hasAnyObsidianVault()

    /**
     * Returns true if the given file is inside an Obsidian vault
     */
    fun isInObsidianVault(file: VirtualFile?): Boolean = configService.isInObsidianVault(file)

    /**
     * Get the vault info for a specific file
     */
    fun getVaultForFile(file: VirtualFile?): VaultInfo? = configService.findVaultForVirtualFile(file)

    /**
     * Get all detected vaults in the project
     */
    fun getAllVaults(): List<VaultInfo> = configService.getAllVaults()

    /**
     * Returns the .obsidian directory for the first detected vault
     * For backwards compatibility - prefer using getVaultForFile() for multi-vault support
     */
    fun getObsidianDir(): File? {
        return configService.getAllVaults().firstOrNull()?.let { vault ->
            vault.vaultPath.resolve(PeriodicNotesConfigService.OBSIDIAN_DIR).toFile()
        }
    }
}
