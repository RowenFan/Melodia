package com.lin0721.linmusic.core.player.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JyutpingConverterTest {

    @Test
    fun `标准粤拼转换支持简繁体并保留闭口入声与长短元音`() {
        val simplified = JyutpingConverter.annotate("原谅我这一生不羁放纵爱自由")
        val traditional = JyutpingConverter.annotate("原諒我這一生不羈放縱愛自由")
        assertEquals(
            listOf("jyun4", "loeng6", "ngo5", "ze5", "jat1", "sang1", "bat1", "gei1", "fong3", "zung3", "oi3", "zi6", "jau4"),
            simplified.map { it.rawJyutping }
        )
        assertEquals(simplified.map { it.rawJyutping }, traditional.map { it.rawJyutping })

        // 闭口 -m、入声 -p/-t/-k、长短 aa/a、oe/eo/yu 校验
        val chorus = JyutpingConverter.annotate("谁知我心 讲不出再见 喜欢你")
            .filter { it.rawJyutping != null }
            .associate { it.text to it.rawJyutping }
        assertEquals("seoi4", chorus["谁"])
        assertEquals("sam1", chorus["心"])
        assertEquals("bat1", chorus["不"])
        assertEquals("ceot1", chorus["出"])
        assertEquals("hei2", chorus["喜"])
        assertEquals("fun1", chorus["欢"])
        assertEquals("nei5", chorus["你"])
    }

    @Test
    fun `词组最长匹配可正确消歧多音字`() {
        val music = JyutpingConverter.annotate("音乐").map { it.rawJyutping }
        val happy = JyutpingConverter.annotate("快乐").map { it.rawJyutping }
        assertEquals(listOf("jam1", "ngok6"), music)
        assertEquals(listOf("faai3", "lok6"), happy)

        val important = JyutpingConverter.annotate("重要").map { it.rawJyutping }
        val restart = JyutpingConverter.annotate("重新").map { it.rawJyutping }
        assertEquals(listOf("zung6", "jiu3"), important)
        assertEquals(listOf("cung4", "san1"), restart)

        val sleep = JyutpingConverter.annotate("睡觉").map { it.rawJyutping }
        val feel = JyutpingConverter.annotate("觉得").map { it.rawJyutping }
        assertEquals(listOf("seoi6", "gaau3"), sleep)
        assertEquals(listOf("gok3", "dak1"), feel)
    }

    @Test
    fun `声调显隐与闭口入声尾音定位正确`() {
        assertEquals("sam1", JyutpingConverter.formatSyllable("sam1", showTone = true))
        assertEquals("sam", JyutpingConverter.formatSyllable("sam1", showTone = false))
        assertEquals("ceot", JyutpingConverter.formatSyllable("ceot1", showTone = false))
        assertEquals("m", JyutpingConverter.formatSyllable("m4", showTone = false))

        assertEquals(listOf(2..2), JyutpingConverter.checkedCodaRanges("sam1"))
        assertEquals(listOf(2..2), JyutpingConverter.checkedCodaRanges("sam"))
        assertEquals(listOf(2..2), JyutpingConverter.checkedCodaRanges("sap6"))
        assertEquals(listOf(3..3), JyutpingConverter.checkedCodaRanges("ceot1"))
        assertEquals(listOf(2..2), JyutpingConverter.checkedCodaRanges("sik1"))
        assertEquals(listOf(0..0), JyutpingConverter.checkedCodaRanges("m4"))
        assertEquals(listOf(0..0), JyutpingConverter.checkedCodaRanges("m"))
        assertTrue(JyutpingConverter.checkedCodaRanges("hoeng1").isEmpty())
        assertTrue(JyutpingConverter.checkedCodaRanges("fun1").isEmpty())
        assertTrue(JyutpingConverter.checkedCodaRanges("hei2").isEmpty())
    }

    @Test
    fun `仅对中文歌词行生效并跳过英日韩外文行`() {
        assertTrue(JyutpingConverter.isChineseLyricLine("喜欢你 那双眼动人"))
        assertTrue(JyutpingConverter.isChineseLyricLine("Baby 我爱你"))
        assertFalse(JyutpingConverter.isChineseLyricLine("Slurring words, we speak in cursive"))
        assertFalse(JyutpingConverter.isChineseLyricLine("嗚呼 華のように鮮やかに さあ"))
        assertFalse(JyutpingConverter.isChineseLyricLine("사랑해요 我的"))
        assertFalse(JyutpingConverter.isChineseLyricLine("   "))

        val japaneseSong = listOf(
            LyricLine(0L, text = "華鳥風月"),
            LyricLine(1000L, text = "嗚呼 華のように鮮やかに"),
            LyricLine(2000L, text = "嗚呼 鳥のように優雅に"),
            LyricLine(3000L, text = "正しさなんてもの")
        )
        assertFalse(JyutpingConverter.hasEligibleLines(japaneseSong))

        val cantoMixedSong = listOf(
            LyricLine(0L, text = "Let's go tonight"),
            LyricLine(1000L, text = "原谅我这一生不羁放纵爱自由"),
            LyricLine(2000L, text = "仍然自由自我 永远高唱我歌")
        )
        assertTrue(JyutpingConverter.hasEligibleLines(cantoMixedSong))
    }

    @Test
    fun `普通 LRC 与多字逐字歌词均生成逐字绑定 Ruby 且跨词保留词组消歧`() {
        val plainLrc = LyricLine(timeMs = 1000L, text = "Baby 喜欢你")
        val plainAnnotated = JyutpingConverter.applyToLine(plainLrc, showTone = false)
        assertNotNull(plainAnnotated)
        assertEquals("Baby 喜歡你", plainAnnotated!!.text)
        assertEquals(listOf("Baby ", "喜", "歡", "你"), plainAnnotated.words.map { it.text })
        assertTrue(plainAnnotated.words[0].ruby.isEmpty())
        assertEquals("hei", plainAnnotated.words[1].ruby.single().text)
        assertEquals("fun", plainAnnotated.words[2].ruby.single().text)
        assertEquals("nei", plainAnnotated.words[3].ruby.single().text)

        // 即使“音”“乐”分在两个 WordInfo 中，整行先简转港繁再词组消歧后仍正确注音为 jam1 ngok6
        val karaokeLine = LyricLine(
            timeMs = 2000L,
            durationMs = 2000L,
            text = "听音乐快乐",
            words = listOf(
                WordInfo("听", 0L, 400L),
                WordInfo("音", 400L, 400L),
                WordInfo("乐", 800L, 400L),
                WordInfo("快乐", 1200L, 800L)
            )
        )
        val karaokeAnnotated = JyutpingConverter.applyToLine(karaokeLine, showTone = true)
        assertNotNull(karaokeAnnotated)
        assertEquals("聽音樂快樂", karaokeAnnotated!!.text)
        assertEquals(listOf("聽", "音", "樂", "快", "樂"), karaokeAnnotated.words.map { it.text })
        assertEquals(
            listOf("teng1", "jam1", "ngok6", "faai3", "lok6"),
            karaokeAnnotated.words.map { it.ruby.single().text }
        )
        // 多字词“快乐”(1200..2000) 拆成两字后首尾时间戳精准衔接
        assertEquals(1200L, karaokeAnnotated.words[3].startOffsetMs)
        assertEquals(400L, karaokeAnnotated.words[3].durationMs)
        assertEquals(1600L, karaokeAnnotated.words[4].startOffsetMs)
        assertEquals(400L, karaokeAnnotated.words[4].durationMs)

        // 已有 TTML 原生 ruby 振假名的行不会被覆盖
        val nativeRubyLine = LyricLine(
            timeMs = 3000L,
            durationMs = 1000L,
            text = "夢",
            words = listOf(WordInfo("夢", 0L, 1000L, ruby = listOf(RubySegment("ゆめ", 0L, 1000L))))
        )
        assertNull(JyutpingConverter.applyToLine(nativeRubyLine, showTone = false))
    }

    @Test
    fun `简体借用古字同形字优先采用现代常用粤语读音`() {
        val lyrics = "唱着别离开我"
        assertEquals(
            listOf("coeng3", "zoek6", "bit6", "lei4", "hoi1", "ngo5"),
            JyutpingConverter.annotate(lyrics).map { it.rawJyutping }
        )

        val cases = "儿坏达胜适宁种厂医蜡袜么几样柜划涌郁会里"
        assertEquals(
            listOf(
                "ji4", "waai6", "daat6", "sing3", "sik1", "ning4", "zung2", "cong2", "ji1", "laap6",
                "mat6", "mo1", "gei2", "joeng6", "gwai6", "waak6", "jung2", "wat1", "wui5", "leoi5"
            ),
            JyutpingConverter.annotate(cases).map { it.rawJyutping }
        )
    }

    @Test
    fun `简转港繁保留词组消歧并正确识别粤语与非粤语歌曲`() {
        assertEquals("唱着別離開我", JyutpingConverter.toTraditional("唱着别离开我"))
        assertEquals("皇后以後發現頭髮裏面公里", JyutpingConverter.toTraditional("皇后以后发现头发里面公里"))

        val mandarinLyrics = listOf(
            LyricLine(timeMs = 1000L, text = "故事的小黄花"),
            LyricLine(timeMs = 2000L, text = "从出生那年就飘着")
        )
        val cantoWithRoma = listOf(
            LyricLine(timeMs = 1000L, text = "我尚在如此不知丑 唱着别离开我", roma = "ngo soeng zoi jyu ci bat zi cau")
        )
        val localCantoColloquial = listOf(
            LyricLine(timeMs = 1000L, text = "其实唔系佢嘅错"),
            LyricLine(timeMs = 2000L, text = "冇话过要走")
        )
        val japaneseWithRoma = listOf(
            LyricLine(timeMs = 1000L, text = "夢ならばどれほどよかったでしょう", roma = "yume naraba"),
            LyricLine(timeMs = 2000L, text = "未だにあなたのことを夢にみる", roma = "imadani")
        )

        // 有百科语种时严格按语种判定
        assertTrue(JyutpingConverter.isCantoneseTrack(mandarinLyrics, songLanguage = "粤语"))
        assertFalse(JyutpingConverter.isCantoneseTrack(cantoWithRoma, songLanguage = "国语"))
        assertFalse(JyutpingConverter.isCantoneseTrack(mandarinLyrics, songLanguage = "英语"))

        // 百科语种缺失时的兜底判定
        assertFalse(JyutpingConverter.isCantoneseTrack(mandarinLyrics, songLanguage = ""))
        assertTrue(JyutpingConverter.isCantoneseTrack(cantoWithRoma, songLanguage = ""))
        assertTrue(JyutpingConverter.isCantoneseTrack(mandarinLyrics, songLanguage = "", title = "浮夸 (粤语版)"))
        assertTrue(JyutpingConverter.isCantoneseTrack(localCantoColloquial, songLanguage = ""))
        assertFalse(JyutpingConverter.isCantoneseTrack(japaneseWithRoma, songLanguage = ""))
    }
}
