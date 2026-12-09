package com.mylearn.tracker.domain

/** The fixed subjects a plan can be filed under (the desktop's learning_plan.tag values; planTags.ts). */
enum class PlanTag(val label: String) {
    CS("Computer science"),
    MATH("Mathematics"),
    SCIENCE("Science"),
    FINANCE("Finance & accounting"),
    BUSINESS("Business & leadership"),
    LANGUAGE("Language"),
    HUMANITIES("Humanities & thinking"),
    OTHER("Other")
    ;

    companion object {
        /** Case-insensitive; anything that is not one of the eight tags is null. */
        fun parse(x: Any?): PlanTag? {
            if (x !is String) return null
            val u = x.trim().uppercase()
            return entries.firstOrNull { it.name == u }
        }

        private val I = RegexOption.IGNORE_CASE
        private val SOFT =
            Regex("pksf|\\bdsa\\b|java|spring|node|odoo|system design|architect|security|software|program|react|python|coding", I)
        private val CLOUD =
            Regex("\\baws\\b|aws-|devops|k8s|kubernetes|cloud|data.?engineering|\\bbi\\b|analyst|\\bai\\b|ai-|machine learning", I)
        private val MATH_RE =
            Regex("\\b(math|algebra|geometry|trigonometry|calculus|statistics|probability|linear|multivariable|arithmetic)", I)
        private val FINANCE_RE = Regex("account|financ|bookkeep|tony bell", I)
        private val LEAD = Regex("\\berp\\b|erp-|manager|people|product|business|\\bgrc\\b|leader", I)
        private val LANG = Regex("ielts|reading|writing|language|english", I)
        private val HUM = Regex("critical|history|logic", I)

        /** Best guess of a plan's subject from its name; null when nothing fits. */
        fun suggest(planName: String): PlanTag? = when {
            MATH_RE.containsMatchIn(planName) -> MATH
            FINANCE_RE.containsMatchIn(planName) -> FINANCE
            LEAD.containsMatchIn(planName) -> BUSINESS
            CLOUD.containsMatchIn(planName) || SOFT.containsMatchIn(planName) -> CS
            LANG.containsMatchIn(planName) -> LANGUAGE
            HUM.containsMatchIn(planName) -> HUMANITIES
            else -> null
        }

        /** The chosen tag, else the name guess, else Other (untagged legacy plans keep working). */
        fun of(name: String, tag: PlanTag?): PlanTag = tag ?: suggest(name) ?: OTHER

        fun of(plan: Plan): PlanTag = of(plan.name, plan.tag)
    }
}
