package com.mylearn.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.text.NumberFormat

/** "Syncing… 2,000 received" while a sync runs, so growing totals make sense (SyncBanner.tsx). */
@Composable
fun SyncBanner() {
    val sync by SyncController.sync.collectAsStateWithLifecycle()
    if (!sync.running) return
    val c = Tomo.colors
    val progress = sync.progress
    val n = NumberFormat.getIntegerInstance()
    val received = progress?.received ?: 0
    val toSend = progress?.toSend ?: 0
    val sent = progress?.sent ?: 0
    val pushing = toSend > 0 && (progress?.pages ?: 0) == 0
    val detail = when {
        pushing -> "Sending ${n.format(sent)} of ${n.format(toSend)} changes"

        progress != null -> "${n.format(received)} changes received · page ${progress.pages}" +
            if (progress.more) " · more pages coming" else ""

        else -> "Contacting your computer…"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .background(c.chipOn, RoundedCornerShape(Tomo.design.radius.md.dp))
            .padding(Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        if (pushing) {
            ProgressRing(sent.toFloat() / toSend, "Sending changes to your computer")
        } else {
            CircularProgressIndicator(Modifier.size(22.dp), color = c.primary, strokeWidth = 2.5.dp)
        }
        Text(detail, Modifier.weight(1f), color = c.text)
    }
}
