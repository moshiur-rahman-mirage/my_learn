package com.mylearn.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.data.repo.MatchedIn
import com.mylearn.tracker.data.repo.SearchHit
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo

/** One search result: a topic or note, where it lives, and the matching words highlighted (SearchHitRow.tsx). */
@Composable
fun SearchHitRow(hit: SearchHit) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.99f)
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.border, shape)
            .clickable(interaction, null, role = Role.Button) { navigator.go(Routes.item(hit.itemId)) }
            .padding(Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        PlanCover(hit.planName, 34.dp, 46.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                if (hit.checkable) {
                    Icon(if (hit.completed) "checkmark-circle" else "ellipse-outline", 16.dp, if (hit.completed) c.done else c.faint)
                }
                Text(hit.name, style = Tomo.type.bookTitle.copy(fontSize = 15.sp, lineHeight = 20.sp), color = c.text)
            }
            Text(
                (listOf(hit.planName) + hit.path).joinToString(" › ") + if (hit.planArchived) " · archived" else "",
                style = Tomo.type.caption,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hit.snippet.isNotEmpty()) {
                val text = buildAnnotatedString {
                    if (hit.matchedIn == MatchedIn.NOTE) withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append("note: ") }
                    hit.snippet.forEach { s ->
                        if (s.hit) {
                            withStyle(SpanStyle(color = c.text, fontWeight = FontWeight.Bold, background = c.chipOn)) { append(s.text) }
                        } else {
                            append(s.text)
                        }
                    }
                }
                Text(text, color = c.muted, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
