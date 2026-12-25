package me.ash.reader.brief.ui

/**
 * Lede (audit, 25 Dec, the phone with its network off): a failure said in plain words.
 *
 * With no connection the AI card, a translation and the Add feed page showed the error as it came: "Unable to
 * resolve host "generativelanguage.googleapis.com": No address associated with hostname". A server that cannot be
 * reached now reads as a connection problem and a slow one as a time-out; any other failure keeps its own words,
 * and one with no words gets [fallback].
 */
fun Throwable.plainMessage(fallback: String = "Something went wrong"): String = when {
    isNoConnection() -> NO_CONNECTION
    isTimeout() -> TIMED_OUT
    else -> message?.takeIf { it.isNotBlank() } ?: fallback
}

const val NO_CONNECTION = "Couldn't reach the server. Check your internet connection."
const val TIMED_OUT = "The server took too long to answer. Try again."

/**
 * A failure that was kept as text (its first line reads "java.net.UnknownHostException: Unable to resolve host …"), in
 * the same plain words, without the names of the program's parts.
 */
fun plainMessageOf(report: String): String {
    var name = ""
    var words = report.lineSequence().firstOrNull().orEmpty().trim()
    // "a.b.SomeException: c.d.Other: words": the names in front come off, one after another.
    while (true) {
        val part = Regex("^(?:[A-Za-z_$][\\w$]*\\.)+([A-Za-z_$][\\w$]*)(?::\\s*|$)").find(words) ?: break
        name = part.groupValues[1]
        words = words.substring(part.range.last + 1)
        if (name in NO_ROUTE || name == "SocketTimeoutException") break
    }
    return when {
        name in NO_ROUTE || words.startsWith("Unable to resolve host") -> NO_CONNECTION
        name == "SocketTimeoutException" -> TIMED_OUT
        words.isNotBlank() -> words
        else -> "Something went wrong"
    }
}

private val NO_ROUTE = setOf("UnknownHostException", "ConnectException", "NoRouteToHostException")

/** The server's name could not be found or no route leads to it: what a phone with no network gives. */
fun Throwable.isNoConnection(): Boolean = chain().any { e ->
    e is java.net.UnknownHostException || e is java.net.ConnectException || e is java.net.NoRouteToHostException ||
        e.message.orEmpty().let { m ->
            m.startsWith("Unable to resolve host") || "No address associated with hostname" in m || "Network is unreachable" in m || "ENETUNREACH" in m
        }
}

internal fun Throwable.isTimeout(): Boolean = chain().any { it is java.net.SocketTimeoutException }

/** This failure and what caused it, a few steps down (a cause can point back at itself). */
private fun Throwable.chain(): Sequence<Throwable> = generateSequence(this) { it.cause }.take(8)
