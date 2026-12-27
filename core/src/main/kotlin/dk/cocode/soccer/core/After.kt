package dk.cocode.soccer.core

// The one after now; after the last one, the first.
fun <T> List<T>.after(now: T) = this[(indexOf(now) + 1) % size]
