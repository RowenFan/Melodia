// Adapted from CanCLID/ToJyutping (BSD-2-Clause), commit a692787e9af65b27310580604b1d69b96b2165be.
// See docs/licenses/ToJyutping-BSD-2-Clause.txt.
package com.lin0721.linmusic.core.player.domain

import com.lin0721.linmusic.core.log.AppLogger

private const val TAG = "JyutpingConverter"
private const val TRIE_RESOURCE_PATH = "/jyutping/trie.txt"
private const val S2HK_RESOURCE_PATH = "/jyutping/s2hk.txt"

// 单个字符（含非 BMP 代理对）及其对应的标准粤拼原始音节（含 1-6 声调数字，未命中则为空）
data class JyutpingToken(
    val text: String,
    val startIndex: Int,
    val endIndex: Int,
    val rawJyutping: String?
)

// 标准粤拼（LSHK Jyutping）转换与歌词行注入工具
object JyutpingConverter {
    private val ONSET = arrayOf(
        "", "b", "p", "m", "f", "d", "t", "n", "l",
        "g", "k", "ng", "gw", "kw", "w", "h", "z", "c", "s", "j"
    )
    private val NUCLEUS = arrayOf("aa", "a", "e", "i", "o", "u")
    private val RHYME = arrayOf(
        "oe", "oen", "oeng", "oet", "oek",
        "eoi", "eon", "eot",
        "yu", "yun", "yut",
        "m", "ng"
    )
    private val CODA = arrayOf("", "i", "u", "m", "n", "ng", "p", "t", "k")

    // 上游 ToJyutping 以繁体词典排序为主，部分简体字因借用冷僻古字导致单字首选读音落到古字音
    // （如「离」借用古「螭」排到 ci1 而非「離」lei4，「坏」排到 pui1，「儿」排到 jan4）。
    // 此表仅修正这些单字节点的首选读音，词组最长匹配优先级保持不变。
    private val SIMPLIFIED_HOMOGRAPH_OVERRIDES: Map<Int, String> = mapOf(
        '离'.code to "lei4",
        '儿'.code to "ji4",
        '坏'.code to "waai6",
        '达'.code to "daat6",
        '胜'.code to "sing3",
        '适'.code to "sik1",
        '宁'.code to "ning4",
        '种'.code to "zung2",
        '厂'.code to "cong2",
        '医'.code to "ji1",
        '腊'.code to "laap6",
        '蜡'.code to "laap6",
        '袜'.code to "mat6",
        '么'.code to "mo1",
        '几'.code to "gei2",
        '样'.code to "joeng6",
        '柜'.code to "gwai6",
        '划'.code to "waak6",
        '涌'.code to "jung2",
        '郁'.code to "wat1",
        '扑'.code to "pok3",
        '据'.code to "geoi3",
        '窍'.code to "hiu3",
        '购'.code to "kau3",
        '贼'.code to "caak6",
        '断'.code to "tyun5",
        '吓'.code to "haak3",
        '扩'.code to "kwong3",
        '矿'.code to "kwong3",
        '垫'.code to "din3",
        '坞'.code to "ou3",
        '粘'.code to "nim1",
        '溅'.code to "cin2",
        '濒'.code to "pan4",
        '缕'.code to "lau5",
        '痒'.code to "joeng5",
        '档'.code to "dong3",
        '涨'.code to "zoeng3",
        '会'.code to "wui5",
        '里'.code to "leoi5",
        '舍'.code to "se2",
        '吁'.code to "jyu6"
    )

    // 仅粤语口语高频专属字（用于本地曲或百科未返回时的兜底识别，避开国语/繁中常用字如「係」）
    private val CANTONESE_EXCLUSIVE_CHARS = setOf(
        '唔', '嘅', '咗', '喺', '佢', '咁', '哋', '啲', '冇', '睇', '嚟', '諗', '嗰', '嘢', '啩', '㗎', '咩', '乜'
    )

