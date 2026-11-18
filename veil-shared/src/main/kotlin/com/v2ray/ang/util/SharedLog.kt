package com.v2ray.ang.util

/**
 * Logging seam for shared code. The Android app points [sink] at its LogUtil,
 * other frontends fall back to stderr; shared code cannot use android.util.Log.
 */
object SharedLog {
    var sink: ((level: String, tag: String, message: String, error: Throwable?) -> Unit)? = null

    fun w(tag: String, message: String) = emit("W", tag, message, null)

    fun i(tag: String, message: String) = emit("I", tag, message, null)

    fun d(tag: String, message: String) = emit("D", tag, message, null)

    fun e(tag: String, message: String, error: Throwable? = null) = emit("E", tag, message, error)

    private fun emit(level: String, tag: String, message: String, error: Throwable?) {
        val target = sink
        if (target != null) {
            target(level, tag, message, error)
            return
        }
        System.err.println("$level/$tag: $message")
        error?.printStackTrace()
    }
}
