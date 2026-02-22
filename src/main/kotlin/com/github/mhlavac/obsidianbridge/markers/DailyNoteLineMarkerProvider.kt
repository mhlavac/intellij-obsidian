package com.github.mhlavac.obsidianbridge.markers

import com.github.mhlavac.obsidianbridge.services.PeriodicNotesConfigService
import com.github.mhlavac.obsidianbridge.services.PeriodType
import com.intellij.codeInsight.daemon.LineMarkerInfo
import com.intellij.codeInsight.daemon.LineMarkerProvider
import com.intellij.icons.AllIcons
import com.intellij.openapi.components.service
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.psi.PsiElement
import java.time.format.DateTimeParseException
import java.time.LocalDate

/**
 * Provides gutter icons for date strings that have corresponding Daily Notes.
 *
 * Uses the two-pass pattern: getLineMarkerInfo() returns null (fast, runs on EDT),
 * collectSlowLineMarkers() does VFS I/O in a background thread with vault lookup
 * done once per file batch instead of per element.
 *
 * Multi-vault aware: Uses the vault context from the current file.
 */
class DailyNoteLineMarkerProvider : LineMarkerProvider {

    companion object {
        private val DATE_PATTERN = Regex("""\b(\d{4}-\d{2}-\d{2})\b""")
    }

    override fun getLineMarkerInfo(element: PsiElement): LineMarkerInfo<*>? {
        // All work is done in collectSlowLineMarkers to avoid VFS I/O on the EDT
        return null
    }

    override fun collectSlowLineMarkers(
        elements: MutableList<out PsiElement>,
        result: MutableCollection<in LineMarkerInfo<*>>
    ) {
        if (elements.isEmpty()) return

        val project = elements[0].project

        // Vault lookup once per batch (not per element)
        val configService = project.service<PeriodicNotesConfigService>()
        if (!configService.isPeriodicNotesAvailable() || !configService.isPeriodEnabled(PeriodType.DAILY)) {
            return
        }

        val currentFile = elements[0].containingFile?.virtualFile
        val vault = configService.findVaultForVirtualFile(currentFile)
            ?: configService.getAllVaults().firstOrNull()
            ?: return

        val dailyConfig = vault.config.daily ?: return
        if (!dailyConfig.enabled) return

        val dailyFolder = vault.vaultPath.resolve(dailyConfig.folder)

        for (element in elements) {
            // Only process leaf elements
            if (element.firstChild != null) continue

            val text = element.text ?: continue
            val matchResult = DATE_PATTERN.find(text) ?: continue
            val dateString = matchResult.groupValues[1]

            if (!isValidDate(dateString)) continue

            val dailyNotePath = dailyFolder.resolve("$dateString.md")
            val dailyNoteFile = VirtualFileManager.getInstance().findFileByNioPath(dailyNotePath) ?: continue
            if (!dailyNoteFile.exists()) continue

            result.add(
                LineMarkerInfo(
                    element,
                    element.textRange,
                    AllIcons.Actions.ListChanges,
                    { "Open Daily Note for $dateString" },
                    { _, _ ->
                        FileEditorManager.getInstance(project).openFile(dailyNoteFile, true)
                    },
                    GutterIconRenderer.Alignment.RIGHT,
                    { "Daily Note: $dateString" }
                )
            )
        }
    }

    private fun isValidDate(dateString: String): Boolean {
        return try {
            LocalDate.parse(dateString)
            true
        } catch (e: DateTimeParseException) {
            false
        }
    }
}
