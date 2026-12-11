package com.example.util

import com.example.data.model.DraftGrade
import com.example.data.model.LegalCase
import com.example.data.model.StyleDoc
import java.util.Locale

enum class LegalSearchScope {
    ALL,
    CASSATION,
    LAW,
}

data class LegalReferenceMatch(
    val id: String,
    val title: String,
    val subtitle: String,
    val fullContent: String,
    val excerptBefore: String,
    val excerptHighlight: String,
    val excerptAfter: String,
    val caseId: String? = null,
)

object AmharicNormalizer {
    private val EQUIV_GROUPS: List<List<Char>> = listOf(
        // ሀ / ሐ / ኀ series
        listOf('ሀ', 'ሐ', 'ኀ'),
        listOf('ሁ', 'ሑ', 'ኁ'),
        listOf('ሂ', 'ሒ', 'ኂ'),
        listOf('ሃ', 'ሓ', 'ኃ'),
        listOf('ሄ', 'ሔ', 'ኄ'),
        listOf('ህ', 'ሕ', 'ኅ'),
        listOf('ሆ', 'ሇ', 'ኆ'),
        // ሰ / ሠ series
        listOf('ሰ', 'ሠ'),
        listOf('ሱ', 'ሡ'),
        listOf('ሲ', 'ሢ'),
        listOf('ሳ', 'ሣ'),
        listOf('ሴ', 'ሤ'),
        listOf('ስ', 'ሥ'),
        listOf('ሶ', 'ሦ'),
        // አ / ዐ series
        listOf('አ', 'ዐ'),
        listOf('ኡ', 'ዑ'),
        listOf('ኢ', 'ዒ'),
        listOf('ኣ', 'ዓ'),
        listOf('ኤ', 'ዔ'),
        listOf('እ', 'ዕ'),
        listOf('ኦ', 'ዖ'),
        // ጸ / ፀ series (plus ጰ variants from legal normalization rules)
        listOf('ጸ', 'ፀ'),
        listOf('ጹ', 'ፁ', 'ጱ'),
        listOf('ጺ', 'ፂ', 'ጲ'),
        listOf('ጻ', 'ፃ', 'ጰ'),
        listOf('ጼ', 'ፄ'),
        listOf('ጽ', 'ፅ', 'ጵ'),
        listOf('ጾ', 'ፆ', 'ጶ'),
    )

    private val CHAR_NORMALIZER: Map<Char, Char> = buildMap {
        EQUIV_GROUPS.forEach { group ->
            val base = group.first()
            group.forEach { ch -> put(ch, base) }
        }
    }

    fun normalizeAmharic(text: String): String {
        if (text.isBlank()) return ""
        val sb = StringBuilder(text.length)
        var lastWasSpace = true
        for (rawChar in text.lowercase(Locale.ROOT)) {
            if (rawChar.isWhitespace()) {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(CHAR_NORMALIZER[rawChar] ?: rawChar)
                lastWasSpace = false
            }
        }
        if (sb.isNotEmpty() && sb.last() == ' ') {
            sb.deleteCharAt(sb.lastIndex)
        }
        return sb.toString()
    }

    fun searchInReferenceDocs(
        docs: List<StyleDoc>,
        cases: List<LegalCase>,
        query: String,
    ): List<LegalReferenceMatch> {
        val normQuery = normalizeAmharic(query)
        val tokens = normQuery.split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        val matches = mutableListOf<LegalReferenceMatch>()

        for (doc in docs) {
            if (doc.content.isBlank()) continue
            val combinedText = "${doc.name}\n${doc.caseType}\n${doc.content}"
            val normCombined = normalizeAmharic(combinedText)
            if (tokens.all { normCombined.contains(it) }) {
                val (before, highlight, after) = extractContextualExcerpt(
                    sourceText = doc.content,
                    tokens = tokens,
                )
                matches.add(
                    LegalReferenceMatch(
                        id = "doc_${doc.id}",
                        title = doc.name,
                        subtitle = doc.caseType,
                        fullContent = doc.content,
                        excerptBefore = before,
                        excerptHighlight = highlight,
                        excerptAfter = after,
                    )
                )
            }
        }

        for (c in cases) {
            val isReferenceCase = c.archived || c.draftGradeEnum() == DraftGrade.EXCELLENT
            val body = c.draft.ifBlank { c.summary }
            if (!isReferenceCase || body.isBlank()) continue

            val combinedText = "${c.title}\n${c.category}\n$body"
            val normCombined = normalizeAmharic(combinedText)
            if (tokens.all { normCombined.contains(it) }) {
                val (before, highlight, after) = extractContextualExcerpt(
                    sourceText = body,
                    tokens = tokens,
                )
                matches.add(
                    LegalReferenceMatch(
                        id = "case_${c.id}",
                        title = c.title,
                        subtitle = c.category,
                        fullContent = body,
                        excerptBefore = before,
                        excerptHighlight = highlight,
                        excerptAfter = after,
                        caseId = c.id,
                    )
                )
            }
        }

        return matches
    }

