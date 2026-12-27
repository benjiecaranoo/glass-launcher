package com.glasslauncher.data

/**
 * A short description of what went wrong. The recovery screen shows it, so a
 * screenshot tells what failed. It holds the class and the message of the error
 * and nothing else: no names of apps, no paths, nothing personal.
 */
object LoadError {

    /** Describes an error in one line, for example "IllegalStateException: no apps". */
    fun describe(error: Throwable): String {
        val type = error.javaClass.simpleName.ifBlank { "Error" }
        val message = error.message?.trim().orEmpty().ifBlank { "no message" }
        return "$type: $message"
    }
    /**
     * The first lines of the stack trace, so the place of the crash is known. Only
     * the place is kept, nothing about the user.
     */
    fun trace(error: Throwable, frames: Int = 6): String {
        val text = StringBuilder()
        var current: Throwable? = error
        var count = 0
        while (current != null && count < frames) {
            for (element in current.stackTrace) {
                if (count >= frames) break
                text.append("at ").append(element).append('\n')
                count++
            }
            current = current.cause
        }
        return text.toString().trim()
    }

}
