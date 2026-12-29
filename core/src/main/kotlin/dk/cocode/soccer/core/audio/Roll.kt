package dk.cocode.soccer.core.audio

import kotlin.random.Random

private const val ROLL_RAMP_SECONDS = 0.05 // a new distance is reached this fast, with no step to hear

// The ball has small bumps, as the tester's have: each turn they knock on the floor in the same uneven order, which is what
// makes it sound like something that rolls. When in the turn each bump lands, and how hard.
private const val TURN_SECONDS = 0.4
private val BUMP_AT = doubleArrayOf(0.0, 0.12, 0.19, 0.33, 0.43, 0.58, 0.65, 0.78, 0.9)
private val BUMP_FORCE = doubleArrayOf(1.0, 0.55, 0.75, 0.45, 0.9, 0.5, 0.8, 0.4, 0.65)
private const val UNEVEN = 0.2 // no two turns are quite the same: the times and forces vary by this share

// A tone the floor rings with when it is knocked, for so many seconds, and how loud next to the others.
private class FloorTone(val hz: Double, val seconds: Double, val level: Double)

// A hard floor: what it rings with, the roll under the knocks (a trace that fills the gaps between them: the
// tester found more of it a noise, #93), the level that makes the floors as loud as each
// other and at least 50% louder than the game's other sounds (the tester, #75), and the dull
// sound's own level behind the player: makeup, or deep. turn: the seconds the ball takes to roll round once.
private class Ground(
    val tones: List<FloorTone>, val rollHz: Double, val rollLevel: Double, val level: Double, val deep: Double,
    val makeup: Double = 1.0, val turn: Double = TURN_SECONDS,
)

private val WOOD = Ground(
    listOf(FloorTone(430.0, 0.02, 0.8), FloorTone(980.0, 0.013, 0.9), FloorTone(1900.0, 0.007, 0.6)), rollHz = 650.0, rollLevel = 0.12, level = 0.265, makeup = 1.05, deep = 0.5,
)
private val TILE = Ground(
    listOf(FloorTone(760.0, 0.016, 0.8), FloorTone(2150.0, 0.012, 0.8), FloorTone(4300.0, 0.006, 0.4)), rollHz = 1100.0, rollLevel = 0.1, level = 0.265, makeup = 1.1, deep = 0.75,
)
private val GLASS = Ground(
    listOf(FloorTone(1250.0, 0.02, 0.6), FloorTone(2900.0, 0.022, 0.7), FloorTone(5200.0, 0.014, 0.35)), rollHz = 1700.0, rollLevel = 0.08, level = 0.26, makeup = 1.25, deep = 2.2,
)

// The two of the full match are told apart by their pace too: a slow, hollow one and a quick, bright one. Behind the player
// they are always deep.
private val BARREL = Ground(
    listOf(FloorTone(290.0, 0.024, 1.0), FloorTone(610.0, 0.018, 0.7)), rollHz = 400.0, rollLevel = 0.12, level = 0.3, deep = 0.36, turn = 0.56,
)
private val METAL = Ground(
    listOf(FloorTone(3600.0, 0.014, 0.8), FloorTone(6300.0, 0.012, 0.5)), rollHz = 3000.0, rollLevel = 0.07, level = 0.3, deep = 8.5, turn = 0.29,
)

// The tiles of a ball no opponent has, in the full match (#257): TILE's tones lower and slower on the left, higher and quicker on the right.
private val TILE_LEFT = Ground(
    listOf(FloorTone(600.0, 0.018, 0.6), FloorTone(1600.0, 0.015, 0.9), FloorTone(3200.0, 0.007, 0.4)), rollHz = 850.0, rollLevel = 0.1, level = 0.265, makeup = 0.92, deep = 0.65, turn = 0.52,
)
private val TILE_RIGHT = Ground(
    listOf(FloorTone(1140.0, 0.013, 0.8), FloorTone(3225.0, 0.01, 0.8), FloorTone(6450.0, 0.005, 0.4)), rollHz = 1650.0, rollLevel = 0.1, level = 0.265, makeup = 1.1, deep = 1.6, turn = 0.31,
)

// The same in glass (#268). The right one rings well above METAL, an opponent's on that side.
private val GLASS_LEFT = Ground(
    listOf(FloorTone(820.0, 0.022, 0.6), FloorTone(1870.0, 0.024, 0.7), FloorTone(3420.0, 0.015, 0.35)), rollHz = 1200.0, rollLevel = 0.08, level = 0.26, makeup = 1.0, deep = 0.92, turn = 0.52,
)
private val GLASS_RIGHT = Ground(
    listOf(FloorTone(2450.0, 0.016, 0.6), FloorTone(5000.0, 0.018, 0.7), FloorTone(8900.0, 0.01, 0.35)), rollHz = 2900.0, rollLevel = 0.08, level = 0.26, makeup = 1.9, deep = 6.2, turn = 0.31,
)

// A ball rolling on a hard floor without a gap (#87, #90), chosen by the player in place of the rattle: knocks over a trace of noise.
internal class Roll(rng: Random, val floor: Floor, val deep: Boolean) : Bed(rng, ROLL_RAMP_SECONDS, 0.0) {
    private val ground = when (floor) {
        Floor.WOOD -> WOOD
        Floor.TILE -> TILE
        Floor.GLASS -> GLASS
        Floor.BARREL -> BARREL
        Floor.METAL -> METAL
        Floor.TILE_LEFT -> TILE_LEFT
        Floor.TILE_RIGHT -> TILE_RIGHT
        Floor.GLASS_LEFT -> GLASS_LEFT
        Floor.GLASS_RIGHT -> GLASS_RIGHT
    }
    private val rings = ground.tones.map { Ring(it.hz, it.seconds) }
    private val under = Biquad(FilterType.BANDPASS, ground.rollHz, 0.7)
    private val dulling = Dulling(Dull.of(deep), if (deep) ground.deep else ground.makeup, ROLL_RAMP_SECONDS)
    private var bump = 0
    private var wait = 0 // samples to the next bump

    fun follow(gain: Double, behind: Boolean, pan: Double) {
        ramp(gain)
        dulling.behind = behind
        place(pan)
    }

    // The force of a bump that lands on this sample, 0.0 for none.
    private fun knock(): Double {
        if (wait-- > 0) return 0.0
        val next = if (bump == BUMP_AT.lastIndex) 1.0 else BUMP_AT[bump + 1]
        wait = frames((next - BUMP_AT[bump]) * ground.turn * uneven())
        val force = BUMP_FORCE[bump] * uneven()
        bump = (bump + 1) % BUMP_AT.size
        return force
    }

    private fun uneven() = 1 + UNEVEN * rng.noise()

    override fun sample(): Double {
        val force = knock()
        var s = under.process(rng.noise()) * ground.rollLevel
        for (i in rings.indices) s += rings[i].next(force) * ground.tones[i].level
        return dulling.process(s * ground.level)
    }
}