    private val defaultS2Hk: S2HkTrie by lazy {
        val raw = JyutpingConverter::class.java.getResourceAsStream(S2HK_RESOURCE_PATH)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
        if (raw.isNullOrEmpty()) {
            AppLogger.w(TAG, "未找到简转港繁辞典资源: $S2HK_RESOURCE_PATH")
            S2HkTrie.EMPTY
        } else {
            parseS2Hk(raw)
        }
    }

    // 简体转香港繁体（基于 OpenCC v1.1.9 STCharacters + STPhrases + HKVariants，严格保持等长以便逐字时间轴对齐）
    fun toTraditional(text: String): String = defaultS2Hk.convert(text)

    private val defaultTrie: JyutpingTrie by lazy {
        val raw = JyutpingConverter::class.java.getResourceAsStream(TRIE_RESOURCE_PATH)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
        if (raw.isNullOrEmpty()) {
            AppLogger.w(TAG, "未找到粤拼辞典资源: $TRIE_RESOURCE_PATH")
            JyutpingTrie.EMPTY
        } else {
            parseTrie(raw)
        }
    }

    // 逐字（按 Unicode 码点）执行最长词组匹配，返回与原字符串字符下标对齐的粤拼列表
    fun annotate(text: String): List<JyutpingToken> = defaultTrie.annotate(text)

