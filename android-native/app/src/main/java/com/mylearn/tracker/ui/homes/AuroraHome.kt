package com.mylearn.tracker.ui.homes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.ui.components.ContinueBookCard
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.ReadingMinutesCard
import com.mylearn.tracker.ui.components.coverFor
import com.mylearn.tracker.ui.components.gradient
import com.mylearn.tracker.ui.components.pressScale
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A dark glass card (AuroraHome.tsx Glass). */
@Composable
private fun Glass(modifier: Modifier = Modifier, accent: Color? = null, radius: Dp? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = Tomo.colors
    val shape = RoundedCornerShape(radius ?: Tomo.design.radius.card.dp)
    Column(modifier.clip(shape).background(c.card).border(1.dp, accent ?: c.border, shape), content = content)
}

/** Aurora: dark glass cards over soft glows and a gradient hero (ui/homes/AuroraHome.tsx). */
@Composable
fun AuroraHome(p: HomeViewProps) {
    val c = Tomo.colors
    val d = Tomo.design
    val head = Fonts.head(d.headFont)
    val navigator = LocalNavigator.current
    val s = p.stats
    val streak = s.totals.currentStreak
    val goalPct = min(100, (s.actionsToday.toDouble() / max(1, s.goal) * 100).roundToInt())
    val glows: @Composable BoxScope.() -> Unit = {
        Box(Modifier.offset((-80).dp, (-80).dp).size(300.dp).alpha(0.22f).background(c.gradient[0], CircleShape))
        Box(Modifier.align(Alignment.TopEnd).offset(110.dp, 260.dp).size(260.dp).alpha(0.16f).background(c.gradient[1], CircleShape))
    }
    HomeScroll(p, overlay = glows) {
        Row(
            Modifier.padding(horizontal = Space.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Column(Modifier.weight(1f)) {
                Text(todayLabel(), style = Tomo.type.caption, color = c.muted)
                Text(greeting(), fontFamily = head, fontSize = 28.sp, lineHeight = 34.sp, color = c.text)
            }
            Glass(Modifier.height(40.dp), radius = d.radius.pill.dp) {
                Row(
                    Modifier.fillMaxHeight().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon("flame", 16.dp, if (streak > 0) FLAME else c.faint)
                    Text(
                        "$streak",
                        Modifier.clearAndSetSemantics { contentDescription = "$streak day streak" },
                        color = c.text,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }
            GearButton(navigator)
        }

        TodayCard(p)

        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Notices(p.error)
            p.last?.let { last ->
                val shape = RoundedCornerShape((d.radius.lg + 6).dp)
                Box(Modifier.fillMaxWidth().gradient(c.gradient[0], c.gradient[1], shape)) {
                    Box(Modifier.align(Alignment.TopEnd).offset(30.dp, (-30).dp).size(140.dp).background(Color(0x22ffffff), CircleShape))
                    Column(Modifier.padding(20.dp)) {
                        Text("CONTINUE", style = Tomo.type.overline, color = Color(0xD9FFFFFF))
                        Text(
                            last.name,
                            Modifier.padding(top = 6.dp).widthIn(max = 260.dp),
                            fontFamily = head,
                            fontSize = 22.sp,
                            lineHeight = 27.sp,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            last.planName + if (last.hasNote) " · ${lastLeft(last)} min left" else "",
                            Modifier.padding(top = 4.dp),
                            fontSize = 13.sp,
                            color = Color(0xD9FFFFFF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (last.hasNote) {
                            Box(
                                Modifier
                                    .padding(top = 16.dp)
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0x40FFFFFF))
                            ) {
                                Box(Modifier.fillMaxWidth(max(3, lastPct(last)) / 100f).height(6.dp).background(Color.White))
                            }
                        }
                        Row(
                            Modifier
                                .padding(top = 16.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White)
                                .clickable(role = Role.Button) { navigator.openLast(last) }
                                .clearAndSetSemantics {
                                    contentDescription = "Continue reading ${last.name}, ${lastPct(last)}% read"
                                    role = Role.Button
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Resume", color = c.gradient[0], fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            Icon("play", 13.dp, c.gradient[0])
                        }
                    }
                }
            }

            ReadingMinutesCard(padX = 0.dp)
            ContinueBookCard(padX = 0.dp)

            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Glass(Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            buildAnnotatedString {
                                append("${s.actionsToday}")
                                withStyle(SpanStyle(color = c.muted, fontSize = 15.sp)) { append("/${s.goal}") }
                            },
                            color = c.text,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("daily goal", style = Tomo.type.caption, color = c.muted)
                        Box(
                            Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(c.track)
                        ) {
                            Box(Modifier.fillMaxWidth(goalPct / 100f).height(5.dp).background(c.gradient[1]))
                        }
                    }
                }
                Glass(Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            buildAnnotatedString {
                                append("${p.counts.minutesToday}")
                                withStyle(SpanStyle(color = c.muted, fontSize = 15.sp)) { append("m") }
                            },
                            color = c.text,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("focused", style = Tomo.type.caption, color = c.muted)
                    }
                }
                val due = p.counts.dueCards
                Glass(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.Button) { navigator.tab(Tab.CARDS) }
                        .clearAndSetSemantics {
                            contentDescription = "$due flashcards due, review"
                            role = Role.Button
                        },
                    accent = if (due > 0) c.gradient[1] else null
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("$due", color = if (due > 0) c.gradient[1] else c.text, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        Text("cards due", style = Tomo.type.caption, color = c.muted)
                    }
                }
            }
            Text(p.cheer, style = Tomo.type.caption, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            HomeHeading("Activity", Space.lg, 18, "Profile") { navigator.tab(Tab.PROFILE) }
            Glass(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
                Box(Modifier.padding(Space.md)) { ActivityMap(p) }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            HomeHeading(
                "Your shelf",
                Space.lg,
                18,
                if (p.plans.isNotEmpty()) "See all" else null,
                onAction = { navigator.tab(Tab.PLANS) }
            )
            if (p.plans.isEmpty()) {
                Glass(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
                    Column(Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                        EmptyShelfBody(p.paired, navigator) {
                            Text("Your shelf is empty", fontFamily = head, fontSize = 17.sp, color = c.text)
                        }
                    }
                }
            } else {
                LazyRow(contentPadding = PaddingValues(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    items(p.plans, key = { it.id }) { plan ->
                        val cv = coverFor(plan.name)
                        val interaction = remember { MutableInteractionSource() }
                        Glass(
                            Modifier
                                .width(150.dp)
                                .pressScale(interaction)
                                .clickable(interaction, null, role = Role.Button) { navigator.openPlan(plan) }
                                .clearAndSetSemantics {
                                    contentDescription = "${plan.name}, ${pctOf(plan)}% done"
                                    role = Role.Button
                                }
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Box(
                                    Modifier.size(36.dp).gradient(cv.from, cv.to, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(cv.icon, 18.dp, Color.White)
                                }
                                Text(
                                    plan.name,
                                    Modifier.padding(top = 12.dp),
                                    fontFamily = head,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = c.text,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${leftOf(plan)} left",
                                    Modifier.padding(top = 2.dp, bottom = 10.dp),
                                    style = Tomo.type.caption,
                                    color = c.muted
                                )
                                Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.track)) {
                                    Box(Modifier.fillMaxWidth(pctOf(plan) / 100f).height(4.dp).background(cv.to))
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            HomeHeading("Suggested", Space.lg, 18, "More picks") { navigator.go(Routes.SHORT_READ) }
            val featured = p.featured
            Box(Modifier.padding(horizontal = Space.lg)) {
                if (featured != null) {
                    Glass(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { navigator.openReader(featured.itemId) }
                            .clearAndSetSemantics {
                                contentDescription = "Read ${featured.name}, ${featured.minutes} minutes"
                                role = Role.Button
                            }
                    ) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(52.dp).gradient(c.gradient[1], c.gradient[0], RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon("book", 22.dp, Color.White)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "SUGGESTED · ${featured.minutes} MIN",
                                    style = Tomo.type.overline,
                                    color = c.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    featured.name,
                                    fontFamily = head,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = c.text,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon("chevron-forward", 18.dp, c.muted)
                        }
                    }
                } else {
                    Glass(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon("checkmark-done-circle-outline", 28.dp, c.primary)
                            Column(Modifier.weight(1f)) {
                                Text("All caught up", style = Tomo.type.heading, color = c.text)
                                Text("Every note on your active plans has been read.", style = Tomo.type.caption, color = c.muted)
                            }
                        }
                    }
                }
            }
        }
    }
}
