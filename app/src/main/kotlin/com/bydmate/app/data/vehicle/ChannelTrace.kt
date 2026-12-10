package com.bydmate.app.data.vehicle

/**
 * The last lines the wiper, rear seat and climate-button paths logged, kept in memory for the
 * temporary «Журнал» in Diagnostics (BYD Friend 2.0.2): what was sent, what the car read before
 * and after, the verdict. Lost on restart; nothing is written anywhere.
 */
object ChannelTrace {
    private const val KEEP = 40

    data class Line(val ts: Long, val text: String)

    private val lines = ArrayDeque<Line>()

    @Synchronized
    fun add(text: String) {
        lines.addFirst(Line(System.currentTimeMillis(), text))
        while (lines.size > KEEP) lines.removeLast()
    }

    /** Newest first. */
    @Synchronized
    fun snapshot(): List<Line> = lines.toList()
}