    // 按声调显隐开关格式化单个/多音节粤拼（默认隐藏 1-6 声调数字）
    fun formatSyllable(raw: String, showTone: Boolean): String {
        if (showTone) return raw
        val out = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch !in '1'..'6') out.append(ch)
        }
        return out.toString()
    }

    // 计算闭口 -m 与入声 -p/-t/-k 尾字母在已格式化粤拼字符串中的字符区间（用于淡色高亮）
    fun checkedCodaRanges(formatted: String): List<IntRange> {
        if (formatted.isEmpty()) return emptyList()
        val ranges = mutableListOf<IntRange>()
        var i = 0
        while (i < formatted.length) {
            while (i < formatted.length && formatted[i].isWhitespace()) i++
            if (i >= formatted.length) break
            val start = i
            while (i < formatted.length && !formatted[i].isWhitespace()) i++
            var end = i - 1
            while (end >= start && formatted[end] in '1'..'6') end--
            if (end >= start) {
                val tail = formatted[end].lowercaseChar()
                if (tail == 'm' || tail == 'p' || tail == 't' || tail == 'k') {
                    ranges.add(end..end)
                }
            }
        }
        return ranges
    }

    // 判定单行歌词是否为可注粤拼的中文行：含汉字且不含日文假名或韩文谚文
    fun isChineseLyricLine(text: String): Boolean {
        if (text.isBlank()) return false
        var hasHanzi = false
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            if (isJapaneseKana(cp) || isKoreanHangul(cp)) return false
            if (isHanzi(cp)) hasHanzi = true
            i += Character.charCount(cp)
        }
        return hasHanzi
    }

    // 判定单行歌词是否应注入粤拼（跳过纯音乐、空行、外文行及自带 TTML 振假名的行）
    fun shouldAnnotateLine(line: LyricLine): Boolean =
        line.text.isNotBlank() &&
            line.text != "纯音乐" &&
            line.words.none { it.ruby.isNotEmpty() } &&
            isChineseLyricLine(line.text)

    // 整首歌是否适合启用标准粤拼：至少有一行中文歌词，且整首并非以日韩假名/谚文为主的外语歌
    fun hasEligibleLines(lines: List<LyricLine>): Boolean {
        var chineseOnlyLines = 0
        var foreignKanaOrHangulLines = 0

        fun inspect(line: LyricLine) {
            if (line.text.isBlank() || line.text == "纯音乐") return
            if (line.words.any { it.ruby.isNotEmpty() }) {
                foreignKanaOrHangulLines++
                return
            }
            var hasHanzi = false
            var hasForeign = false
            var i = 0
            while (i < line.text.length) {
                val cp = Character.codePointAt(line.text, i)
                if (isJapaneseKana(cp) || isKoreanHangul(cp)) {
                    hasForeign = true
                    break
                }
                if (isHanzi(cp)) hasHanzi = true
                i += Character.charCount(cp)
            }
            when {
                hasForeign -> foreignKanaOrHangulLines++
                hasHanzi -> chineseOnlyLines++
            }
        }

        lines.forEach { line ->
            inspect(line)
            line.backgroundLine?.let(::inspect)
        }
        if (chineseOnlyLines == 0) return false
        if (foreignKanaOrHangulLines >= 2 && foreignKanaOrHangulLines > chineseOnlyLines) return false
        return true
    }

    // 判定整首歌是否为粤语歌（方案 1：有百科语种时严格按语种；语种缺失/尚未返回时按歌名、中文罗马音、粤语口语特征字兜底）
    fun isCantoneseTrack(
        lines: List<LyricLine>,
        songLanguage: String? = null,
        title: String? = null
    ): Boolean {
        if (!hasEligibleLines(lines)) return false
        val lang = songLanguage?.trim().orEmpty()
        if (lang.isNotEmpty()) {
            return lang.contains('粤') ||
                lang.contains('粵') ||
                lang.contains("cantonese", ignoreCase = true)
        }
        val t = title?.trim().orEmpty()
        if (t.contains("粤语") || t.contains("粵語") || t.contains("cantonese", ignoreCase = true)) {
            return true
        }
        if (lines.any { !it.roma.isNullOrBlank() }) return true
        var cantoHits = 0
        for (line in lines) {
            for (ch in line.text) {
                if (ch in CANTONESE_EXCLUSIVE_CHARS) {
                    cantoHits++
                    if (cantoHits >= 2) return true
                }
            }
        }
        return false
    }

    // 将单行歌词转为香港繁体并注入逐字绑定粤拼 Ruby；不符合中文行条件或无任何注音命中时返回 null
    fun applyToLine(line: LyricLine, showTone: Boolean): LyricLine? =
        applyToLine(line, showTone, defaultTrie, defaultS2Hk)

    internal fun applyToLine(
        line: LyricLine,
        showTone: Boolean,
        trie: JyutpingTrie,
        s2hk: S2HkTrie = defaultS2Hk
    ): LyricLine? {
        if (!shouldAnnotateLine(line)) return null
        val traditionalText = s2hk.convert(line.text)
        val effectiveText = if (traditionalText.length == line.text.length) traditionalText else line.text
        val tokens = trie.annotate(effectiveText)
        if (tokens.none { it.rawJyutping != null }) return null

        if (line.words.isEmpty()) {
            val words = buildPlainRubyWords(tokens, showTone)
            return if (words.any { it.ruby.isNotEmpty() }) {
                line.copy(text = effectiveText, words = words)
            } else {
                null
            }
        }

        val annotatedWords = buildKaraokeRubyWords(line, tokens, showTone)
        return if (annotatedWords.any { it.ruby.isNotEmpty() }) {
            line.copy(text = effectiveText, words = annotatedWords)
        } else {
            null
        }
    }

    // 普通 LRC 行：每个带粤拼的汉字独立成一个 WordInfo 单元，连续非注音拉丁词保持整体不拆断
    private fun buildPlainRubyWords(tokens: List<JyutpingToken>, showTone: Boolean): List<WordInfo> {
        val result = ArrayList<WordInfo>(tokens.size)
        val plainBuffer = StringBuilder()

        fun flushPlain() {
            if (plainBuffer.isNotEmpty()) {
                result.add(WordInfo(text = plainBuffer.toString(), startOffsetMs = 0L, durationMs = 0L))
                plainBuffer.clear()
            }
        }

        for (token in tokens) {
            val raw = token.rawJyutping
            if (raw != null) {
                flushPlain()
                val formatted = formatSyllable(raw, showTone)
                result.add(
                    WordInfo(
                        text = token.text,
                        startOffsetMs = 0L,
                        durationMs = 0L,
                        ruby = listOf(RubySegment(formatted, 0L, 0L))
                    )
                )
            } else {
                plainBuffer.append(token.text)
            }
        }
        flushPlain()
        return result
    }

    // 逐字歌词行：先在整行文本做词组消歧，再按各 WordInfo 范围映射回单字单元并按可见片均分时间窗
    private fun buildKaraokeRubyWords(
        line: LyricLine,
        tokens: List<JyutpingToken>,
        showTone: Boolean
    ): List<WordInfo> {
        val result = ArrayList<WordInfo>(tokens.size)
        val textLength = line.text.length
        var searchIndex = 0

        for (word in line.words) {
            val foundStart = line.text.indexOf(word.text, searchIndex)
            val wordStartIdx: Int
            val wordEndIdx: Int
            if (foundStart != -1) {
                wordStartIdx = foundStart
                wordEndIdx = foundStart + word.text.length
                searchIndex = wordEndIdx
            } else {
                wordStartIdx = searchIndex
                wordEndIdx = (searchIndex + word.text.length).coerceAtMost(textLength)
                searchIndex = wordEndIdx
            }

            val wordTokens = tokens.filter { it.startIndex >= wordStartIdx && it.endIndex <= wordEndIdx }
            if (wordTokens.isEmpty() || wordTokens.none { it.rawJyutping != null }) {
                result.add(word)
                continue
            }

            // 将一个可能含多字的 WordInfo 拆为“单个注音汉字”与“连续非注音片段”，保持空白与标点边界
            val pieces = mutableListOf<Pair<String, String?>>()
            val plainBuffer = StringBuilder()
            fun flushPlain() {
                if (plainBuffer.isNotEmpty()) {
                    pieces.add(plainBuffer.toString() to null)
                    plainBuffer.clear()
                }
            }
            for (token in wordTokens) {
                if (token.rawJyutping != null) {
                    flushPlain()
                    pieces.add(token.text to formatSyllable(token.rawJyutping, showTone))
                } else {
                    plainBuffer.append(token.text)
                }
            }
            flushPlain()

            val visibleCount = pieces.count { (text, _) -> text.any { !it.isWhitespace() } }.coerceAtLeast(1)
            val wordStartMs = word.startOffsetMs
            val wordDurationMs = word.durationMs.coerceAtLeast(0L)
            val wordEndMs = wordStartMs + wordDurationMs
            var visibleIdx = 0

            for ((pieceText, rubyText) in pieces) {
                val isWs = pieceText.all(Char::isWhitespace)
                val segStart: Long
                val segEnd: Long
                if (isWs) {
                    segStart = wordStartMs + (wordDurationMs * visibleIdx) / visibleCount
                    segEnd = segStart
                } else {
                    segStart = wordStartMs + (wordDurationMs * visibleIdx) / visibleCount
                    visibleIdx++
                    segEnd = if (visibleIdx == visibleCount) {
                        wordEndMs
                    } else {
                        wordStartMs + (wordDurationMs * visibleIdx) / visibleCount
                    }
                }
                val segDuration = (segEnd - segStart).coerceAtLeast(0L)
                val ruby = if (rubyText != null) {
                    listOf(RubySegment(rubyText, segStart, segDuration))
                } else {
                    emptyList()
                }
                result.add(
                    WordInfo(
                        text = pieceText,
                        startOffsetMs = segStart,
                        durationMs = segDuration,
                        ruby = ruby
                    )
                )
            }
        }
        return result
    }

    internal fun parseTrie(s: String): JyutpingTrie {
        if (s.length < 2) return JyutpingTrie.EMPTY
        val syllableCache = arrayOfNulls<String>(ONSET.size * 402)
        fun decodeSyllable(code: Int): String {
            if (code !in syllableCache.indices) return ""
            syllableCache[code]?.let { return it }
            val onsetId = code / 402
            val rhymeId = (code % 402) / 6
            val toneId = code % 6
            val rhyme = if (rhymeId >= 54) {
                RHYME[rhymeId - 54]
            } else {
                NUCLEUS[rhymeId / 9] + CODA[rhymeId % 9]
            }
            val decoded = ONSET[onsetId] + rhyme + (toneId + 1)
            syllableCache[code] = decoded
            return decoded
        }

        val root = TrieNode()
        val nodeStack = ArrayList<TrieNode>(16).apply { add(root) }
        val depthStack = ArrayList<Int>(16).apply { add(0) }
        var i = 1
        val len = s.length

        while (nodeStack.isNotEmpty() && i < len) {
            var p = nodeStack[nodeStack.lastIndex]
            var d = depthStack[depthStack.lastIndex]

            while (i < len) {
                val cp = Character.codePointAt(s, i)
                if (cp < 256) break
                p = p.getOrCreateChild(cp)
                i += Character.charCount(cp)
                d++
            }

            var firstEntry: Array<String>? = null
            while (i < len && s[i].code < 123) {
                var c = 0
                val isPrimary = firstEntry == null
                val entry = if (isPrimary) Array(d) { "" } else null
                var multiBuf: StringBuilder? = null
                while (c < d && i + 1 < len) {
                    val code = (s[i].code - 33) * 90 + (s[i + 1].code - 33)
                    i += 2
                    val hasTilde = i < len && s[i] == '~'
                    if (isPrimary && entry != null) {
                        val syl = decodeSyllable(code)
                        if (hasTilde) {
                            if (multiBuf == null) multiBuf = StringBuilder(syl)
                            else multiBuf.append(' ').append(syl)
                        } else if (multiBuf != null) {
                            multiBuf.append(' ').append(syl)
                            entry[c] = multiBuf.toString()
                            multiBuf = null
                        } else {
                            entry[c] = syl
                        }
                    }
                    if (hasTilde) {
                        i++
                    } else {
                        c++
                    }
                }
                if (isPrimary) firstEntry = entry
            }
            if (firstEntry != null) {
                p.primary = firstEntry
            }

            if (i < len) {
                when (s[i]) {
                    '{' -> {
                        i++
                        nodeStack.add(p)
                        depthStack.add(d)
                    }
                    '}' -> {
                        i++
                        nodeStack.removeAt(nodeStack.lastIndex)
                        depthStack.removeAt(depthStack.lastIndex)
                    }
                }
            }
        }
        for ((cp, reading) in SIMPLIFIED_HOMOGRAPH_OVERRIDES) {
            root.getChild(cp)?.primary = arrayOf(reading)
        }
        return JyutpingTrie(root)
    }

    internal fun parseS2Hk(raw: String): S2HkTrie {
        if (raw.isEmpty()) return S2HkTrie.EMPTY
        val charMap = HashMap<Int, Int>(4096)
        val root = S2HkNode()
        var lineStart = 0
        val len = raw.length
        while (lineStart < len) {
            var lineEnd = raw.indexOf('\n', lineStart)
            if (lineEnd == -1) lineEnd = len
            val trimmedEnd = if (lineEnd > lineStart && raw[lineEnd - 1] == '\r') lineEnd - 1 else lineEnd
            val tabIdx = raw.indexOf('\t', lineStart)
            if (tabIdx in (lineStart + 1) until trimmedEnd) {
                val src = raw.substring(lineStart, tabIdx)
                val dst = raw.substring(tabIdx + 1, trimmedEnd)
                if (src.length == dst.length) {
                    val firstCp = Character.codePointAt(src, 0)
                    if (Character.charCount(firstCp) == src.length) {
                        charMap[firstCp] = Character.codePointAt(dst, 0)
                    } else {
                        var node = root
                        var idx = 0
                        while (idx < src.length) {
                            val cp = Character.codePointAt(src, idx)
                            node = node.getOrCreateChild(cp)
                            idx += Character.charCount(cp)
                        }
                        node.replacement = dst
                    }
                }
            }
            lineStart = lineEnd + 1
        }
        return S2HkTrie(charMap, root)
    }

    private fun isHanzi(cp: Int): Boolean = Character.isIdeographic(cp)

    private fun isJapaneseKana(cp: Int): Boolean =
        cp in 0x3040..0x309F ||
            cp in 0x30A0..0x30FF ||
            cp in 0x31F0..0x31FF ||
            cp in 0xFF65..0xFF9F

    private fun isKoreanHangul(cp: Int): Boolean =
        cp in 0xAC00..0xD7AF ||
            cp in 0x1100..0x11FF ||
            cp in 0x3130..0x318F ||
            cp in 0xA960..0xA97F ||
            cp in 0xD7B0..0xD7FF
}

