package com.orubus.exsnap

internal object Portal {
    private val domains = listOf("snapchat.com", "sc-cdn.net", "snap-dev.net")

    fun accepts(scheme: String?, host: String?): Boolean {
        if (!scheme.equals("https", ignoreCase = true) || host.isNullOrBlank()) return false
        val name = host.lowercase().removeSuffix(".")
        return domains.any { name == it || name.endsWith(".$it") }
    }
}
