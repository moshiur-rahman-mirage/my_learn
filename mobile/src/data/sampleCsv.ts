import { CSV_HEADER, toCsv } from './exportCsv'

/**
 * A small, complete example of the plan CSV (every column, nesting, flashcards, a table, a
 * diagram, a formula). Give it to an LLM together with {@link LLM_PROMPT} to generate a new plan,
 * then import the result from Plans → Import.
 */
const NOTE_DI = `# Dependency injection

**Analogy:** a restaurant kitchen. The chef does not grow vegetables; the supplier delivers them. DI means a class receives what it needs instead of building it.

## Key facts

- Constructor injection is preferred: dependencies are explicit and final.
- The container (Spring) creates and wires the beans.

| Style | Testable | Verdict |
|---|---|---|
| Constructor | Yes | Preferred |
| Field (@Autowired) | Hard | Avoid |

\`\`\`mermaid
flowchart LR
  Container --> OrderService --> OrderRepository
\`\`\`

Cost with growth rate $r$: $C = C_0 (1 + r)^n$

## Recall

Q: Why prefer constructor injection?
A: Dependencies are explicit, can be final, and the class is easy to test without a container.

Q: Who creates beans in Spring?
A: The IoC container (ApplicationContext).`

const NOTE_SCOPES = `# Bean scopes

- **singleton** (default): one instance per container.
- **prototype**: a new instance on every request.

## Recall

Q: What is the default bean scope?
A: Singleton.`

export const SAMPLE_ROWS: (string | number)[][] = [
  CSV_HEADER,
  ['', 1, 'MODULE', 'Spring Core', 'The container and how beans are wired', 'MUST', '', 1, '', ''],
  ['', 2, 'TOPIC', 'Dependency injection', 'Constructor, setter and field injection', 'MUST', 'FALSE', 1, 'MARKDOWN', NOTE_DI],
  ['', 2, 'TOPIC', 'Bean scopes', 'Singleton vs prototype', 'SHOULD', 'FALSE', 1, 'MARKDOWN', NOTE_SCOPES],
  ['', 1, 'MODULE', 'Spring Data', 'Persistence with repositories', 'SHOULD', '', 1, '', ''],
  ['', 2, 'TOPIC', 'Repositories', 'CrudRepository and derived queries', 'SHOULD', 'FALSE', 1, 'MARKDOWN', '# Repositories\n\nWrite an interface; Spring generates the implementation.\n\nQ: What does a derived query method do?\nA: Spring builds the query from the method name, e.g. findByEmail.'],
]

export const SAMPLE_CSV = toCsv(SAMPLE_ROWS)

export const LLM_PROMPT = `You are writing a study plan as a CSV file for the Learning Tracker app.

Output ONLY one CSV file (UTF-8, comma separated, RFC 4180: wrap any cell containing a comma, quote or line break in double quotes, and write a double quote inside a cell as ""). No commentary around it.

Columns, in this order (keep the header row exactly):
${CSV_HEADER.join(',')}

Rules:
- id: leave empty. version: 1.
- level: 1 = top level; a row with level n+1 directly below a row with level n is its child.
- type: MODULE (a group that has children) or TOPIC (a leaf you study and tick off).
- name: required, short title. description: one line on what to learn.
- priority: MUST, SHOULD or NICE (optional).
- completed: FALSE on every TOPIC; empty on every MODULE.
- note_format: MARKDOWN. note: the study note for the TOPIC, in Markdown, inside one quoted cell. Use headings, short paragraphs, an analogy, tables, and optionally a \`\`\`mermaid diagram or $LaTeX$ formulas.
- End each note with a "## Recall" section of 3-5 flashcards, each as two lines "Q: ..." then "A: ..." with a blank line between cards. Answers are 1-2 sentences.

Below is a complete sample of the format. Follow it, but write the plan for the subject I name.

Subject: <WRITE YOUR SUBJECT, LEVEL AND HOW MANY MODULES HERE>

--- SAMPLE CSV ---
${SAMPLE_CSV.replace(/^﻿/, '')}`
