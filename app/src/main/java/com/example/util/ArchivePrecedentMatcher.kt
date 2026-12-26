package com.example.util

import com.example.data.model.DraftGrade
import com.example.data.model.LegalCase
import com.example.data.model.StyleDoc
import kotlin.math.min

data class MatchedStyleExemplar(
    val id: String,
    val title: String,
    val category: String,
    val excerpt: String,
    val isExcellentCase: Boolean,
)

data class MatchedPrecedent(
    val id: String,
    val title: String,
    val category: String,
    val similarityScore: Double,
    val factsPreview: String,
    val legalReasoningExcerpt: String,
)

data class ArchiveMatchBundle(
    val styleExemplars: List<MatchedStyleExemplar>,
    val similarPrecedents: List<MatchedPrecedent>,
)

object ArchivePrecedentMatcher {

    private val TOKEN_SPLIT_REGEX = Regex("[\\s።፣፤፥፦፧፨()\\[\\]{}\"'«»/\\\\.,:;!?-]+")
    private val NUMERIC_TOKEN_REGEX = Regex("^\\d{2,6}$")

    private val REASONING_MARKERS = listOf(
        "የፍርድ ቤቱ ምርመራ",
        "ምርመራና የሕግ ትንታኔ",
        "የሕግ ትንታኔ",
        "ምርመራ",
        "ተመርምሮ",
        "ፍሬ ነገርና የሕግ ትንታኔ",
        "ፍርድ",
        "ጭብጥ",
        "የተያዙ ጭብጦች",
        "ተበይኗል",
        "ተወስኗል",
        "ውሳኔ",
        "ብይን",
        "ት ዕ ዛ ዝ",
        "ትዕዛዝ",
        "legal reasoning",
        "reasoning",
        "analysis",
        "holding",
        "framed issues",
        "disposition",
    ).map { it to AmharicNormalizer.normalizeAmharic(it) }

    private val STOP_WORDS: Set<String> = listOf(
        "ነው", "ናቸው", "ነበር", "ሆኖ", "ላይ", "ውስጥ", "ጋር", "ወይም", "እና", "ስለ",
        "እንደ", "በመሆኑ", "ሲሆን", "ይህ", "ያለ", "ያለው", "ብቻ", "ግን", "ነገር",
        "ከሳሽ", "ተከሳሽ", "ፍርድ", "ቤት", "መዝገብ", "ቁጥር", "ዓ.ም", "ዳኛ", "ቀን",
        "the", "and", "for", "that", "with", "this", "from", "have", "has",
        "are", "was", "were", "been", "being", "case", "court", "judge", "plaintiff",
        "defendant", "filed", "file", "record", "under", "into", "about", "there",
    ).map { AmharicNormalizer.normalizeAmharic(it) }.toSet()

    private data class ArchiveCandidate(
        val id: String,
        val title: String,
        val category: String,
        val content: String,
        val isStyleRef: Boolean,
        val isExcellentCase: Boolean,
        val isArchivedCase: Boolean,
    )

    fun match(
        activeCaseId: String?,
        activeCategory: String,
        caseQueryText: String,
        allStyleDocs: List<StyleDoc>,
        allCases: List<LegalCase>,
        maxStyleExemplars: Int = 3,
        maxSimilarPrecedents: Int = 4,
    ): ArchiveMatchBundle {
        val candidates = collectUniqueCandidates(
            activeCaseId = activeCaseId,
            allStyleDocs = allStyleDocs,
            allCases = allCases,
        )
        if (candidates.isEmpty()) {
            return ArchiveMatchBundle(emptyList(), emptyList())
        }

        val queryTokens = extractSubstantiveTokens(caseQueryText)
        val normCategory = AmharicNormalizer.normalizeAmharic(activeCategory)

        val scored = candidates.map { candidate ->
            val score = scoreCandidate(
                candidate = candidate,
                normCategory = normCategory,
                queryTokens = queryTokens,
            )
            candidate to score
        }

        val styleExemplars = scored
            .filter { (cand, _) -> cand.isStyleRef || cand.isExcellentCase }
            .sortedWith(
                compareByDescending<Pair<ArchiveCandidate, Double>> { (cand, _) ->
                    cand.isStyleRef && cand.isExcellentCase
                }.thenByDescending { (cand, _) ->
                    categoryMatches(normCategory, cand.category)
                }.thenByDescending { (_, score) ->
                    score
                }
            )
            .take(maxStyleExemplars)
            .map { (cand, _) ->
                MatchedStyleExemplar(
                    id = cand.id,
                    title = cand.title,
                    category = cand.category,
                    excerpt = extractStyleAndClosingExcerpt(cand.content, maxChars = 2200),
                    isExcellentCase = cand.isExcellentCase,
                )
            }

        val hasQueryTokens = queryTokens.isNotEmpty()
        val similarPrecedents = scored
            .filter { (cand, score) ->
                if (hasQueryTokens) {
                    score > 0.0 || categoryMatches(normCategory, cand.category)
                } else {
                    cand.isArchivedCase || cand.isExcellentCase || cand.isStyleRef
                }
            }
            .sortedByDescending { (_, score) -> score }
            .take(maxSimilarPrecedents)
            .map { (cand, score) ->
                val (factsPreview, reasoningExcerpt) = extractFactsAndReasoning(cand.content)
                MatchedPrecedent(
                    id = cand.id,
                    title = cand.title,
                    category = cand.category,
                    similarityScore = score,
                    factsPreview = factsPreview,
                    legalReasoningExcerpt = reasoningExcerpt,
                )
            }

        return ArchiveMatchBundle(
            styleExemplars = styleExemplars,
            similarPrecedents = similarPrecedents,
        )
    }

