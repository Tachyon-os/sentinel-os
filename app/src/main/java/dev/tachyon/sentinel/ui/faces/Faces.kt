package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.Settings

/** The 300 dp clock area. Tapping it opens the quick config. */
@Composable
fun ClockFace(state: ClockState, s: Settings, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(300.dp).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Clock settings", role = Role.Button, onClick = onClick),
    ) {
        when (s.face) {
            Face.ORBIT -> OrbitFace(state, s)
            Face.DIAL -> DialFace(state, s)
            Face.BLOCK -> BlockFace(state, s)
            Face.MIN -> MinFace(state, s)
            Face.RADAR -> RadarFace(state, s)
            Face.TAPE -> TapeFace(state, s)
            Face.ARCS -> ArcsFace(state, s)
        }
    }
}
