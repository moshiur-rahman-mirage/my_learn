package com.mylearn.tracker.ui.homes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.ui.components.ContinueBookCard
import com.mylearn.tracker.ui.components.GoalRing
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.ReadingMinutesCard
import com.mylearn.tracker.ui.components.coverFor
import com.mylearn.tracker.ui.components.pressScale
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Shadow
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlin.math.max

/** Sage: soft pastel tiles, big rounded corners, calm (ui/homes/SageHome.tsx). */
@Composable
fun SageHome(p: HomeViewProps) {
    val c = Tomo.colors
    val d = Tomo.design
    val head = Fonts.head(d.headFont)
    val navigator = LocalNavigator.current
    val s = p.stats
    val streak = s.totals.currentStreak
    val left = s.goal - s.actionsToday
    val cardShape = RoundedCornerShape((d.radius.lg + 6).dp)

    // the soft card: a light shadow unless the design has none
    fun Modifier.sageCard(shape: Shape = cardShape, bg: Color = c.card): Modifier =
        (if (d.shadow == Shadow.NONE) this else this.shadow(6.dp, shape, ambientColor = c.shadowColor, spotColor = c.shadowColor))
            .clip(shape)
            .background(bg)
    val (t0, t1, t2) = c.tiles

    HomeScroll(p) {
        Row(
            Modifier.padding(horizontal = Space.lg + 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Box(Modifier.size(46.dp).background(t0.first, CircleShape), contentAlignment = Alignment.Center) {
                Icon("leaf", 22.dp, t0.second)
            }
            Column(Modifier.weight(1f)) {
                Text(greeting(), style = Tomo.type.caption.copy(fontSize = 13.sp), color = c.muted)
                Text("Ready to learn?", fontFamily = head, fontSize = 22.sp, lineHeight = 28.sp, color = c.text)
            }
            GearButton(navigator)
        }

        TodayCard(p)

        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Notices(p.error)
            Row(
                Modifier
                    .fillMaxWidth()
                    .sageCard(bg = c.primary)
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GoalRing(s.actionsToday, s.goal, 84.dp) {
                    Text("${s.actionsToday}/${s.goal}", color = c.primaryText, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (left > 0) "$left more to reach today's goal" else "Today's goal is done",
                        fontFamily = head,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        color = c.primaryText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon("flame", 14.dp, if (streak > 0) FLAME else c.primaryText)
                        Text(
                            "$streak-day streak · ${p.counts.minutesToday} min",
                            Modifier.alpha(0.9f),
                            fontSize = 13.sp,
                            color = c.primaryText
                        )
                    }
                    Text(
                        p.cheer,
                        Modifier.alpha(0.8f),
                        fontSize = 12.sp,
                        color = c.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                val due = p.counts.dueCards
                val tileShape = RoundedCornerShape((d.radius.lg + 2).dp)
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(tileShape)
                        .background(t1.first)
                        .clickable(role = Role.Button) { navigator.tab(Tab.CARDS) }
                        .clearAndSetSemantics {
                            contentDescription = "$due flashcards due, review"
                            role = Role.Button
                        }
                        .padding(16.dp)
                ) {
                    Icon("albums", 22.dp, t1.second)
                    Text(
                        "$due card${if (due == 1) "" else "s"}",
                        Modifier.padding(top = 6.dp),
                        fontWeight = FontWeight.ExtraBold,
                        color = c.text
                    )
                    Text("due today", fontSize = 12.sp, color = t1.second)
                }
                val featured = p.featured
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(tileShape)
                        .background(t2.first)
                        .clickable(enabled = featured != null, role = Role.Button) { featured?.let { navigator.openReader(it.itemId) } }
                        .clearAndSetSemantics {
                            contentDescription =
                                if (featured != null) "Read ${featured.name}, ${featured.minutes} minutes" else "All caught up"
                            role = Role.Button
                        }
                        .padding(16.dp)
                ) {
                    Icon("book", 22.dp, t2.second)
                    Text(
                        if (featured != null) "${featured.minutes} min read" else "All caught up",
                        Modifier.padding(top = 6.dp),
                        fontWeight = FontWeight.ExtraBold,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        featured?.name ?: "nothing unread",
                        fontSize = 12.sp,
                        color = t2.second,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        p.last?.let { last ->
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                HomeHeading("Pick up where you left off", Space.xl - 2.dp, 18)
                val interaction = remember { MutableInteractionSource() }
                Row(
                    Modifier
                        .padding(horizontal = Space.lg)
                        .fillMaxWidth()
                        .pressScale(interaction, 0.985f)
                        .sageCard()
                        .clickable(interaction, null, role = Role.Button) { navigator.openLast(last) }
                        .clearAndSetSemantics {
                            contentDescription = "Continue reading ${last.name}, ${lastPct(last)}% read"
                            role = Role.Button
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        Modifier
                            .size(64.dp, 84.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.primary)
                            .padding(8.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            last.planName,
                            color = c.primaryText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            last.name,
                            fontFamily = head,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            color = c.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            last.planName + if (last.hasNote) " · ${lastLeft(last)} min left" else "",
                            Modifier.padding(top = 3.dp, bottom = if (last.hasNote) 10.dp else 0.dp),
                            style = Tomo.type.caption,
                            color = c.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (last.hasNote) {
                            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.track)) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(max(3, lastPct(last)) / 100f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(c.primary)
                                )
                            }
                        }
                    }
                }
            }
        }

        ReadingMinutesCard()
        ContinueBookCard()

        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            HomeHeading(
                "My plans",
                Space.xl - 2.dp,
                18,
                if (p.plans.isNotEmpty()) "See all" else null,
                onAction = { navigator.tab(Tab.PLANS) }
            )
            if (p.plans.isEmpty()) {
                Column(
                    Modifier
                        .padding(horizontal = Space.lg)
                        .fillMaxWidth()
                        .sageCard()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    EmptyShelfBody(p.paired, navigator) {
                        Text("Your shelf is empty", fontFamily = head, fontSize = 17.sp, color = c.text)
                    }
                }
            } else {
                LazyRow(contentPadding = PaddingValues(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    itemsIndexed(p.plans, key = { _, plan -> plan.id }) { index, plan ->
                        val t = pick(c.tiles, index)
                        val interaction = remember { MutableInteractionSource() }
                        Column(
                            Modifier
                                .size(130.dp, 150.dp)
                                .pressScale(interaction)
                                .clip(RoundedCornerShape((d.radius.lg + 4).dp))
                                .background(t.first)
                                .clickable(interaction, null, role = Role.Button) { navigator.openPlan(plan) }
                                .clearAndSetSemantics {
                                    contentDescription = "${plan.name}, ${pctOf(plan)}% done"
                                    role = Role.Button
                                }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(coverFor(plan.name).icon, 26.dp, t.second)
                            Column {
                                Text(
                                    plan.name,
                                    fontFamily = head,
                                    fontSize = 15.sp,
                                    lineHeight = 19.sp,
                                    color = c.text,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("${pctOf(plan)}% · ${leftOf(plan)} left", fontSize = 12.sp, color = t.second)
                            }
                        }
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "More picks",
                    Modifier.clickable(role = Role.Button) { navigator.go(Routes.SHORT_READ) }.padding(4.dp),
                    color = c.primary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .sageCard()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Activity", fontFamily = head, fontSize = 16.sp, color = c.text)
                    Text(
                        "Profile",
                        Modifier.clickable(role = Role.Button) { navigator.tab(Tab.PROFILE) }.padding(4.dp),
                        style = Tomo.type.caption,
                        color = c.muted
                    )
                }
                ActivityMap(p)
            }
        }
    }
}