    private fun collectUniqueCandidates(
        activeCaseId: String?,
        allStyleDocs: List<StyleDoc>,
        allCases: List<LegalCase>,
    ): List<ArchiveCandidate> {
        val seenFingerprints = HashSet<String>()
        val result = mutableListOf<ArchiveCandidate>()

        allStyleDocs.forEach { doc ->
            val body = doc.content.trim()
            if (body.isBlank()) return@forEach
            val fingerprint = AmharicNormalizer.normalizeAmharic(body.take(260))
            if (seenFingerprints.add(fingerprint)) {
                result.add(
                    ArchiveCandidate(
                        id = "doc_${doc.id}",
                        title = doc.name.ifBlank { "Archived Decision" },
                        category = doc.caseType.ifBlank { "General" },
                        content = body,
                        isStyleRef = doc.styleReference,
                        isExcellentCase = doc.sourceKind == "ARCHIVED_CASE",
                        isArchivedCase = true,
                    )
                )
            }
        }

        allCases.forEach { c ->
            if (!activeCaseId.isNullOrBlank() && c.id == activeCaseId) return@forEach
            val body = c.draft.trim().ifBlank { c.summary.trim() }
            if (body.isBlank()) return@forEach
            val fingerprint = AmharicNormalizer.normalizeAmharic(body.take(260))
            if (seenFingerprints.add(fingerprint)) {
                val grade = c.draftGradeEnum()
                result.add(
                    ArchiveCandidate(
                        id = "case_${c.id}",
                        title = c.title.ifBlank { "Case Record" },
                        category = c.category.ifBlank { "General" },
                        content = body,
                        isStyleRef = grade == DraftGrade.EXCELLENT || c.archived,
                        isExcellentCase = grade == DraftGrade.EXCELLENT,
                        isArchivedCase = c.archived,
                    )
                )
            }
        }

        return result
    }

    internal fun extractSubstantiveTokens(text: String): Set<String> {
        if (text.isBlank()) return emptySet()
        val norm = AmharicNormalizer.normalizeAmharic(text)
        return norm
            .split(TOKEN_SPLIT_REGEX)
            .asSequence()
            .map { it.trim() }
            .filter { token ->
                if (token.length < 2) return@filter false
                if (token in STOP_WORDS) return@filter false
                NUMERIC_TOKEN_REGEX.matches(token) || token.any { ch -> ch.isLetter() }
            }
            .take(220)
            .toSet()
    }

    private fun categoryMatches(normActiveCategory: String, candidateCategory: String): Boolean {
        if (normActiveCategory.isBlank() || candidateCategory.isBlank()) return false
        val normCand = AmharicNormalizer.normalizeAmharic(candidateCategory)
        if (normCand.isBlank()) return false
        return normCand == normActiveCategory ||
            normActiveCategory.contains(normCand) ||
            normCand.contains(normActiveCategory)
    }

    private data class IndexedCandidate(
        val signature: Long,
        val normText: String,
        val tokens: Set<String>,
    )

    private val candidateIndexCache = java.util.concurrent.ConcurrentHashMap<String, IndexedCandidate>()

    private fun getOrBuildIndex(candidate: ArchiveCandidate, docText: String): IndexedCandidate {
        val signature = (docText.length.toLong() shl 32) or (docText.hashCode().toLong() and 0xFFFFFFFFL)
        val cached = candidateIndexCache[candidate.id]
        if (cached != null && cached.signature == signature) {
            return cached
        }
        val norm = AmharicNormalizer.normalizeAmharic(docText)
        val tokens = extractSubstantiveTokens(docText)
        val built = IndexedCandidate(signature = signature, normText = norm, tokens = tokens)
        if (candidateIndexCache.size > 400) {
            candidateIndexCache.clear()
        }
        candidateIndexCache[candidate.id] = built
        return built
    }

