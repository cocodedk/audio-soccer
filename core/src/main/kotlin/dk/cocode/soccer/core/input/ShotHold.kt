package dk.cocode.soccer.core.input

private const val HUSH_MS = 250L // a press no longer than this that cut off the voice was only meant for that

// The finger on the shot button, which kicks when it lifts (#214). The time is the phone's own of the touches, however late they arrive.
class ShotHold {
    private var finger: Touch? = null
    private var hushed = false

    // hushed: the finger cut off the start line of the round. It kicks only when it goes on holding the button.
    fun land(t: Touch, hushed: Boolean = false) {
        finger = t
        this.hushed = hushed
    }

    // How many ms the finger held the button, when this event lifts it. A finger the phone takes away does not kick.
    fun on(phase: Phase, t: Touch): Long? {
        val landed = finger?.takeIf { it.id == t.id && phase != Phase.MOVE } ?: return null
        reset()
        return (t.tMs - landed.tMs).takeIf { phase == Phase.UP && !(hushed && it <= HUSH_MS) }
    }

    fun reset() {
        finger = null
    }
}
