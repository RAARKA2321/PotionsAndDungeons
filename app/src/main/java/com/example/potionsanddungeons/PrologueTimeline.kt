package com.example.potionsanddungeons

internal data class PrologueCaption(val start: Int, val end: Int, val speaker: String, val text: String)
internal data class PrologueChapter(val start: Int, val title: String)

internal class PrologueTimeline(
    val fps: Int, val frames: Int, val captions: List<PrologueCaption>, val chapters: List<PrologueChapter>,
) {
    init {
        require(fps in 1..60 && frames in 1..20_000)
        require(chapters.firstOrNull()?.start == 0)
        require(chapters.all { it.start in 0 until frames } && chapters.zipWithNext().all { (a, b) -> a.start < b.start })
        require(captions.all { it.start >= 0 && it.end > it.start && it.end <= frames && it.text.isNotBlank() })
        require(captions.zipWithNext().all { (a, b) -> a.end <= b.start })
    }
    val durationNanos: Long get() = frames * 1_000_000_000L / fps
    fun frameAt(nanos: Long): Int = (nanos.coerceIn(0L, durationNanos) * fps / 1_000_000_000L)
        .toInt().coerceAtMost(frames - 1)
    fun captionAt(frame: Int): PrologueCaption? = captions.firstOrNull { frame >= it.start && frame < it.end }
    fun chapterAt(frame: Int): PrologueChapter = chapters.last { it.start <= frame.coerceAtLeast(0) }

    companion object {
        fun parse(lines: List<String>): PrologueTimeline {
            val header = lines.first().split('\t')
            require(header.size == 3 && header[0] == "PDP1")
            val chapters = mutableListOf<PrologueChapter>()
            val captions = mutableListOf<PrologueCaption>()
            for (row in lines.drop(1).filter(String::isNotBlank)) {
                val p = row.split('\t', limit = 5)
                when (p[0]) {
                    "chapter" -> chapters += PrologueChapter(p[1].toInt(), p[2])
                    "caption" -> captions += PrologueCaption(p[1].toInt(), p[2].toInt(), p[3], p[4])
                    else -> error("Unknown prologue cue")
                }
            }
            return PrologueTimeline(header[1].toInt(), header[2].toInt(), captions, chapters)
        }
    }
}
