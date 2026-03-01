package de.mm20.launcher2.search

/**
 * FZF-inspired fuzzy string matching algorithm.
 *
 * Supports:
 * - Subsequence matching: all query chars must appear in order in the target
 * - Word boundary awareness: higher scores for matches at word starts
 * - Consecutive match bonuses: higher scores for adjacent character matches
 * - Prefix bonus: higher scores for matches at the start of the target
 *
 * Uses dynamic programming to find the optimal alignment. The DP table is
 * tiny (query.length x target.length, typically ~5x15) so this is very fast.
 */
object FuzzyScore {

    // Scoring constants
    private const val SCORE_MATCH = 16
    private const val SCORE_GAP_START = -3

    // Bonuses for match quality
    private const val BONUS_FIRST_CHAR = 16
    private const val BONUS_BOUNDARY = 12
    private const val BONUS_CAMEL = 8
    private const val BONUS_CONSECUTIVE = 8

    // Maximum single-position bonus (for normalization denominator)
    private const val MAX_BONUS = BONUS_FIRST_CHAR

    /**
     * Compute a fuzzy match score between [query] and [target].
     *
     * Both strings should be pre-normalized (lowercased, accent-stripped, etc.)
     * if case-insensitive matching is desired.
     *
     * @return a score in `[0, 1]`, where 1.0 is a perfect match and 0.0 means no match.
     */
    fun score(query: String, target: String): Float {
        if (query.isEmpty()) return 1f
        if (target.isEmpty()) return 0f
        if (query.length > target.length) return 0f
        if (query == target) return 1f

        val n = query.length
        val m = target.length

        // Quick check: is query a subsequence of target?
        if (!isSubsequence(query, target)) return 0f

        // Pre-compute the positional bonus for each index in the target
        val bonuses = IntArray(m) { j -> positionBonus(target, j) }

        // DP arrays.
        // We process one query char at a time (row by row), so we only need
        // two rows: the previous row and the current row.
        //
        // match[j]  = best score when query[i] is matched to target[j]
        // best[j]   = best score for matching query[0..i] to any subsequence
        //             of target[0..j] (i.e. max of match[0..j])

        var prevMatch = IntArray(m) { NEG_INF }
        var prevBest = IntArray(m) { NEG_INF }
        var curMatch = IntArray(m) { NEG_INF }
        var curBest = IntArray(m) { NEG_INF }

        // First query character (i = 0)
        for (j in 0 until m) {
            if (query[0] == target[j]) {
                curMatch[j] = SCORE_MATCH + bonuses[j]
            }
            curBest[j] = if (j == 0) curMatch[j] else maxOf(curBest[j - 1], curMatch[j])
        }

        if (n == 1) {
            val rawScore = curBest[m - 1]
            return if (rawScore <= 0) 0f else normalize(rawScore, n)
        }

        // Swap rows
        run {
            val t1 = prevMatch; prevMatch = curMatch; curMatch = t1
            val t2 = prevBest; prevBest = curBest; curBest = t2
        }

        // Remaining query characters (i = 1 .. n-1)
        for (i in 1 until n) {
            curMatch.fill(NEG_INF)
            curBest.fill(NEG_INF)

            for (j in i until m) { // j >= i: need at least i chars before this position
                if (query[i] != target[j]) {
                    curBest[j] = if (j > 0) curBest[j - 1] else NEG_INF
                    continue
                }

                var bestScore = NEG_INF

                // Option 1: Consecutive match (query[i-1] matched target[j-1])
                if (j > 0 && prevMatch[j - 1] > NEG_INF) {
                    bestScore = prevMatch[j - 1] + SCORE_MATCH + BONUS_CONSECUTIVE + bonuses[j]
                }

                // Option 2: Match after a gap (query[i-1] matched some target[k] where k < j-1)
                if (j > 0 && prevBest[j - 1] > NEG_INF) {
                    val gapScore = prevBest[j - 1] + SCORE_MATCH + bonuses[j] + SCORE_GAP_START
                    bestScore = maxOf(bestScore, gapScore)
                }

                curMatch[j] = bestScore
                curBest[j] = if (j > 0) maxOf(curBest[j - 1], curMatch[j]) else curMatch[j]
            }

            run {
                val s1 = prevMatch; prevMatch = curMatch; curMatch = s1
                val s2 = prevBest; prevBest = curBest; curBest = s2
            }
        }

        // The answer is the best score across all ending positions for the last query char
        val rawScore = prevBest[m - 1]
        return if (rawScore <= 0) 0f else normalize(rawScore, n)
    }

    /**
     * Normalize a raw score to [0, 1].
     *
     * The theoretical maximum is a perfect prefix match:
     *   first char:  SCORE_MATCH + BONUS_FIRST_CHAR
     *   remaining:   SCORE_MATCH + BONUS_CONSECUTIVE  (each)
     */
    private fun normalize(rawScore: Int, queryLength: Int): Float {
        val maxScore = (SCORE_MATCH + MAX_BONUS) +
                (queryLength - 1) * (SCORE_MATCH + BONUS_CONSECUTIVE)
        return (rawScore.toFloat() / maxScore.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Checks whether [query] is a subsequence of [target].
     */
    private fun isSubsequence(query: String, target: String): Boolean {
        var qi = 0
        for (ch in target) {
            if (qi < query.length && query[qi] == ch) qi++
        }
        return qi == query.length
    }

    /**
     * Computes the positional bonus for matching at index [j] in [target].
     */
    private fun positionBonus(target: String, j: Int): Int {
        if (j == 0) return BONUS_FIRST_CHAR

        val prev = target[j - 1]
        val cur = target[j]

        // Word boundary: after space, underscore, hyphen, dot, slash, etc.
        if (!prev.isLetterOrDigit()) return BONUS_BOUNDARY

        // camelCase boundary: lowercase followed by uppercase
        if (prev.isLowerCase() && cur.isUpperCase()) return BONUS_CAMEL

        return 0
    }

    private const val NEG_INF = Int.MIN_VALUE / 2
}
