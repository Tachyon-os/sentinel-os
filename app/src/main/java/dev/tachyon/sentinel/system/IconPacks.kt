package dev.tachyon.sentinel.system

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import dev.tachyon.sentinel.data.componentOf
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** Icon packs made for Nova, Lawnchair and similar launchers: an appfilter maps each app to a drawable in the pack. */
object IconPacks {
    private val actions = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.teslacoilsw.launcher.THEME", "app.lawnchair.icons.THEMED_ICON")

    class Pack(val pkg: String, private val res: Resources, private val map: Map<String, String>) {
        /** Every icon the pack maps to an app, by drawable name, for the picker. */
        val names: List<String> by lazy { map.values.distinct().sorted() }

        fun icon(component: String): Drawable? = map[component]?.let(::named)
        fun named(name: String): Drawable? = res.getIdentifier(name, "drawable", pkg).takeIf { it != 0 }
            ?.let { runCatching { res.getDrawable(it, null) }.getOrNull() }
    }

    /** Installed packs as (package, name), by name. */
    fun installed(ctx: Context): List<Pair<String, String>> = ctx.packageManager.let { pm ->
        actions.flatMap { pm.queryIntentActivities(Intent(it), 0) }
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
    }

    fun load(ctx: Context, pkg: String): Pack? = runCatching {
        val res = ctx.packageManager.getResourcesForApplication(pkg)
        val id = res.getIdentifier("appfilter", "xml", pkg)
        val xml: XmlPullParser = if (id != 0) res.getXml(id)
            else XmlPullParserFactory.newInstance().newPullParser().apply { setInput(res.assets.open("appfilter.xml"), "UTF-8") }
        val map = HashMap<String, String>()
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType == XmlPullParser.START_TAG && xml.name == "item") {
                val component = componentOf(xml.getAttributeValue(null, "component").orEmpty())
                val drawable = xml.getAttributeValue(null, "drawable")
                if (component != null && drawable != null) map.putIfAbsent(component, drawable)
            }
        }
        Pack(pkg, res, map)
    }.getOrNull()
}