    private fun extractContextualExcerpt(
        sourceText: String,
        tokens: List<String>,
    ): Triple<String, String, String> {
        // Build normalized string alongside an index mapping back to sourceText offsets
        val normChars = StringBuilder(sourceText.length)
        val origStartIndices = ArrayList<Int>(sourceText.length)
        var lastWasSpace = true
        for (i in sourceText.indices) {
            val ch = sourceText[i].lowercaseChar()
            if (ch.isWhitespace()) {
                if (!lastWasSpace) {
                    normChars.append(' ')
                    origStartIndices.add(i)
                    lastWasSpace = true
                }
            } else {
                normChars.append(CHAR_NORMALIZER[ch] ?: ch)
                origStartIndices.add(i)
                lastWasSpace = false
            }
        }
        val normStr = normChars.toString().trimEnd()

        var matchNormIndex = -1
        var matchedTokenLength = 0
        for (token in tokens) {
            val idx = normStr.indexOf(token)
            if (idx >= 0) {
                matchNormIndex = idx
                matchedTokenLength = token.length
                break
            }
        }

        if (matchNormIndex < 0 || origStartIndices.isEmpty()) {
            val snippet = sourceText.trim().take(180)
            val suffix = if (sourceText.length > 180) "..." else ""
            return Triple("", "", "$snippet$suffix")
        }

        val matchStartOrig = origStartIndices[matchNormIndex]
        val endNormIdx = (matchNormIndex + matchedTokenLength - 1).coerceIn(0, origStartIndices.lastIndex)
        val matchEndOrig = (origStartIndices[endNormIdx] + 1).coerceAtMost(sourceText.length)

        val windowStart = (matchStartOrig - 60).coerceAtLeast(0)
        val windowEnd = (matchEndOrig + 120).coerceAtMost(sourceText.length)

        val prefixEllipsis = if (windowStart > 0) "..." else ""
        val suffixEllipsis = if (windowEnd < sourceText.length) "..." else ""

        val before = prefixEllipsis + sourceText.substring(windowStart, matchStartOrig)
            .replace(Regex("\\s+"), " ")
        val highlight = sourceText.substring(matchStartOrig, matchEndOrig)
        val after = sourceText.substring(matchEndOrig, windowEnd)
            .replace(Regex("\\s+"), " ") + suffixEllipsis

        return Triple(before, highlight, after)
    }

    fun buildOnlineLegalQuery(
        query: String,
        site: String,
        scope: LegalSearchScope,
    ): String {
        val parts = mutableListOf<String>()
        val cleanQuery = query.trim()
        if (cleanQuery.isNotEmpty()) {
            parts.add(cleanQuery)
        }
        when (scope) {
            LegalSearchScope.CASSATION -> parts.add("(ሰበር OR \"cassation\" OR \"የሰበር ውሳኔ\")")
            LegalSearchScope.LAW -> parts.add("(አዋጅ OR ሕግ OR ድንጋጌ OR \"proclamation\" OR Ethiopia)")
            LegalSearchScope.ALL -> parts.add("(ሰበር OR አዋጅ OR ሕግ OR Ethiopia)")
        }
        val cleanSite = site.trim()
            .replace(Regex("^https?://", RegexOption.IGNORE_CASE), "")
            .replace(Regex("/.*$"), "")
            .trim()
        if (cleanSite.isNotEmpty()) {
            parts.add("site:$cleanSite")
        }
        return parts.joinToString(" ").trim()
    }
}
