package com.github.mhlavac.intellijobsidian.services

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.*
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import com.intellij.psi.search.FilenameIndex
import com.intellij.psi.search.GlobalSearchScope
import java.util.concurrent.ConcurrentHashMap

/**
 * Project-level cache for markdown file lookups.
 *
 * Eliminates the need for recursive VFS scans in annotators, references, and
 * completion by maintaining an in-memory index of markdown files that is
 * invalidated on VFS changes.
 */
@Service(Service.Level.PROJECT)
class MarkdownFileIndexService(private val project: Project) : Disposable {

    /**
     * Cache of all markdown files, keyed by filename (e.g. "MyNote.md").
     * Null means the cache needs to be rebuilt.
     */
    @Volatile
    private var filesByName: Map<String, List<VirtualFile>>? = null

    /**
     * Cache of all markdown files as a flat list.
     * Null means the cache needs to be rebuilt.
     */
    @Volatile
    private var allFiles: List<VirtualFile>? = null

    init {
        // Listen for file system changes to invalidate the cache
        VirtualFileManager.getInstance().addVirtualFileListener(object : VirtualFileListener {
            override fun fileCreated(event: VirtualFileEvent) {
                if (isRelevantChange(event.file)) invalidate()
            }

            override fun fileDeleted(event: VirtualFileEvent) {
                if (isRelevantChange(event.file)) invalidate()
            }

            override fun fileMoved(event: VirtualFileMoveEvent) {
                if (isRelevantChange(event.file)) invalidate()
            }

            override fun propertyChanged(event: VirtualFilePropertyEvent) {
                // Catches renames
                if (event.propertyName == VirtualFile.PROP_NAME && isRelevantChange(event.file)) {
                    invalidate()
                }
            }
        }, this)
    }

    private fun isRelevantChange(file: VirtualFile): Boolean {
        return file.extension == "md" || file.isDirectory
    }

    fun invalidate() {
        filesByName = null
        allFiles = null
    }

    /**
     * Get all markdown files in the project. Results are cached until a VFS change occurs.
     */
    fun getAllMarkdownFiles(): List<VirtualFile> {
        allFiles?.let { return it }

        val baseDir = project.baseDir ?: return emptyList()
        val files = mutableListOf<VirtualFile>()
        collectMarkdownFiles(baseDir, files)
        allFiles = files
        return files
    }

    /**
     * Get all markdown files under a specific directory. Not cached (scoped queries).
     */
    fun getMarkdownFilesInDirectory(root: VirtualFile): List<VirtualFile> {
        val files = mutableListOf<VirtualFile>()
        collectMarkdownFiles(root, files)
        return files
    }

    /**
     * Find the best matching PsiFile for an Obsidian link.
     *
     * Uses FilenameIndex first (fast), then falls back to the cached file list
     * instead of doing a recursive VFS scan.
     */
    fun findBestMatch(linkText: String, vaultRoot: VirtualFile? = null): PsiFile? {
        val cleanLink = linkText.substringBefore("|").trim()
        if (cleanLink.isEmpty()) return null

        val filename = cleanLink.substringAfterLast("/")
        val filenameWithExt = if (filename.endsWith(".md")) filename else "$filename.md"

        // Try FilenameIndex first — fast for normal filenames
        var potentialFiles: Array<out PsiFile> = FilenameIndex.getFilesByName(
            project,
            filenameWithExt,
            GlobalSearchScope.projectScope(project)
        )

        // Fallback to cached list (handles special chars like @ and emoji)
        if (potentialFiles.isEmpty()) {
            val searchFiles = if (vaultRoot != null) {
                getMarkdownFilesInDirectory(vaultRoot)
            } else {
                getAllMarkdownFiles()
            }

            val psiManager = PsiManager.getInstance(project)
            potentialFiles = searchFiles.mapNotNull { virtualFile ->
                if (virtualFile.name == filenameWithExt) {
                    psiManager.findFile(virtualFile)
                } else {
                    null
                }
            }.toTypedArray()
        }

        if (potentialFiles.isEmpty()) return null

        return potentialFiles.sortedWith(compareBy(
            { psiFile -> !matchesPath(psiFile.virtualFile, cleanLink) },
            { psiFile -> psiFile.virtualFile.path.length }
        )).firstOrNull()
    }

    private fun matchesPath(file: VirtualFile, linkPath: String): Boolean {
        val normalizedLinkPath = linkPath.replace('\\', '/')
        val expectedSuffix = if (normalizedLinkPath.endsWith(".md")) {
            normalizedLinkPath
        } else {
            "$normalizedLinkPath.md"
        }
        return file.path.replace('\\', '/').endsWith(expectedSuffix)
    }

    private fun collectMarkdownFiles(dir: VirtualFile, result: MutableList<VirtualFile>) {
        dir.children?.forEach { child ->
            if (child.isDirectory) {
                collectMarkdownFiles(child, result)
            } else if (child.extension == "md") {
                result.add(child)
            }
        }
    }

    override fun dispose() {
        // VFS listener is auto-removed via the Disposable parent
    }
}