    private fun scoreCandidate(
        candidate: ArchiveCandidate,
        normCategory: String,
        queryTokens: Set<String>,
    ): Double {
        var score = 0.0
        if (categoryMatches(normCategory, candidate.category)) {
            score += 4.5
        }
        if (candidate.isExcellentCase) score += 1.2
        if (candidate.isArchivedCase) score += 0.6

        if (queryTokens.isEmpty()) {
            return score
        }

        val docText = "${candidate.title}\n${candidate.category}\n${candidate.content.take(9000)}"
        val indexed = getOrBuildIndex(candidate, docText)
        val docNorm = indexed.normText
        val docTokens = indexed.tokens
        if (docTokens.isEmpty() && docNorm.isBlank()) return score

        var matchedCount = 0
        for (q in queryTokens) {
            val matched = q in docTokens || (q.length >= 4 && docNorm.contains(q))
            if (matched) {
                matchedCount++
                score += when {
                    NUMERIC_TOKEN_REGEX.matches(q) -> 2.8
                    q.length >= 5 -> 2.0
                    else -> 1.2
                }
            }
        }

        val coverageRatio = matchedCount.toDouble() / queryTokens.size.coerceAtLeast(1)
        score += coverageRatio * 6.0
        return score
    }

    private fun extractStyleAndClosingExcerpt(text: String, maxChars: Int): String {
        val trimmed = text.trim()
        if (trimmed.length <= maxChars) return trimmed
        val headBudget = (maxChars * 0.55).toInt()
        val tailBudget = maxChars - headBudget - 12
        val head = trimmed.take(headBudget).trimEnd()
        val tail = trimmed.takeLast(tailBudget).trimStart()
        return "$head\n[...]\n$tail"
    }

    internal fun extractFactsAndReasoning(text: String): Pair<String, String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return "" to ""
        if (trimmed.length <= 2400) {
            return trimmed.take(450).trim() to trimmed
        }

        val factsPreview = trimmed.take(480).trimEnd() + "..."

        // Build normalized string plus index mapping to find legal reasoning headings accurately
        val normBuilder = StringBuilder(min(trimmed.length, 16000))
        val normToOrig = ArrayList<Int>(min(trimmed.length, 16000))
        val scanLimit = min(trimmed.length, 16000)
        var lastWasSpace = true
        for (i in 0 until scanLimit) {
            val normChStr = AmharicNormalizer.normalizeAmharic(trimmed[i].toString())
            if (normChStr.isEmpty()) {
                if (!lastWasSpace) {
                    normBuilder.append(' ')
                    normToOrig.add(i)
                    lastWasSpace = true
                }
            } else {
                for (c in normChStr) {
                    normBuilder.append(c)
                    normToOrig.add(i)
                }
                lastWasSpace = false
            }
        }
        val normScan = normBuilder.toString()

        var bestStartOrig = -1
        for ((_, normMarker) in REASONING_MARKERS) {
            if (normMarker.isBlank()) continue
            val idx = normScan.indexOf(normMarker)
            if (idx >= 0 && idx < normToOrig.size) {
                val origOffset = normToOrig[idx]
                // Skip very early boilerplate occurrence inside header/title (< 180 chars) if possible
                if (origOffset >= 180 || bestStartOrig < 0) {
                    bestStartOrig = origOffset
                    if (origOffset >= 180) break
                }
            }
        }

        val reasoningExcerpt = if (bestStartOrig >= 0) {
            val sliceStart = (bestStartOrig - 80).coerceAtLeast(0)
            val available = trimmed.length - sliceStart
            if (available <= 2100) {
                trimmed.substring(sliceStart).trim()
            } else {
                val reasoningPart = trimmed.substring(sliceStart, sliceStart + 1500).trimEnd()
                val orderTail = trimmed.takeLast(550).trimStart()
                if (sliceStart + 1500 >= trimmed.length - 550) {
                    trimmed.substring(sliceStart).take(2100).trim()
                } else {
                    "$reasoningPart\n[...]\n$orderTail"
                }
            }
        } else {
            val midStart = (trimmed.length / 3).coerceAtMost((trimmed.length - 1400).coerceAtLeast(0))
            val middle = trimmed.substring(midStart, min(trimmed.length, midStart + 1400)).trim()
            val tail = trimmed.takeLast(600).trim()
            "$middle\n[...]\n$tail"
        }

        return factsPreview to reasoningExcerpt
    }
}
