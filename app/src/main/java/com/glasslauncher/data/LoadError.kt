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
}
