package dev.tachyon.sentinel.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/** Icons: Sentinel's monochrome look, or each app's own colors. */
enum class IconStyle { MONO, COLOR, THEMED }

/** Where the line icons come from: Sentinel's own, one of Keyline's four styles (Keyline Icons, MIT), Streamline Core's three (CC BY 4.0) or Hugeicons' stroke rounded (MIT). */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class UiIcons(val folder: String) {
    @JsonNames("TODAY") SENTINEL(""), STROKE("stroke"), TWO_TONE("two-tone"), DUOTONE("duotone"), FILL("fill"),
    CORE_LINE("core-line"), CORE_REMIX("core-remix"), CORE_SOLID("core-solid"), HUGE("huge"),
    SOLAR_LINEAR("solar-linear"), SOLAR_LINE_DUOTONE("solar-line-duotone"), SOLAR_BROKEN("solar-broken"), SOLAR_OUTLINE("solar-outline"),
    SOLAR_BOLD("solar-bold"), SOLAR_BOLD_DUOTONE("solar-bold-duotone"), TABLER_OUTLINE("tabler"), TABLER_FILLED("tabler-filled");
    /** Streamline Core's styles. */
    val core get() = name.startsWith("CORE_")
    /** Sets with no sharp corners of their own: Streamline Core, Hugeicons, Solar and Tabler. */
    /** The same set's solid style, for a mark that fills in when on: a starred app's star. */
    val solid get() = when { core -> CORE_SOLID; folder.startsWith("solar") -> SOLAR_BOLD; folder.startsWith("tabler") -> TABLER_FILLED; else -> FILL }
    val ownCorners get() = core || this == HUGE || folder.startsWith("solar") || folder.startsWith("tabler")
    /** The set's name, then the style's: "CORE LINE", "SOLAR LINE-DUOTONE"; Keyline's styles go by the style alone. */
    val label get() = if (this == HUGE) "HUGEICONS" else if (ownCorners) name.replaceFirst('_', ' ').replace('_', '-') else name.replace('_', '-')
}

/** A hand-picked icon, stored per app as "pack/drawable". */
fun iconRef(pack: String, drawable: String) = "$pack/$drawable"

fun parseIconRef(ref: String): Pair<String, String>? = ref.split('/', limit = 2).takeIf { it.size == 2 && it.all(String::isNotBlank) }?.let { it[0] to it[1] }

/** "ComponentInfo{pkg/activity}" from an icon pack's appfilter to "pkg/activity"; null for anything else. */
fun componentOf(raw: String): String? =
    raw.trim().takeIf { it.startsWith("ComponentInfo{") && it.endsWith("}") }?.removePrefix("ComponentInfo{")?.removeSuffix("}")?.takeIf { '/' in it }
