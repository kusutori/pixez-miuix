package com.perol.pixez.shared.platform

/**
 * Cross-platform reentrant lock primitive.
 *
 * - Android/JVM: delegates to monitor lock (`synchronized`).
 * - iOS/Native: delegates to `NSRecursiveLock`.
 */
expect class PlatformLock()

expect inline fun <T> withPlatformLock(lock: PlatformLock, block: () -> T): T

internal class PlatformAtomicBoolean(initialValue: Boolean = false) {
    private val lock = PlatformLock()
    private var current: Boolean = initialValue

    var value: Boolean
        get() = withPlatformLock(lock) { current }
        set(newValue) {
            withPlatformLock(lock) { current = newValue }
        }

    fun compareAndSet(expected: Boolean, newValue: Boolean): Boolean =
        withPlatformLock(lock) {
            if (current == expected) {
                current = newValue
                true
            } else {
                false
            }
        }
}

internal class PlatformConcurrentMap<K, V> {
    private val lock = PlatformLock()
    private val delegate = HashMap<K, V>()

    operator fun get(key: K): V? = withPlatformLock(lock) { delegate[key] }

    operator fun set(key: K, value: V) {
        withPlatformLock(lock) { delegate[key] = value }
    }

    fun remove(key: K): V? = withPlatformLock(lock) { delegate.remove(key) }

    fun remove(key: K, expectedValue: V): Boolean =
        withPlatformLock(lock) {
            if (delegate[key] == expectedValue) {
                delegate.remove(key)
                true
            } else {
                false
            }
        }

    fun clear() {
        withPlatformLock(lock) { delegate.clear() }
    }
}

internal class PlatformConcurrentSet<T> {
    private val lock = PlatformLock()
    private val delegate = HashSet<T>()

    fun add(element: T): Boolean = withPlatformLock(lock) { delegate.add(element) }

    fun remove(element: T): Boolean = withPlatformLock(lock) { delegate.remove(element) }

    fun clear() {
        withPlatformLock(lock) { delegate.clear() }
    }
}
