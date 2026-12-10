package com.mylearn.tracker.ui.homes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.ui.components.ContinueBookCard
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.ReadingMinutesCard
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlin.math.max

private val PAD = 22.dp

/** A 1dp rule above the content (the RN hairline borderTop). */
@Composable
private fun Hairline() = Box(Modifier.fillMaxWidth().height(1.dp).background(Tomo.colors.border))

/** Editorial: a huge headline, hairlines, one accent colour and no cards (ui/homes/EditorialHome.tsx). */
@Composable
fun EditorialHome(p: HomeViewProps) {
    val c = Tomo.colors
    val d = Tomo.design
    val head = Fonts.head(d.headFont)
    val navigator = LocalNavigator.current
    val s = p.stats
    val plans = p.plans
    val shelf = rememberCollapsedShelf(plans)
    val streak = s.totals.currentStreak
    val label = TextStyle(fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold, color = c.muted)
    val labelStrong = label.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)

    @Composable
    fun RowScope.Stat(value: String, name: String, accent: Boolean = false, first: Boolean = false, modifier: Modifier = Modifier) {
        Row(modifier.weight(1f).height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
            if (!first) Box(Modifier.width(1.dp).fillMaxHeight().background(c.border))
            Column(Modifier.padding(start = if (first) 0.dp else 16.dp)) {
                Text(value, fontFamily = head, fontSize = 34.sp, lineHeight = 38.sp, color = if (accent) c.primary else c.text)
                Text(name, Modifier.padding(top = 2.dp), style = label)
            }
        }
    }

    @Composable
    fun Heading(title: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) =
        HomeHeading(title, PAD, 22, actionLabel, actionSize = 12, actionWeight = FontWeight.Bold, onAction = onAction)

    @Composable
    fun Ruled(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth()) {
        Hairline()
        content()
    }

    HomeScroll(p, gap = Space.xl + 6.dp) {
        Column(Modifier.padding(horizontal = PAD), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Text(todayLabel("EEEdMMM").uppercase(), Modifier.weight(1f), style = label.copy(letterSpacing = 1.2.sp))
                Icon("flame", 13.dp, if (streak > 0) FLAME else c.faint)
                Text(
                    "$streak  ·  ${s.actionsToday}/${s.goal} today",
                    Modifier.clearAndSetSemantics { contentDescription = "$streak day streak, ${s.actionsToday} of ${s.goal} today" },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.text
                )
                GearButton(navigator, size = 36.dp)
            }
            Notices(p.error)
            Text(
                buildAnnotatedString {
                    append(if (p.last != null) "Pick up where you left off" else greeting())
                    withStyle(SpanStyle(color = c.primary)) { append(".") }
                },
                fontFamily = head,
                fontSize = 44.sp,
                lineHeight = 48.sp,
                letterSpacing = (-1).sp,
                color = c.text
            )
            Text(p.cheer, style = Tomo.type.body, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        TodayCard(p, PAD)

        p.last?.let { last ->
            Column(Modifier.padding(horizontal = PAD), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(88.dp, 120.dp).background(c.hero).padding(10.dp), contentAlignment = Alignment.BottomStart) {
                        BasicText(
                            last.planName,
                            style = TextStyle(
                                fontFamily = head,
                                fontSize = 13.sp,
                                lineHeight = 15.sp,
                                color = c.heroText,
                                hyphens = Hyphens.Auto,
                                lineBreak = LineBreak.Paragraph
                            ),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 7.8.sp, maxFontSize = 13.sp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(last.planName.uppercase(), style = labelStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            last.name,
                            Modifier.padding(top = 4.dp, bottom = if (last.hasNote) 10.dp else 0.dp),
                            fontFamily = head,
                            fontSize = 21.sp,
                            lineHeight = 26.sp,
                            color = c.text,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (last.hasNote) {
                            Box(Modifier.fillMaxWidth().height(2.dp).background(c.track)) {
                                Box(Modifier.fillMaxWidth(max(3, lastPct(last)) / 100f).height(2.dp).background(c.primary))
                            }
                            Text(
                                "${lastPct(last)}% · ${lastLeft(last)} min left",
                                Modifier.padding(top = 6.dp),
                                fontSize = 12.sp,
                                color = c.muted
                            )
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(c.primary)
                        .clickable(role = Role.Button) { navigator.openLast(last) }
                        .clearAndSetSemantics {
                            contentDescription = "Continue reading ${last.name}, ${lastPct(last)}% read"
                            role = Role.Button
                        }
                        .padding(15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Continue reading →",
                        color = c.primaryText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        letterSpacing = 0.3.sp
                    )
                }
            }
        }

        ReadingMinutesCard(padX = PAD)
        ContinueBookCard(padX = PAD)

        Row(Modifier.padding(horizontal = PAD)) {
            Stat("$streak", "DAY STREAK", first = true)
            Stat("${p.counts.minutesToday}", "MIN TODAY")
            val due = p.counts.dueCards
            Stat(
                "$due",
                "CARDS DUE",
                accent = true,
                modifier = Modifier
                    .clickable(role = Role.Button) { navigator.tab(Tab.CARDS) }
                    .clearAndSetSemantics {
                        contentDescription = "$due flashcards due, review"
                        role = Role.Button
                    }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Heading("On your shelf", if (plans.isNotEmpty()) "See all" else null) { navigator.tab(Tab.PLANS) }
            Column(Modifier.padding(horizontal = PAD)) {
                if (plans.isEmpty()) {
                    Ruled {
                        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                            EmptyShelfBody(p.paired, navigator) {
                                Text("Your shelf is empty", fontFamily = head, fontSize = 17.sp, color = c.text)
                            }
                        }
                    }
                } else {
                    shelf.shown.forEachIndexed { i, plan ->
                        Ruled(
                            Modifier
                                .clickable(role = Role.Button) { navigator.openPlan(plan) }
                                .clearAndSetSemantics {
                                    contentDescription = "${plan.name}, ${pctOf(plan)}% done"
                                    role = Role.Button
                                }
                        ) {
                            Row(
                                Modifier.padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    (i + 1).toString().padStart(2, '0'),
                                    Modifier.width(28.dp),
                                    fontFamily = head,
                                    fontSize = 20.sp,
                                    color = c.muted
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        plan.name,
                                        fontWeight = FontWeight.Bold,
                                        color = c.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("${leftOf(plan)} topics left", fontSize = 12.sp, color = c.muted)
                                }
                                Text("${pctOf(plan)}%", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = c.text)
                            }
                        }
                    }
                    Hairline()
                }
                ShelfToggle(shelf, c.primary)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading("Suggested", "More picks") { navigator.go(Routes.SHORT_READ) }
            val featured = p.featured
            Box(Modifier.padding(horizontal = PAD)) {
                if (featured != null) {
                    Ruled(
                        Modifier
                            .clickable(role = Role.Button) { navigator.openReader(featured.itemId) }
                            .clearAndSetSemantics {
                                contentDescription = "Read ${featured.name}, ${featured.minutes} minutes"
                                role = Role.Button
                            }
                    ) {
                        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${featured.planName.uppercase()} · ${featured.minutes} MIN",
                                style = labelStrong,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                featured.name,
                                fontFamily = head,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                color = c.text,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (featured.excerpt.isNotEmpty()) {
                                Text(
                                    featured.excerpt,
                                    style = Tomo.type.body,
                                    color = c.muted,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text("Start reading →", Modifier.padding(top = 4.dp), color = c.primary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                } else {
                    Ruled {
                        Column(Modifier.padding(top = 14.dp)) {
                            Text("All caught up", fontFamily = head, fontSize = 18.sp, color = c.text)
                            Text("Every note on your active plans has been read.", style = Tomo.type.caption, color = c.muted)
                        }
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = PAD), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("THIS YEAR", style = labelStrong)
                Text(
                    "Profile",
                    Modifier.clickable(role = Role.Button) { navigator.tab(Tab.PROFILE) },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.primary
                )
            }
            ActivityMap(p)
        }
    }
}
