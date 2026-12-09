package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mylearn.tracker.data.prefs.Accent
import com.mylearn.tracker.data.prefs.Design
import com.mylearn.tracker.data.prefs.Prefs
import com.mylearn.tracker.data.prefs.ThemeMode
import com.mylearn.tracker.domain.PlanTag
import com.mylearn.tracker.domain.Priority
import com.mylearn.tracker.domain.Progresses
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.PlanCover
import com.mylearn.tracker.ui.components.PriorityBadge
import com.mylearn.tracker.ui.components.ProgressBar
import com.mylearn.tracker.ui.components.ProgressRing
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.theme.Designs
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.TomoTheme

/**
 * Every design in light and dark, and every accent (plan P5.1): a check that the palette and the shared components
 * look right before the screens are built on them. Reached from Settings.
 */
@Composable
fun DesignPreviewScreen() {
    val base = Tomo.colors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.xl)
    ) {
        for (design in Design.entries) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text(
                    "${Designs.of(design).label} · ${Designs.of(design).blurb}",
                    Modifier.padding(horizontal = Space.lg),
                    style = Tomo.type.heading,
                    color = base.text
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Space.lg),
                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    for (theme in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
                        for (accent in Accent.entries) Sample(Prefs(theme = theme, accent = accent, design = design))
                    }
                }
            }
        }
    }
}

@Composable
private fun Sample(prefs: Prefs) {
    TomoTheme(prefs) {
        val c = Tomo.colors
        Column(
            Modifier
                .width(220.dp)
                .background(c.bg, RoundedCornerShape(Tomo.design.radius.lg.dp))
                .padding(Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Text("${prefs.accent.wire} · ${prefs.theme.wire}", style = Tomo.type.caption, color = c.muted)
            Text("Learning plan", style = Tomo.type.title, color = c.text)
            Card {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    PlanCover("System Design", 40.dp, 54.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Text("Caching", style = Tomo.type.body, color = c.text)
                        PriorityBadge(Priority.MUST)
                        ProgressBar(Progresses.of(3, 5))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                Chip("On", true, {})
                Chip(PlanTag.entries.first().label, false, {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                TomoButton("Start", {}, kind = ButtonKind.PRIMARY)
                ProgressRing(0.6f, "60 percent", size = 36.dp)
            }
            TomoButton("Delete", {}, kind = ButtonKind.DANGER)
        }
    }
}
