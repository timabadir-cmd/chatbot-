package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.model.CaseJudicialMeta
import com.example.data.model.DraftType
import com.example.data.model.LegalCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exact Kotlin counterpart of the user's Ethiopian Court Decision Word (.docx) exporter.
 *
 * Uses "Power Geez Unicode1" at 12pt (24 half-points), margins:
 * top 2 in (2880 twips), bottom 1 in (1440 twips), left/right 0.7 in (1008 twips).
 */
enum class CourtHeaderType(val amharicLabel: String, val spacedTitle: String) {
    JUDGMENT(amharicLabel = "ፍርድ", spacedTitle = "ፍ ር ድ"),
    RULING(amharicLabel = "ብይን", spacedTitle = "ብ ይ ን"),
}

data class CourtDecisionData(
    val caseNumber: String,
    val date: String,
    val judges: List<String>,
    val plaintiffs: List<String>,
    val defendants: List<String>,
    val headerType: CourtHeaderType,
    val adjournmentNote: String? = null,
    val bodyParagraphs: List<String> = emptyList(),
    val issues: List<String> = emptyList(),
    val analysisAfterIssues: List<String> = emptyList(),
    val decisionItems: List<String> = emptyList(),
    val closingLines: List<String> = emptyList(),
)

object CourtDecisionDocxExporter {
    const val FONT_NAME = "Power Geez Unicode1"
    const val FONT_SIZE_HALF_POINTS = 24 // 12pt = 24 half-points
    const val MARGIN_TOP_TWIPS = 2880    // 2.0 in
    const val MARGIN_BOTTOM_TWIPS = 1440 // 1.0 in
    const val MARGIN_LEFT_TWIPS = 1008   // 0.7 in
    const val MARGIN_RIGHT_TWIPS = 1008  // 0.7 in
    const val SIGNATURE_LINE = "የማይነበብ የዳኞች ፊርማ አለበት።"
    const val DOCX_MIME_TYPE = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    fun suggestedFileName(caseNumber: String): String {
        val clean = caseNumber
            .trim()
            .replace("/", "-")
            .replace("\\", "-")
            .replace(Regex("[:*?\"<>|]"), "-")
            .ifBlank { "draft" }
        return "ውሳኔ_${clean}.docx"
    }

    fun defaultAdjournment(headerType: CourtHeaderType): String =
        if (headerType == CourtHeaderType.JUDGMENT) {
            "መዝገቡ የተቀጠረው ለውሳኔ ሲሆን ተመርምሮ የሚከተለው ተወስኗል።"
        } else {
            "መዝገቡ የተቀጠረው ለብይን ሲሆን ተመርምሮ የሚከተለው ተበይኗል።"
        }

    fun sectionClosingTitle(headerType: CourtHeaderType): String =
        if (headerType == CourtHeaderType.JUDGMENT) "ው ሳ ኔ" else "ብ ይ ን"

