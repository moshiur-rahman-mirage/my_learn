// The sample notes and the LLM prompt are generated verbatim from mobile/src/data/sampleCsv.ts: long lines on purpose.
@file:Suppress("ktlint:standard:max-line-length")

package com.mylearn.tracker.data.repo

/**
 * A small, complete example of the plan CSV (every column, nesting, flashcards, a table, a diagram, a formula),
 * from mobile/src/data/sampleCsv.ts. Give it to an LLM with [LLM_PROMPT] to generate a new plan, then import it.
 */
object SampleCsv {
    private val NOTE_DI = "# Dependency injection\n\n**Analogy:** a restaurant kitchen. The chef does not grow vegetables; the supplier delivers them. DI means a class receives what it needs instead of building it.\n\n## Key facts\n\n- Constructor injection is preferred: dependencies are explicit and final.\n- The container (Spring) creates and wires the beans.\n\n| Style | Testable | Verdict |\n|---|---|---|\n| Constructor | Yes | Preferred |\n| Field (@Autowired) | Hard | Avoid |\n\n```mermaid\nflowchart LR\n  Container --> OrderService --> OrderRepository\n```\n\nCost with growth rate \$r\$: \$C = C_0 (1 + r)^n\$\n\n## Recall\n\nQ: Why prefer constructor injection?\nA: Dependencies are explicit, can be final, and the class is easy to test without a container.\n\nQ: Who creates beans in Spring?\nA: The IoC container (ApplicationContext)."

    private val NOTE_SCOPES = "# Bean scopes\n\n- **singleton** (default): one instance per container.\n- **prototype**: a new instance on every request.\n\n## Recall\n\nQ: What is the default bean scope?\nA: Singleton."

    val ROWS: List<List<Any>> = listOf(
        CsvExport.HEADER,
        listOf("", 1, "MODULE", "Spring Core", "The container and how beans are wired", "MUST", "", 1, "", ""),
        listOf("", 2, "TOPIC", "Dependency injection", "Constructor, setter and field injection", "MUST", "FALSE", 1, "MARKDOWN", NOTE_DI),
        listOf("", 2, "TOPIC", "Bean scopes", "Singleton vs prototype", "SHOULD", "FALSE", 1, "MARKDOWN", NOTE_SCOPES),
        listOf("", 1, "MODULE", "Spring Data", "Persistence with repositories", "SHOULD", "", 1, "", ""),
        listOf(
            "", 2, "TOPIC", "Repositories", "CrudRepository and derived queries", "SHOULD", "FALSE", 1, "MARKDOWN",
            "# Repositories\n\nWrite an interface; Spring generates the implementation.\n\nQ: What does a derived query method do?\nA: Spring builds the query from the method name, e.g. findByEmail."
        )
    )

    val CSV: String = CsvExport.toCsv(ROWS)

    val LLM_PROMPT: String =
        "You are writing a study plan as a CSV file for the Learning Tracker app.\n\nOutput ONLY one CSV file (UTF-8, comma separated, RFC 4180: wrap any cell containing a comma, quote or line break in double quotes, and write a double quote inside a cell as \"\"). No commentary around it.\n\nColumns, in this order (keep the header row exactly):\n" +
            CsvExport.HEADER.joinToString(",") +
            "\n\nRules:\n- id: leave empty. version: 1.\n- level: 1 = top level; a row with level n+1 directly below a row with level n is its child.\n- type: MODULE (a group that has children) or TOPIC (a leaf you study and tick off).\n- name: required, short title. description: one line on what to learn.\n- priority: MUST, SHOULD or NICE (optional).\n- completed: FALSE on every TOPIC; empty on every MODULE.\n- note_format: MARKDOWN. note: the study note for the TOPIC, in Markdown, inside one quoted cell. Use headings, short paragraphs, an analogy, tables, and optionally a ```mermaid diagram or \$LaTeX\$ formulas.\n- End each note with a \"## Recall\" section of 3-5 flashcards, each as two lines \"Q: ...\" then \"A: ...\" with a blank line between cards. Answers are 1-2 sentences.\n\nBelow is a complete sample of the format. Follow it, but write the plan for the subject I name.\n\nSubject: <WRITE YOUR SUBJECT, LEVEL AND HOW MANY MODULES HERE>\n\n--- SAMPLE CSV ---\n" +
            CSV.removePrefix("") +
            ""
}
