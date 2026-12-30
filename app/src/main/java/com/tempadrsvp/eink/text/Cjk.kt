package com.tempadrsvp.eink.text

/** Han and CJK punctuation checks shared by parsing, RSVP, and covers. */
object Cjk {
    fun isIdeograph(ch: Char): Boolean {
        val code = ch.code
        return code in 0x3400..0x4DBF ||
            code in 0x4E00..0x9FFF ||
            code in 0xF900..0xFAFF ||
            code in 0x20000..0x2A6DF
    }

    fun isPunctuation(ch: Char): Boolean = ch in PUNCTUATION

    fun isCjkMark(ch: Char): Boolean = isIdeograph(ch) || isPunctuation(ch) || ch in FULLWIDTH

    fun contains(text: String): Boolean = text.any { isIdeograph(it) }

    fun containsMark(text: String): Boolean = text.any { isCjkMark(it) }

    fun isSentencePunctuation(ch: Char): Boolean = ch in SENTENCE

    fun isClausePunctuation(ch: Char): Boolean = ch in CLAUSE

    private val SENTENCE = setOf('。', '！', '？', '．')
    private val CLAUSE = setOf('，', '、', '；', '：', '—', '～')
    private val PUNCTUATION = SENTENCE + CLAUSE + setOf(
        '「', '」', '『', '』', '（', '）', '《', '》', '〈', '〉',
        '【', '】', '〔', '〕', '“', '”', '‘', '’', '…', '·', '｜'
    )
    private val FULLWIDTH = ('\uFF01'..'\uFF5E').toSet()
}
