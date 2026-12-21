// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.metadata

object TitleCleaner {

    private val parenRegex = Regex("\\s*\\([^)]*\\)")
    private val bracketRegex = Regex("\\s*\\[[^]]*]")
    private val multiSpaceRegex = Regex("\\s{2,}")

    private val knownRegions = listOf(
        "USA", "Europe", "Japan", "World", "Korea", "Asia", "France", "Germany", "Spain", "Italy", "Brazil", "Australia",
    )

    fun cleanTitle(fileName: String): String {
        val leaf = fileName.substringAfterLast('/').substringAfterLast('\\')
        val withoutExt = leaf.substringBeforeLast('.')
        val stripped = withoutExt
            .replace(parenRegex, "")
            .replace(bracketRegex, "")
            .replace('_', ' ')
            .replace(multiSpaceRegex, " ")
            .trim()
        return stripped.ifBlank { withoutExt }
    }

    fun extractRegion(name: String): String? {
        val matches = parenRegex.findAll(name).map { it.value.trim().removeSurrounding("(", ")") }
        for (tag in matches) {
            for (region in knownRegions) {
                if (tag.contains(region, ignoreCase = true)) {
                    return region
                }
            }
        }
        return null
    }
}