internal class TrieNode {
    var primary: Array<String>? = null
    private var children: HashMap<Int, TrieNode>? = null

    fun getChild(cp: Int): TrieNode? = children?.get(cp)

    fun getOrCreateChild(cp: Int): TrieNode {
        val map = children ?: HashMap<Int, TrieNode>(2).also { children = it }
        return map.getOrPut(cp) { TrieNode() }
    }
}

internal class JyutpingTrie(private val root: TrieNode) {
    fun annotate(text: String): List<JyutpingToken> {
        if (text.isEmpty()) return emptyList()
        val cps = ArrayList<Int>(text.length)
        val starts = ArrayList<Int>(text.length)
        val ends = ArrayList<Int>(text.length)
        var idx = 0
        while (idx < text.length) {
            val cp = Character.codePointAt(text, idx)
            val count = Character.charCount(cp)
            cps.add(cp)
            starts.add(idx)
            ends.add(idx + count)
            idx += count
        }

        val count = cps.size
        val result = ArrayList<JyutpingToken>(count)
        var i = 0
        while (i < count) {
            var node = root
            var bestEntry: Array<String>? = null
            var bestEnd = i
            for (j in i until count) {
                val next = node.getChild(cps[j]) ?: break
                node = next
                val v = node.primary
                if (v != null) {
                    bestEntry = v
                    bestEnd = j
                }
            }
            if (bestEntry == null) {
                result.add(JyutpingToken(text.substring(starts[i], ends[i]), starts[i], ends[i], null))
                i++
            } else {
                val base = i
                while (i <= bestEnd) {
                    val syl = bestEntry.getOrNull(i - base)?.takeIf { it.isNotEmpty() }
                    result.add(JyutpingToken(text.substring(starts[i], ends[i]), starts[i], ends[i], syl))
                    i++
                }
            }
        }
        return result
    }

