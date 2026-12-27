package dk.cocode.soccer.core.audio

// How dull a sound from behind the player is: the lowpass on it. LIGHT keeps the tick's 2.5 kHz tone and
// the rattle's mid grain. An opponent in the full match is DEEP, so that nobody behind is taken for one in front (the tester, #193).
internal enum class Dull(private val hz: Double) {
    LIGHT(2000.0), DEEP(700.0);

    fun filter() = Biquad(FilterType.LOWPASS, hz, 1.0)

    companion object {
        fun of(deep: Boolean) = if (deep) DEEP else LIGHT
    }
}

// Makes a steady sound dull while it is behind: it glides there and back within seconds, with no click. makeup: the dull sound's
// own level, above 1.0 to give back some of what the filter takes.
internal class Dulling(dull: Dull, private val makeup: Double, seconds: Double) {
    private val filter = dull.filter()
    private val glide = 1.0 / frames(seconds)
    private var share = 0.0 // 0 ahead, 1 behind
    var behind = false

    fun process(s: Double): Double {
        share = (share + if (behind) glide else -glide).coerceIn(0.0, 1.0)
        return s + (filter.process(s) * makeup - s) * share
    }
}
