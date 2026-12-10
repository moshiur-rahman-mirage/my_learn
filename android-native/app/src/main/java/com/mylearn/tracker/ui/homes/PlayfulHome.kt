package com.mylearn.tracker.ui.homes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.domain.Regions
import com.mylearn.tracker.ui.components.ContinueBookCard
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.ReadingMinutesCard
import com.mylearn.tracker.ui.components.coverFor
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A thick-outlined block with a hard offset shadow (PlayfulHome.tsx Block). */
@Composable
private fun Block(
    modifier: Modifier = Modifier,
    bg: Color? = null,
    radius: Dp? = null,
    fill: Boolean = true,
    content: @Composable () -> Unit
) {
    val c = Tomo.colors
    val d = Tomo.design
    HardBlock(c.border, radius ?: d.radius.card.dp, max(2f, d.borderWidth).dp, bg ?: c.card, modifier, fill = fill, content = content)
}

/** Playful: thick outlines, hard offset shadows, XP bar and a daily mission (ui/homes/PlayfulHome.tsx). */
@Composable
fun PlayfulHome(p: HomeViewProps) {
    val c = Tomo.colors
    val d = Tomo.design
    val head = Fonts.head(d.headFont)
    val navigator = LocalNavigator.current
    val s = p.stats
    val plans = p.plans
    val shelf = rememberCollapsedShelf(plans)
    val streak = s.totals.currentStreak
    val bw = max(2f, d.borderWidth).dp
    val lvl = s.level
    val xpPct = if (lvl.span > 0) min(100, (lvl.into.toDouble() / lvl.span * 100).roundToInt()) else 100
    val (t0, t1, t2) = c.tiles
    val pad = Space.lg + 2.dp

    val mapSub = remember(plans) {
        val stats = Regions.regionStats(plans)
        val total = stats.sumOf { it.topics }
        val done = stats.sumOf { it.done }
        "${if (total > 0) (done.toDouble() / total * 100).roundToInt() else 0}% of your active plans · see how they connect"
    }
    val segs = min(10, max(1, s.goal))
    val filled = min(segs, s.actionsToday)

    HomeScroll(p, gap = Space.lg + 2.dp) {
        Row(
            Modifier.padding(horizontal = pad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Block(Modifier.size(50.dp), bg = c.chipOn, radius = 23.dp) {
                Box(Modifier.size(46.dp - bw), contentAlignment = Alignment.Center) {
                    Text("${lvl.level}", fontFamily = head, fontSize = 18.sp, color = c.text)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("${greeting()}!", fontFamily = head, fontSize = 20.sp, color = c.text)
                Text("Level ${lvl.level} · ${lvl.title} · ${lvl.into} / ${lvl.span} XP", style = Tomo.type.caption, color = c.muted)
            }
            Block(Modifier.padding(end = 4.dp), bg = c.chipOn, radius = d.radius.pill.dp, fill = false) {
                Row(
                    Modifier
                        .clearAndSetSemantics { contentDescription = "$streak day streak" }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon("flame", 16.dp, if (streak > 0) FLAME else c.faint)
                    Text("$streak", fontFamily = head, color = c.text)
                }
            }
            GearButton(navigator, border = bw)
        }

        TodayCard(p, pad)

        Column(Modifier.padding(horizontal = pad), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(c.card)
                    .border(2.dp, c.border, RoundedCornerShape(6.dp))
                    .clearAndSetSemantics {
                        contentDescription = "$xpPct% to next level"
                        progressBarRangeInfo = ProgressBarRangeInfo(xpPct.toFloat(), 0f..100f)
                    }
            ) {
                Box(Modifier.fillMaxWidth(xpPct / 100f).height(12.dp).background(c.done))
            }
            Notices(p.error)
        }

        Block(Modifier.padding(horizontal = pad), bg = t0.first) {
            Column(Modifier.padding(18.dp)) {
                Text("TODAY'S MISSION", style = Tomo.type.overline, color = t0.second)
                Text(
                    if (s.actionsToday >= s.goal) "Mission complete!" else "Finish ${s.goal} actions",
                    Modifier.padding(top = 4.dp, bottom = 12.dp),
                    fontFamily = head,
                    fontSize = 26.sp,
                    lineHeight = 31.sp,
                    color = c.text
                )
                Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0 until segs) {
                        val on = i < filled
                        Box(
                            Modifier
                                .weight(1f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (on) c.border else c.card)
                                .then(if (on) Modifier else Modifier.border(2.5.dp, c.border, RoundedCornerShape(7.dp)))
                        )
                    }
                }
                val last = p.last
                Text(
                    p.cheer,
                    Modifier.padding(bottom = if (last != null) 12.dp else 0.dp),
                    style = Tomo.type.caption,
                    color = c.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (last != null) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(d.radius.md.dp))
                            .background(c.border)
                            .clickable(role = Role.Button) { navigator.openLast(last) }
                            .clearAndSetSemantics {
                                contentDescription = "Continue reading ${last.name}, ${lastPct(last)}% read"
                                role = Role.Button
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("CONTINUE →", fontFamily = head, fontSize = 16.sp, color = t0.first)
                    }
                }
            }
        }

        p.last?.let { last ->
            Text(
                "${last.name} · ${last.planName}" + if (last.hasNote) " · ${lastPct(last)}% · ${lastLeft(last)} min left" else "",
                Modifier.padding(horizontal = pad),
                style = Tomo.type.caption,
                color = c.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        ReadingMinutesCard(padX = pad)
        ContinueBookCard(padX = pad)

        Row(Modifier.padding(horizontal = pad), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            val due = p.counts.dueCards
            Block(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.Button) { navigator.tab(Tab.CARDS) }
                    .clearAndSetSemantics {
                        contentDescription = "$due flashcards due, review"
                        role = Role.Button
                    },
                bg = t1.first
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("$due", fontFamily = head, fontSize = 30.sp, lineHeight = 34.sp, color = c.text)
                    Text("cards due", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.text)
                }
            }
            Block(Modifier.weight(1f), bg = t2.first) {
                Column(Modifier.padding(14.dp)) {
                    Text("${p.counts.minutesToday}", fontFamily = head, fontSize = 30.sp, lineHeight = 34.sp, color = c.text)
                    Text("minutes today", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.text)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            HomeHeading(
                "Your courses",
                pad,
                20,
                if (plans.isNotEmpty()) "See all" else null,
                actionColor = c.text,
                underline = true,
                onAction = { navigator.tab(Tab.PLANS) }
            )
            Column(Modifier.padding(horizontal = pad), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                if (plans.isEmpty()) {
                    Block {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                            EmptyShelfBody(p.paired, navigator) {
                                Text("Your shelf is empty", fontFamily = head, fontSize = 17.sp, color = c.text)
                            }
                        }
                    }
                } else {
                    shelf.shown.forEachIndexed { i, plan ->
                        val t = pick(c.tiles, i)
                        Block(
                            Modifier
                                .clickable(role = Role.Button) { navigator.openPlan(plan) }
                                .clearAndSetSemantics {
                                    contentDescription = "${plan.name}, ${pctOf(plan)}% done"
                                    role = Role.Button
                                }
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(t.first)
                                        .border(bw, c.border, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(coverFor(plan.name).icon, 22.dp, t.second)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        plan.name,
                                        fontFamily = head,
                                        fontSize = 15.sp,
                                        color = c.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        Modifier
                                            .padding(top = 6.dp)
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .border(2.dp, c.border, RoundedCornerShape(4.dp))
                                    ) {
                                        Box(Modifier.fillMaxWidth(pctOf(plan) / 100f).height(8.dp).background(t.second))
                                    }
                                    Text("${leftOf(plan)} left", Modifier.padding(top = 3.dp), style = Tomo.type.caption, color = c.muted)
                                }
                                Text("${pctOf(plan)}%", fontFamily = head, color = c.text)
                            }
                        }
                    }
                }
                ShelfToggle(shelf, c.primary)
                if (plans.isNotEmpty()) {
                    Block(
                        Modifier
                            .clickable(role = Role.Button) { navigator.go(Routes.KNOWLEDGE_MAP) }
                            .clearAndSetSemantics {
                                contentDescription = "Knowledge map, $mapSub"
                                role = Role.Button
                            },
                        bg = t1.first
                    ) {
                        Row(
                            Modifier.heightIn(min = 44.dp).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon("git-network-outline", 24.dp, t1.second)
                            Column(Modifier.weight(1f)) {
                                Text("Knowledge map", fontFamily = head, fontSize = 15.sp, color = c.text)
                                Text(mapSub, style = Tomo.type.caption, color = c.text)
                            }
                            Icon("chevron-forward", 18.dp, c.text)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            HomeHeading("Suggested read", pad, 20, "More picks", actionColor = c.text, underline = true) { navigator.go(Routes.SHORT_READ) }
            val featured = p.featured
            if (featured != null) {
                Block(
                    Modifier
                        .padding(horizontal = pad)
                        .clickable(role = Role.Button) { navigator.openReader(featured.itemId) }
                        .clearAndSetSemantics {
                            contentDescription = "Read ${featured.name}, ${featured.minutes} minutes"
                            role = Role.Button
                        },
                    bg = t0.first
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "${featured.planName.uppercase()} · ${featured.minutes} MIN",
                            style = Tomo.type.overline,
                            color = t0.second,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            featured.name,
                            fontFamily = head,
                            fontSize = 18.sp,
                            lineHeight = 23.sp,
                            color = c.text,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (featured.excerpt.isNotEmpty()) {
                            Text(featured.excerpt, style = Tomo.type.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                Block(Modifier.padding(horizontal = pad)) {
                    Row(
                        Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon("checkmark-done-circle-outline", 28.dp, c.primary)
                        Column(Modifier.weight(1f)) {
                            Text("All caught up", fontFamily = head, fontSize = 16.sp, color = c.text)
                            Text("Every note on your active plans has been read.", style = Tomo.type.caption, color = c.muted)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            HomeHeading("Activity", pad, 20, "Profile", actionColor = c.text, underline = true) { navigator.tab(Tab.PROFILE) }
            Block(Modifier.padding(horizontal = pad)) {
                Box(Modifier.padding(Space.md)) { ActivityMap(p) }
            }
        }
    }
}
