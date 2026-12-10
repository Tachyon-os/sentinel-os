package dev.tachyon.sentinel.data

/** Icons: Sentinel's monochrome look, or each app's own colors. */
enum class IconStyle { MONO, COLOR }

/** "ComponentInfo{pkg/activity}" from an icon pack's appfilter to "pkg/activity"; null for anything else. */
fun componentOf(raw: String): String? =
    raw.trim().takeIf { it.startsWith("ComponentInfo{") && it.endsWith("}") }?.removePrefix("ComponentInfo{")?.removeSuffix("}")?.takeIf { '/' in it }
