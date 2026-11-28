package com.yk.clash

import android.content.Context

object NetworkSettings {
    const val DEFAULT_MTU = 9000
    const val MIN_MTU = 1280
    const val MAX_MTU = 65535

    data class ProfileSwitches(val ipv6: Boolean, val quic: Boolean)

    fun mtu(context: Context): Int = context.getSharedPreferences("network", Context.MODE_PRIVATE)
        .getInt("mtu", DEFAULT_MTU).coerceIn(MIN_MTU, MAX_MTU)

    /** Reads top-level `ipv6` and `quic`/`allow-quic`/`allow_quic` without loading the native library. */
    fun readProfileSwitches(yaml: String): ProfileSwitches {
        var ipv6 = false
        var quic: Boolean? = null
        var allowQuic: Boolean? = null
        var allowQuicUnderscore: Boolean? = null
        val content = yaml.removePrefix("\uFEFF")
        for (rawLine in content.lineSequence()) {
            val line = rawLine.trimEnd('\r')
            if (line.isEmpty() || line[0].isWhitespace() || line.startsWith("#")) continue
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val key = unquote(line.substring(0, colon).trim())
            if (key !in setOf("ipv6", "quic", "allow-quic", "allow_quic")) continue
            val parsed = parseBooleanScalar(line.substring(colon + 1)) ?: continue
            when (key) {
                "ipv6" -> ipv6 = parsed
                "quic" -> quic = parsed
                "allow-quic" -> allowQuic = parsed
                "allow_quic" -> allowQuicUnderscore = parsed
            }
        }
        return ProfileSwitches(ipv6 = ipv6, quic = quic ?: allowQuic ?: allowQuicUnderscore ?: true)
    }

    private fun unquote(token: String): String =
        if (token.length >= 2 && ((token.startsWith('"') && token.endsWith('"')) || (token.startsWith('\'') && token.endsWith('\'')))) {
            token.substring(1, token.length - 1)
        } else {
            token
        }

    private fun parseBooleanScalar(rawValue: String): Boolean? {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return null
        val unquoted = if (trimmed.startsWith('"') || trimmed.startsWith('\'')) {
            val quote = trimmed[0]
            val closing = trimmed.indexOf(quote, startIndex = 1)
            if (closing <= 0) return null
            trimmed.substring(1, closing).trim()
        } else {
            stripInlineComment(trimmed).trim()
        }
        return when {
            unquoted.equals("true", ignoreCase = true) -> true
            unquoted.equals("false", ignoreCase = true) -> false
            else -> null
        }
    }

    private fun stripInlineComment(value: String): String {
        for (i in value.indices) {
            if (value[i] == '#' && (i == 0 || value[i - 1].isWhitespace())) {
                return value.substring(0, i)
            }
        }
        return value
    }
}