    companion object {
        val EMPTY = JyutpingTrie(TrieNode())
    }
}

internal class S2HkNode {
    var replacement: String? = null
    private var children: HashMap<Int, S2HkNode>? = null

    fun getChild(cp: Int): S2HkNode? = children?.get(cp)

    fun getOrCreateChild(cp: Int): S2HkNode {
        val map = children ?: HashMap<Int, S2HkNode>(2).also { children = it }
        return map.getOrPut(cp) { S2HkNode() }
    }
}

internal class S2HkTrie(
    private val charMap: Map<Int, Int>,
    private val phraseRoot: S2HkNode
) {
    fun convert(text: String): String {
        if (text.isEmpty() || (charMap.isEmpty() && phraseRoot.getChild(Character.codePointAt(text, 0)) == null && !hasAnyPhraseMatch(text))) {
            return text
        }
        val sb = StringBuilder(text.length)
        var i = 0
        val len = text.length
        while (i < len) {
            var node = phraseRoot
            var bestReplacement: String? = null
            var bestEnd = i
            var j = i
            while (j < len) {
                val cp = Character.codePointAt(text, j)
                val next = node.getChild(cp) ?: break
                j += Character.charCount(cp)
                node = next
                val repl = node.replacement
                if (repl != null) {
                    bestReplacement = repl
                    bestEnd = j
                }
            }
            if (bestReplacement != null) {
                sb.append(bestReplacement)
                i = bestEnd
            } else {
                val cp = Character.codePointAt(text, i)
                val mapped = charMap[cp]
                if (mapped != null) {
                    sb.appendCodePoint(mapped)
                } else {
                    sb.append(text, i, i + Character.charCount(cp))
                }
                i += Character.charCount(cp)
            }
        }
        return sb.toString()
    }

    private fun hasAnyPhraseMatch(text: String): Boolean {
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            if (phraseRoot.getChild(cp) != null) return true
            i += Character.charCount(cp)
        }
        return false
    }

    companion object {
        val EMPTY = S2HkTrie(emptyMap(), S2HkNode())
    }
}
