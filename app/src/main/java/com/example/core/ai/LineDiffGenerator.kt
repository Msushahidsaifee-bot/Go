package com.example.core.ai

enum class DiffLineType { UNCHANGED, ADDED, REMOVED }

data class DiffLine(
    val type: DiffLineType,
    val oldLineNumber: Int?,
    val newLineNumber: Int?,
    val text: String
)

data class DiffHunk(
    val id: String,
    val startOldLine: Int,
    val startNewLine: Int,
    val lines: List<DiffLine>,
    val accepted: Boolean = true
)

object LineDiffGenerator {

    fun computeDiff(original: String, proposed: String): List<DiffLine> {
        val a = if (original.isEmpty()) emptyList() else original.lines()
        val b = if (proposed.isEmpty()) emptyList() else proposed.lines()
        val n = a.size
        val m = b.size

        // Myers/LCS DP for reasonably sized source files
        if (n * m > 250_000) {
            return fallbackDiff(a, b)
        }

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) {
                    dp[i + 1][j + 1] + 1
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val result = mutableListOf<DiffLine>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            if (a[i] == b[j]) {
                result.add(DiffLine(DiffLineType.UNCHANGED, i + 1, j + 1, a[i]))
                i++
                j++
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                result.add(DiffLine(DiffLineType.REMOVED, i + 1, null, a[i]))
                i++
            } else {
                result.add(DiffLine(DiffLineType.ADDED, null, j + 1, b[j]))
                j++
            }
        }
        while (i < n) {
            result.add(DiffLine(DiffLineType.REMOVED, i + 1, null, a[i]))
            i++
        }
        while (j < m) {
            result.add(DiffLine(DiffLineType.ADDED, null, j + 1, b[j]))
            j++
        }
        return result
    }

    private fun fallbackDiff(a: List<String>, b: List<String>): List<DiffLine> {
        val out = mutableListOf<DiffLine>()
        a.forEachIndexed { idx, line -> out.add(DiffLine(DiffLineType.REMOVED, idx + 1, null, line)) }
        b.forEachIndexed { idx, line -> out.add(DiffLine(DiffLineType.ADDED, null, idx + 1, line)) }
        return out
    }

    fun groupIntoHunks(diffLines: List<DiffLine>): List<DiffHunk> {
        val hunks = mutableListOf<DiffHunk>()
        val current = mutableListOf<DiffLine>()
        var hunkIdx = 0

        fun flush() {
            if (current.any { it.type != DiffLineType.UNCHANGED }) {
                val first = current.first()
                hunks.add(
                    DiffHunk(
                        id = "hunk_${hunkIdx++}",
                        startOldLine = first.oldLineNumber ?: 1,
                        startNewLine = first.newLineNumber ?: 1,
                        lines = current.toList(),
                        accepted = true
                    )
                )
            }
            current.clear()
        }

        for (line in diffLines) {
            if (line.type == DiffLineType.UNCHANGED) {
                if (current.any { it.type != DiffLineType.UNCHANGED }) {
                    flush()
                }
            } else {
                current.add(line)
            }
        }
        flush()
        return hunks
    }

    /**
     * Reconstructs the final file text from [diffLines] using per-hunk acceptance choices.
     */
    fun applyHunkChoices(diffLines: List<DiffLine>, hunks: List<DiffHunk>): String {
        val hunkByLineIdentity = mutableMapOf<Int, Boolean>()
        hunks.forEach { hunk ->
            hunk.lines.forEach { dl ->
                val key = System.identityHashCode(dl)
                hunkByLineIdentity[key] = hunk.accepted
            }
        }
        val out = mutableListOf<String>()
        for (line in diffLines) {
            val accepted = hunkByLineIdentity[System.identityHashCode(line)] ?: true
            when (line.type) {
                DiffLineType.UNCHANGED -> out.add(line.text)
                DiffLineType.ADDED -> if (accepted) out.add(line.text)
                DiffLineType.REMOVED -> if (!accepted) out.add(line.text)
            }
        }
        return out.joinToString("\n")
    }
}
