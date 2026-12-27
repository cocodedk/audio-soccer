package dk.cocode.soccer.core.input

// The finger on the shot button, which kicks when it lifts (#214). The time is the phone's own of the touches, however late they arrive.
class ShotHold {
    private var finger: Touch? = null

    fun land(t: Touch) {
        finger = t
    }

    // How many ms the finger held the button, when this event lifts it. A finger the phone takes away does not kick.
    fun on(phase: Phase, t: Touch): Long? {
        val landed = finger?.takeIf { it.id == t.id && phase != Phase.MOVE } ?: return null
        reset()
        return if (phase == Phase.UP) t.tMs - landed.tMs else null
    }

    fun reset() {
        finger = null
    }
}