    fun buildDocxBytes(data: CourtDecisionData): ByteArray {
        val documentXml = buildDocumentXml(data)
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putUtf8Entry("[Content_Types].xml", CONTENT_TYPES_XML)
            zip.putUtf8Entry("_rels/.rels", ROOT_RELS_XML)
            zip.putUtf8Entry("word/_rels/document.xml.rels", DOCUMENT_RELS_XML)
            zip.putUtf8Entry("word/styles.xml", STYLES_XML)
            zip.putUtf8Entry("word/numbering.xml", NUMBERING_XML)
            zip.putUtf8Entry("word/document.xml", documentXml)
        }
        return out.toByteArray()
    }

    suspend fun writeDocxToUri(
        context: Context,
        outputUri: Uri,
        data: CourtDecisionData,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = buildDocxBytes(data)
            context.contentResolver.openOutputStream(outputUri)?.use { stream ->
                stream.write(bytes)
                stream.flush()
            } ?: error("Unable to open output stream for Word document.")
        }.isSuccess
    }

    internal fun buildDocumentXml(data: CourtDecisionData): String {
        val adjournment = data.adjournmentNote?.takeIf { it.isNotBlank() }
            ?: defaultAdjournment(data.headerType)

        val sb = StringBuilder(4096)
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append(
            """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """ +
                """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">"""
        )
        sb.append("<w:body>")

        // 1. የመ/ቁ እና ቀን (Right)
        sb.appendParagraph(
            text = "የመ/ቁ: ${data.caseNumber.trim()}",
            alignment = "right",
            after = 60,
        )
        sb.appendParagraph(
            text = "ቀን: ${data.date.trim()}",
            alignment = "right",
            after = 160,
        )

        // 2. ዳኞች (Center, bold heading)
        sb.appendParagraph(
            text = "ዳኞች፤",
            alignment = "center",
            after = 40,
            bold = true,
        )
        val judges = data.judges.filter { it.isNotBlank() }
        judges.forEachIndexed { idx, judge ->
            sb.appendParagraph(
                text = judge.trim(),
                alignment = "center",
                after = if (idx == judges.lastIndex) 160 else 40,
            )
        }

        // 3. ከሳሾች ከነጠበቃቸው (Right)
        val plaintiffs = data.plaintiffs.filter { it.isNotBlank() }
        plaintiffs.forEachIndexed { idx, p ->
            sb.appendParagraph(
                text = p.trim(),
                alignment = "right",
                after = if (idx == plaintiffs.lastIndex) 120 else 40,
            )
        }

        // 4. ተከሳሾች (Right)
        val defendants = data.defendants.filter { it.isNotBlank() }
        defendants.forEachIndexed { idx, d ->
            sb.appendParagraph(
                text = d.trim(),
                alignment = "right",
                after = if (idx == defendants.lastIndex) 180 else 40,
            )
        }

        // 5. መዝገቡ የተቀጠረው... (Center)
        sb.appendParagraph(
            text = adjournment,
            alignment = "center",
            before = 80,
            after = 160,
        )

        // 6. ፍ ር ድ / ብ ይ ን (Center + Bold + Underline)
        sb.appendParagraph(
            text = data.headerType.spacedTitle,
            alignment = "center",
            before = 80,
            after = 180,
            bold = true,
            underline = true,
        )

        // 7. የክስና የመልስ አጭር ይዘት (Justified)
        data.bodyParagraphs.filter { it.isNotBlank() }.forEach { text ->
            sb.appendParagraph(
                text = text.trim(),
                alignment = "both",
                after = 120,
                line = 340,
            )
        }

        // 8. ጭብጦች (Bullets + Justified)
        data.issues.filter { it.isNotBlank() }.forEach { issue ->
            sb.appendParagraph(
                text = issue.trim(),
                alignment = "both",
                after = 80,
                line = 320,
                bullet = true,
            )
        }

        // 9. ከጭብጦቹ በኋላ ያለው ህጋዊ ትንታኔ (Justified)
        data.analysisAfterIssues.filter { it.isNotBlank() }.forEach { text ->
            sb.appendParagraph(
                text = text.trim(),
                alignment = "both",
                before = 80,
                after = 120,
                line = 340,
            )
        }

        // 10. ው ሳ ኔ / ብ ይ ን (Center + Bold + Underline)
        sb.appendParagraph(
            text = sectionClosingTitle(data.headerType),
            alignment = "center",
            before = 160,
            after = 160,
            bold = true,
            underline = true,
        )

        // 11. የመጨረሻው ውሳኔ / ትዕዛዞች (Bullets + Justified)
        data.decisionItems.filter { it.isNotBlank() }.forEach { item ->
            sb.appendParagraph(
                text = item.trim(),
                alignment = "both",
                after = 80,
                line = 320,
                bullet = true,
            )
        }

        // 12. መዝጊያ (ይግባኝ፣ መዝገቡ ተዘግቷል)
        data.closingLines.filter { it.isNotBlank() }.forEach { line ->
            sb.appendParagraph(
                text = line.trim(),
                alignment = "both",
                before = 80,
                after = 60,
            )
        }

        // 13. የዳኞች ፊርማ ቦታ (Center)
        sb.appendParagraph(
            text = SIGNATURE_LINE,
            alignment = "center",
            before = 360,
        )

        // Page setup matching top=2in, bottom=1in, left=0.7in, right=0.7in
        sb.append(
            """<w:sectPr>""" +
                """<w:pgSz w:w="12240" w:h="15840"/>""" +
                """<w:pgMar w:top="$MARGIN_TOP_TWIPS" w:right="$MARGIN_RIGHT_TWIPS" """ +
                """w:bottom="$MARGIN_BOTTOM_TWIPS" w:left="$MARGIN_LEFT_TWIPS" """ +
                """w:header="720" w:footer="720" w:gutter="0"/>""" +
                """</w:sectPr>"""
        )
        sb.append("</w:body></w:document>")
        return sb.toString()
    }

    /**
     * Parses a generated or pasted Amharic court decision draft together with case metadata
     * into the structured 13-part [CourtDecisionData] model for faithful Word export & preview.
     */
    fun parseFromDraft(
        rawDraft: String,
        meta: CaseJudicialMeta?,
        activeCase: LegalCase?,
        fallbackDraftType: DraftType = DraftType.RULING,
    ): CourtDecisionData {
        val headerType = when {
            activeCase?.draftTypeEnum() == DraftType.JUDGMENT || fallbackDraftType == DraftType.JUDGMENT ->
                CourtHeaderType.JUDGMENT
            rawDraft.replace(Regex("\\s+"), "").contains("ፍርድ") &&
                !rawDraft.replace(Regex("\\s+"), "").contains("ብይን") ->
                CourtHeaderType.JUDGMENT
            else -> CourtHeaderType.RULING
        }

        val caseNumberFromMeta = meta?.fileNumber?.trim().orEmpty()
        var caseNumber = caseNumberFromMeta
            .ifBlank { activeCase?.title?.trim().orEmpty() }
            .ifBlank { "—" }
        var date = meta?.ethiopianDate?.trim().orEmpty()
        val parsedJudges = mutableListOf<String>()
        val plaintiffs = mutableListOf<String>()
        val defendants = mutableListOf<String>()
        var adjournmentNote: String? = null
        val bodyParagraphs = mutableListOf<String>()
        val issues = mutableListOf<String>()
        val analysisAfterIssues = mutableListOf<String>()
        val decisionItems = mutableListOf<String>()
        val closingLines = mutableListOf<String>()

        val lines = rawDraft
            .replace("\r\n", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        var stage = ParseStage.HEADER
        var inJudgesBlock = false
        val bulletPrefixRegex = Regex("^([-•*]|\\d+[.)]|[፩-፼]+[.)])\\s+")
        val caseNumRegex = Regex("^(?:የ/?መ/ቁ|መ/ቁ)\\s*[:：-]?\\s*(.+)$")
        val dateRegex = Regex("^ቀን\\s*[:：-]?\\s*(.+)$")

        for (line in lines) {
            val compact = line.replace(Regex("\\s+"), "")

            if (line.contains("የማይነበብ") && line.contains("ፊርማ")) {
                continue
            }

            if (stage == ParseStage.HEADER) {
                val cnMatch = caseNumRegex.find(line)
                if (cnMatch != null) {
                    if (caseNumberFromMeta.isBlank()) {
                        caseNumber = cnMatch.groupValues[1].trim()
                    }
                    inJudgesBlock = false
                    continue
                }
                val dtMatch = dateRegex.find(line)
                if (dtMatch != null) {
                    if (date.isBlank()) {
                        date = dtMatch.groupValues[1].trim()
                    }
                    inJudgesBlock = false
                    continue
                }
                if (compact.startsWith("ዳኞች") || compact.startsWith("ዳኛ፤") || compact.startsWith("ዳኛ:")) {
                    val afterColon = line.substringAfter('፡', "").substringAfter(':', "").substringAfter('፤', "").trim()
                    if (afterColon.isNotEmpty()) {
                        afterColon.split("፣", ",").map { it.trim() }.filter { it.isNotEmpty() }
                            .forEach { parsedJudges.add(it) }
                    }
                    inJudgesBlock = true
                    continue
                }
                if (compact.startsWith("ከሳሽ") || compact.startsWith("ከሳሾች") || compact.startsWith("ይግባኝባይ") || compact.startsWith("ጠበቃ")) {
                    inJudgesBlock = false
                    plaintiffs.add(line)
                    continue
                }
                if (compact.startsWith("ተከሳሽ") || compact.startsWith("ተከሳሾች") || compact.startsWith("መልስሰጪ")) {
                    inJudgesBlock = false
                    defendants.add(line)
                    continue
                }
                if (line.startsWith("መዝገቡ የተቀጠረው")) {
                    inJudgesBlock = false
                    adjournmentNote = line
                    continue
                }
                if (compact == "ፍርድ" || compact == "ብይን") {
                    inJudgesBlock = false
                    stage = ParseStage.BODY
                    continue
                }
                if (inJudgesBlock && line.length <= 45) {
                    parsedJudges.add(line)
                    continue
                }
                if (parsedJudges.isEmpty() && plaintiffs.isEmpty() && defendants.isEmpty()) {
                    stage = ParseStage.BODY
                }
            }

            if (compact == "ውሳኔ" || compact == "ትዕዛዝ" || (stage != ParseStage.HEADER && compact == "ብይን")) {
                stage = ParseStage.DECISION
                continue
            }

            if (compact.startsWith("ጭብጥ") || compact.startsWith("የተያዙጭብጦች") || compact.startsWith("ጭብጦች")) {
                stage = ParseStage.ISSUES
                val trailing = line.substringAfter(':', "").substringAfter('፡', "").trim()
                if (trailing.isNotEmpty()) {
                    issues.add(trailing.replace(bulletPrefixRegex, "").trim())
                }
                continue
            }

            if (stage == ParseStage.DECISION && (line.contains("ይግባኝ") || line.contains("መዝገቡ ተዘግቷል") || line.contains("ወደ መዝገብ ቤት ይመለስ"))) {
                stage = ParseStage.CLOSING
            }

            val isBullet = bulletPrefixRegex.containsMatchIn(line)
            val cleanBullet = if (isBullet) line.replace(bulletPrefixRegex, "").trim() else line

            when (stage) {
                ParseStage.HEADER, ParseStage.BODY -> {
                    if (isBullet && bodyParagraphs.isNotEmpty()) {
                        stage = ParseStage.ISSUES
                        issues.add(cleanBullet)
                    } else {
                        bodyParagraphs.add(line)
                    }
                }
                ParseStage.ISSUES -> {
                    if (isBullet) {
                        issues.add(cleanBullet)
                    } else {
                        stage = ParseStage.ANALYSIS_AFTER_ISSUES
                        analysisAfterIssues.add(line)
                    }
                }
                ParseStage.ANALYSIS_AFTER_ISSUES -> {
                    analysisAfterIssues.add(line)
                }
                ParseStage.DECISION -> {
                    decisionItems.add(cleanBullet)
                }
                ParseStage.CLOSING -> {
                    closingLines.add(line)
                }
            }
        }

        val rawJudges = parsedJudges.ifEmpty {
            meta?.judges.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        }.ifEmpty {
            listOf("ኑህ መሀመድ")
        }
        val formattedJudges = rawJudges.mapIndexed { idx, name ->
            val clean = name.trimEnd('፣', ',')
            if (idx < rawJudges.lastIndex) "$clean፣" else clean
        }

        return CourtDecisionData(
            caseNumber = caseNumber,
            date = date.ifBlank { "—" },
            judges = formattedJudges,
            plaintiffs = plaintiffs.ifEmpty { listOf("ከሳሽ፤ —") },
            defendants = defendants.ifEmpty { listOf("ተከሳሽ፤ —") },
            headerType = headerType,
            adjournmentNote = adjournmentNote,
            bodyParagraphs = bodyParagraphs,
            issues = issues,
            analysisAfterIssues = analysisAfterIssues,
            decisionItems = decisionItems.ifEmpty {
                if (bodyParagraphs.isEmpty()) listOf(rawDraft.trim()).filter { it.isNotEmpty() } else emptyList()
            },
            closingLines = closingLines,
        )
    }

    private enum class ParseStage {
        HEADER,
        BODY,
        ISSUES,
        ANALYSIS_AFTER_ISSUES,
        DECISION,
        CLOSING,
    }

    private fun StringBuilder.appendParagraph(
        text: String,
        alignment: String,
        before: Int = 0,
        after: Int = 0,
        line: Int? = null,
        bold: Boolean = false,
        underline: Boolean = false,
        bullet: Boolean = false,
    ) {
        append("<w:p><w:pPr>")
        if (bullet) {
            append("""<w:numPr><w:ilvl w:val="0"/><w:numId w:val="1"/></w:numPr>""")
        }
        append("""<w:spacing""")
        if (before > 0) append(""" w:before="$before"""")
        append(""" w:after="$after"""")
        if (line != null) append(""" w:line="$line" w:lineRule="auto"""")
        append("/>")
        append("""<w:jc w:val="$alignment"/>""")
        append("</w:pPr>")

        append("<w:r><w:rPr>")
        append(
            """<w:rFonts w:ascii="$FONT_NAME" w:hAnsi="$FONT_NAME" """ +
                """w:cs="$FONT_NAME" w:eastAsia="$FONT_NAME"/>"""
        )
        if (bold) append("<w:b/><w:bCs/>")
        if (underline) append("""<w:u w:val="single"/>""")
        append("""<w:sz w:val="$FONT_SIZE_HALF_POINTS"/><w:szCs w:val="$FONT_SIZE_HALF_POINTS"/>""")
        append("</w:rPr>")
        append("""<w:t xml:space="preserve">${xmlEscape(text)}</w:t>""")
        append("</w:r></w:p>")
    }

    private fun ZipOutputStream.putUtf8Entry(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun xmlEscape(value: String): String = buildString(value.length + 16) {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t') append(ch)
            }
        }
    }

    private const val CONTENT_TYPES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
            """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
            """<Default Extension="xml" ContentType="application/xml"/>""" +
            """<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""" +
            """<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""" +
            """<Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>""" +
            """</Types>"""

    private const val ROOT_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>""" +
            """</Relationships>"""

    private const val DOCUMENT_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""" +
            """<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering" Target="numbering.xml"/>""" +
            """</Relationships>"""

    private const val STYLES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""" +
            """<w:docDefaults><w:rPrDefault><w:rPr>""" +
            """<w:rFonts w:ascii="$FONT_NAME" w:hAnsi="$FONT_NAME" w:cs="$FONT_NAME" w:eastAsia="$FONT_NAME"/>""" +
            """<w:sz w:val="$FONT_SIZE_HALF_POINTS"/><w:szCs w:val="$FONT_SIZE_HALF_POINTS"/>""" +
            """</w:rPr></w:rPrDefault></w:docDefaults>""" +
            """<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>""" +
            """</w:styles>"""

    private const val NUMBERING_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""" +
            """<w:abstractNum w:abstractNumId="0">""" +
            """<w:lvl w:ilvl="0">""" +
            """<w:start w:val="1"/>""" +
            """<w:numFmt w:val="bullet"/>""" +
            """<w:lvlText w:val="•"/>""" +
            """<w:lvlJc w:val="left"/>""" +
            """<w:pPr><w:ind w:left="540" w:hanging="240"/></w:pPr>""" +
            """<w:rPr><w:rFonts w:ascii="$FONT_NAME" w:hAnsi="$FONT_NAME" w:cs="$FONT_NAME" w:eastAsia="$FONT_NAME"/></w:rPr>""" +
            """</w:lvl>""" +
            """</w:abstractNum>""" +
            """<w:num w:numId="1"><w:abstractNumId w:val="0"/></w:num>""" +
            """</w:numbering>"""
}
