package dev.tachyon.sentinel.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.system.AccessCard
import dev.tachyon.sentinel.system.ScreenLock
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** Explains a special access before sending the user to the system screen that grants it. */
@Composable
fun AccessSheet(card: AccessCard, onGrant: () -> Unit, onAppInfo: () -> Unit, onClose: () -> Unit) {
    val t = LocalTokens.current
    val (title, why, where) = when (card) {
        AccessCard.SIGNALS -> Triple("ENABLE SIGNALS", "NOTIFICATION ACCESS LETS SENTINEL SHOW YOUR NOTIFICATIONS, THE NOTIF COUNT AND RED DOTS ON APPS. NOTHING LEAVES YOUR PHONE.",
            "TURN ON SENTINEL OS IN THE LIST THAT OPENS")
        AccessCard.LOCK -> Triple("ENABLE SCREEN LOCK", "TO LOCK THE SCREEN WITH A GESTURE, ANDROID REQUIRES AN ACCESSIBILITY SERVICE. SENTINEL'S ONLY LOCKS THE SCREEN AND READS NOTHING.",
            "OPEN INSTALLED APPS › SENTINEL SCREEN LOCK › TURN IT ON")
        AccessCard.SHIZUKU -> Triple("LOCK WITH SHIZUKU", "SHIZUKU LETS SENTINEL PRESS THE POWER KEY FOR YOU. NO ACCESSIBILITY SERVICE STAYS ON, SO BANK APPS OPEN AS USUAL.",
            if (ScreenLock.shizukuRunning()) "TAP ALLOW, THEN SAY YES IN SHIZUKU'S PROMPT" else "INSTALL AND START THE SHIZUKU APP, THEN TRY THE GESTURE AGAIN")
        AccessCard.ON_DEMAND -> Triple("LOCK WITHOUT A SERVICE", "SENTINEL TURNS ITS LOCK SERVICE ON ONLY FOR THE MOMENT IT LOCKS, THEN OFF, SO BANK APPS NEVER SEE IT. ANDROID WANTS ONE COMMAND FIRST.",
            if (ScreenLock.shizukuReady()) "SHIZUKU CAN RUN THAT COMMAND FOR YOU" else "RUN THIS ONCE FROM A COMPUTER WITH THE PHONE PLUGGED IN")
    }
    val primary = when (card) {
        AccessCard.SHIZUKU -> if (ScreenLock.shizukuRunning()) "ALLOW" else "GET SHIZUKU"
        AccessCard.ON_DEMAND -> if (ScreenLock.shizukuReady()) "GRANT WITH SHIZUKU" else "COPY COMMAND"
        else -> "OPEN SETTING"
    }
    Sheet(onClose, edge = LocalAccent.current) {
        HudText(title, size = 15.sp, display = true, spacing = 0.08.em)
        HudText(why, size = 11.sp, color = t.soft, spacing = 0.06.em, maxLines = 5)
        HudText(where, size = 10.sp, color = t.dim, spacing = 0.15.em, maxLines = 4)
        if (card == AccessCard.ON_DEMAND && !ScreenLock.shizukuReady()) HudText(ScreenLock.GRANT, size = 9.sp, spacing = 0.02.em, maxLines = 3, raw = true)
        if (card == AccessCard.LOCK || card == AccessCard.SIGNALS) HudText("SWITCH GREYED OUT? ANDROID BLOCKS THIS FOR APPS INSTALLED FROM AN APK: OPEN APP INFO › ⋮ › ALLOW RESTRICTED SETTINGS, THEN TRY AGAIN", size = 10.sp, color = t.mute, spacing = 0.1.em, maxLines = 4)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            HudButton(onGrant, Modifier.weight(1.4f).height(44.dp).background(t.fg)) { HudText(primary, size = 10.sp, color = t.bg, spacing = 0.2.em) }
            HudButton(onAppInfo, Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f))) { HudText("APP INFO", size = 10.sp, spacing = 0.2.em) }
            HudButton(onClose, Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f))) { HudText("LATER", size = 10.sp, spacing = 0.2.em) }
        }
    }
}
