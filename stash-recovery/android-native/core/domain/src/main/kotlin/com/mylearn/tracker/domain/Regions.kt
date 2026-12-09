package com.mylearn.tracker.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Knowledge-map regions: one per plan tag (mobile/src/domain/regions.ts). A plan's region is its chosen
 * tag, or the guess from its name when it has none.
 */
data class RegionDef(
    val id: PlanTag,
    val name: String,
    val short: String,
    /** region colour (a map needs eight that stay apart, so these don't follow the accent) */
    val color: String,
    /** where its bubble sits on a 390 x 480 map */
    val x: Int,
    val y: Int
)

data class RegionStat(val def: RegionDef, val plans: List<Plan>, val topics: Int, val done: Int, val pct: Double)

object Regions {
    private fun def(id: PlanTag, short: String, color: String, x: Int, y: Int) = RegionDef(id, id.label, short, color, x, y)

    /** Three columns (60 / 195 / 330) and three rows (85 / 240 / 395); Other sits in the bottom-right corner. */
    private val BY_ID: Map<PlanTag, RegionDef> = listOf(
        def(PlanTag.MATH, "Math", "#c084fc", 60, 85),
        def(PlanTag.CS, "Computer science", "#2bb5c4", 195, 85),
        def(PlanTag.SCIENCE, "Science", "#60a5fa", 330, 85),
        def(PlanTag.FINANCE, "Finance", "#a3e635", 60, 240),
        def(PlanTag.LANGUAGE, "Language", "#fb7185", 195, 240),
        def(PlanTag.BUSINESS, "Business", "#f59e0b", 330, 240),
        def(PlanTag.HUMANITIES, "Humanities", "#818cf8", 195, 395),
        def(PlanTag.OTHER, "Other", "#a8a196", 330, 395)
    ).associateBy { it.id }

    val REGIONS: List<RegionDef> = PlanTag.entries.map { BY_ID.getValue(it) }

    /** Which regions lean on each other (drawn as dotted links on the map). */
    val REGION_LINKS: List<Pair<PlanTag, PlanTag>> = listOf(
        PlanTag.MATH to PlanTag.CS, PlanTag.MATH to PlanTag.SCIENCE, PlanTag.CS to PlanTag.SCIENCE, PlanTag.CS to PlanTag.LANGUAGE,
        PlanTag.CS to PlanTag.BUSINESS, PlanTag.FINANCE to PlanTag.BUSINESS, PlanTag.FINANCE to PlanTag.MATH,
        PlanTag.LANGUAGE to PlanTag.HUMANITIES, PlanTag.LANGUAGE to PlanTag.BUSINESS
    )

    fun regionOf(name: String, tag: PlanTag?): RegionDef = BY_ID.getValue(PlanTag.of(name, tag))

    /** Plans grouped by region, with their topic totals. Regions with no plan are left out. */
    fun regionStats(plans: List<Plan>): List<RegionStat> = REGIONS.mapNotNull { def ->
        val mine = plans.filter { PlanTag.of(it) == def.id }
        if (mine.isEmpty()) return@mapNotNull null
        val topics = mine.sumOf { it.progress.total }
        val done = mine.sumOf { it.progress.completed }
        RegionStat(def, mine, topics, done, if (topics > 0) done.toDouble() / topics else 0.0)
    }

    /** Topic count at which a bubble stops growing, so no layout can ever overlap. */
    const val MAX_BUBBLE_TOPICS = 1000

    /** Bubble radius for a region: grows with its topic count (capped). */
    fun bubbleRadius(topics: Double): Double = 18 + 0.9 * sqrt(min(MAX_BUBBLE_TOPICS.toDouble(), max(0.0, topics)))

    private val ACRONYMS = setOf("erp", "bi", "ai", "aws", "dsa", "it", "grc", "saa", "k8s", "ielts", "sql", "api", "ui", "ux")
    private val HAS_SPACE = Regex(Text.JS_SPACE)
    private val HAS_SEPARATOR = Regex("[-_]")
    private val FILLER = Regex("[-_]+(?:plan|notes|with)(?=[-_]|$)", RegexOption.IGNORE_CASE)
    private val SEPARATORS = Regex("[-_]+")

    /**
     * A plan name made for reading: imported plans are often named like files
     * ("financial-accounting-beginner-plan"); those become "Financial accounting beginner".
     * Names a person typed (spaces, capitals) are left alone.
     */
    fun prettyPlanName(name: String): String {
        if (HAS_SPACE.containsMatchIn(name) || !HAS_SEPARATOR.containsMatchIn(name)) return name
        val words = name.replace(FILLER, "").split(SEPARATORS).filter { it.isNotEmpty() }
        if (words.isEmpty()) return name
        val text = words.joinToString(" ") { if (it.lowercase() in ACRONYMS) it.uppercase() else it }
        return text.substring(0, 1).uppercase() + text.substring(1)
    }
}
