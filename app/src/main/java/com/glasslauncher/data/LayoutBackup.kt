package com.glasslauncher.data

/**
 * The home screen as a small text file, so it can be moved to another phone or kept
 * as a backup.
 *
 * The format is plain text on purpose: it can be read and fixed by hand, and it does
 * not need a parser that a phone and a test do not share.
 */
object LayoutBackup {

    private const val HEADER = "glass-launcher-layout 1"

    /** What a backup file holds. */
    data class Backup(
        val pinnedKeys: List<String>,
        val folders: List<Folder>,
        val labels: Map<String, String>,
        val hiddenKeys: List<String>,
    )

    fun export(
        pinnedKeys: List<String>,
        folders: List<Folder>,
        labels: Map<String, String>,
        hiddenKeys: Set<String>,
    ): String {
        val lines = mutableListOf(HEADER)
        pinnedKeys.forEach { lines += "pin" + TAB + clean(it) }
        folders.forEach { folder ->
            val members = folder.memberKeys.joinToString(TAB) { clean(it) }
            lines += "folder" + TAB + clean(folder.id) + TAB + clean(folder.name) + TAB + members
        }
        labels.forEach { (pkg, label) ->
            lines += "label" + TAB + clean(pkg) + TAB + clean(label)
        }
        hiddenKeys.forEach { lines += "hidden" + TAB + clean(it) }
        return lines.joinToString("\n")
    }

    /** Reads a backup file. Returns null when the file is not a backup. */
    fun import(text: String): Backup? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty() || !lines.first().startsWith(HEADER)) return null
        val pinned = mutableListOf<String>()
        val hidden = mutableListOf<String>()
        val folders = mutableListOf<Folder>()
        val labels = mutableMapOf<String, String>()
        lines.drop(1).forEach { line ->
            val parts = line.split(TAB)
            when (parts.firstOrNull()) {
                "pin" -> parts.getOrNull(1)?.let { if (it.isNotEmpty()) pinned += it }
                "hidden" -> parts.getOrNull(1)?.let { if (it.isNotEmpty()) hidden += it }
                "label" -> {
                    val pkg = parts.getOrNull(1).orEmpty()
                    val label = parts.getOrNull(2).orEmpty()
                    if (pkg.isNotEmpty() && label.isNotEmpty()) labels[pkg] = label
                }
                "folder" -> {
                    val id = parts.getOrNull(1).orEmpty()
                    val name = parts.getOrNull(2).orEmpty()
                    if (id.isNotEmpty() && name.isNotEmpty()) {
                        folders += Folder(
                            id = id,
                            name = name,
                            memberKeys = parts.drop(3).filter { it.isNotEmpty() },
                        )
                    }
                }
            }
        }
        return Backup(pinned, folders, labels, hidden)
    }

    /** A tab or a line break in a name would break the file, so it is cleaned. */
    private fun clean(value: String): String =
        value.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()

    private const val TAB = "\t"
}
