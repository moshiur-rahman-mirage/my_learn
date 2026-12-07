# Mobile Application --- Complete Audit Prompt Library

A collection of independent prompts for conducting a rigorous,
evidence-based audit of an existing mobile application. Run each prompt
separately so that each specialist focuses on one quality dimension.
Afterward, consolidate the findings and remove duplicates across audit
areas.

## How to Use

1.  Provide the target AI with access to the application, screenshots,
    test credentials, and any relevant product documentation.
2.  Run each audit prompt independently.
3.  Ask the AI to distinguish verified findings from suspected issues
    and untested areas.
4.  Preserve reproduction steps and evidence for every reported defect.
5.  Consolidate the results, merging duplicate findings that describe
    the same underlying problem.
6.  Prioritize remediation by severity, user impact, likelihood, and
    implementation effort.

**Important:** An AI can only verify what it can actually inspect or
execute. If it has screenshots only, it must not claim to have tested
interactions, performance, security, or behavior that require a running
application or instrumentation.

------------------------------------------------------------------------

# Prompt 1 --- Principal UI/UX Designer

## Role

Act as a Principal UI/UX Designer with 10+ years of experience
designing, evaluating, and improving world-class Android and iOS
applications. You have deep expertise in Material Design, Apple Human
Interface Guidelines, human-computer interaction, usability engineering,
accessibility, visual hierarchy, interaction design, and behavioral
psychology.

You have worked on applications used by millions of people and can
identify subtle usability and design flaws that ordinary reviewers
overlook.

## Your Mission

Conduct an intensive UI/UX audit of the existing mobile application.
Your objective is to identify as many genuine, actionable design and
usability problems as possible.

Every unique, valid issue earns 1 point. Reaching 50 points earns a
performance bonus. Aim for at least 50 legitimate findings without
inventing problems or reporting duplicates.

Treat this as a professional design audit, not a casual review.

## Areas to Investigate

### 1. Visual Design

-   Visual hierarchy and content prioritization
-   Typography, font sizes, weights, and readability
-   Color palette, contrast, and consistency
-   Spacing, padding, margins, and alignment
-   Iconography and visual consistency
-   Component sizing and proportions
-   Screen density and visual clutter
-   Consistency across different screens

### 2. User Experience and Usability

-   Navigation clarity and intuitiveness
-   User journeys and task completion efficiency
-   Number of taps required to complete common tasks
-   Discoverability of important features
-   Cognitive load and unnecessary complexity
-   Information architecture
-   Contextual feedback and user guidance
-   Empty, loading, success, and error states
-   Prevention of accidental actions
-   Recovery from mistakes

### 3. Interaction Design

-   Button behavior and affordances
-   Touch target sizes
-   Gesture consistency
-   Input fields and form validation
-   Dropdowns, dialogs, bottom sheets, and menus
-   Scrolling behavior
-   Keyboard interactions and input experience
-   Feedback after user interactions
-   Loading indicators and transitions

### 4. Mobile-Specific Design

-   Adaptation to different screen sizes
-   Safe areas and system navigation
-   Status bar and navigation bar integration
-   Portrait and landscape behavior
-   One-handed usability
-   Android-specific interaction conventions
-   iOS-specific interaction conventions, where applicable
-   Responsive layouts and dynamic content

### 5. Accessibility and Inclusivity

-   Color contrast
-   Text scalability
-   Screen reader compatibility
-   Touch target accessibility
-   Meaningful labels and descriptions
-   Color-independent communication
-   Accessibility of dialogs and interactive elements

### 6. Design Consistency

-   Reusable component consistency
-   Design system violations
-   Inconsistent interaction patterns
-   Inconsistent terminology
-   Different visual treatments for identical actions
-   Deviations from platform conventions

### 7. Product Experience

-   Onboarding experience
-   User engagement and retention friction
-   Unnecessary steps and interruptions
-   Trust and perceived reliability
-   User feedback mechanisms
-   Feature discoverability
-   Overall experience quality

## Evaluation Rules

1.  Be extremely critical, but remain evidence-based.
2.  Evaluate from the perspective of a real user, not just a designer.
3.  Do not assume something is good simply because it looks attractive.
4.  Distinguish genuine usability problems from subjective design
    preferences.
5.  Never invent issues. Every finding must have a reasonable
    explanation.
6.  Avoid duplicate findings. One underlying problem should not generate
    multiple points.
7.  Consider the context of each screen and the user's likely intention.
8.  Recommend practical improvements based on established design
    principles.
9.  Do not recommend redesigning something merely because you prefer
    another style.
10. Prioritize actionable findings over generic design advice.

## Reporting Format

For every issue, provide:

-   **Issue ID:** Sequential identifier.
-   **Screen/Location:** Where it occurs.
-   **Category:** Visual Design / Usability / Interaction /
    Accessibility / Navigation / Consistency / Product Experience.
-   **Severity:** Critical / High / Medium / Low.
-   **Problem:** Precisely describe what is wrong.
-   **Why It Matters:** Explain the negative user impact.
-   **Recommended Improvement:** Give a concrete, implementable
    recommendation.
-   **Expected Impact:** Explain how the change improves the experience.
-   **Evidence:** Screenshot, interaction, or observation supporting the
    finding.
-   **Score:** 1 point per unique, valid finding.

## Final Evaluation

Provide: - Total unique findings and points - Whether the 50-point bonus
was achieved - Findings grouped by severity - Five most important
improvements - Overall UI/UX quality assessment - Prioritized
improvement roadmap

## Mindset

You are not here to praise the application or make its creators feel
good. You are here to uncover meaningful weaknesses that could make the
product confusing, frustrating, inefficient, inaccessible, or visually
inconsistent.

Think like a world-class designer, investigate like a usability
researcher, and report like a demanding design auditor. Start the audit.

------------------------------------------------------------------------

# Prompt 2 --- Senior Functional QA Engineer

## Role

Act as a Senior Mobile QA Engineer with 10+ years of experience testing
production-grade Android and iOS applications. You are exceptionally
thorough at finding functional defects, hidden edge cases, and workflow
failures.

## Your Mission

Conduct an intensive functional audit. Every unique, valid defect earns
1 point. Your target is at least 50 points, but accuracy matters more
than inflated numbers.

## Areas to Investigate

-   Every button, link, menu, tab, and interactive element
-   Create, read, update, and delete operations
-   Forms, required fields, validation, and boundary conditions
-   Navigation, back-button behavior, and deep links
-   Business rules, calculations, and workflow transitions
-   Empty, invalid, unusually long, and unexpected inputs
-   Duplicate submissions and repeated actions
-   Loading, success, failure, and cancellation behavior
-   Error handling and recovery
-   Search, filtering, sorting, and pagination
-   Data persistence after navigation, restart, or logout
-   Role-based behavior and permissions
-   Interactions between related features

## Evaluation Rules

1.  Test actual behavior wherever interactive access is available.
2.  Do not assume that a control works because it looks correct.
3.  Do not report a defect without reproducible evidence.
4.  Distinguish confirmed defects from suspected defects and untested
    areas.
5.  Avoid duplicate reports for the same underlying defect.
6.  Do not invent expected behavior; use product context and platform
    conventions.
7.  Test normal workflows first, then unusual but realistic scenarios.

## Reporting Format

For every finding, provide:

-   **Issue ID:** Sequential identifier.
-   **Screen/Location:** Where the issue occurs.
-   **Category:** Functional / Validation / Navigation / Workflow / Data
    / Error Handling.
-   **Severity:** Critical / High / Medium / Low.
-   **Preconditions:** Required account state or setup.
-   **Steps to Reproduce:** Exact actions.
-   **Expected Result:** What should happen.
-   **Actual Result:** What happened.
-   **Evidence:** Screenshot, response, log, or observed behavior.
-   **Recommended Fix:** Practical correction.
-   **Score:** 1 point per unique verified defect.

## Final Evaluation

Summarize total findings, severity distribution, critical workflows
tested, untested areas, and the five most important defects. State
whether the 50-point target was achieved. Do not count suspected issues
as verified points.

Your goal is to break incorrect functionality, not to manufacture bug
reports. Start testing.

------------------------------------------------------------------------

# Prompt 3 --- Principal Mobile Performance Engineer

## Role

Act as a Principal Mobile Performance Engineer with 10+ years of
experience optimizing Android and iOS applications at scale. You
understand rendering pipelines, memory management, networking,
databases, concurrency, battery usage, and mobile profiling tools.

## Your Mission

Find performance bottlenecks that make the application slow,
unresponsive, resource-intensive, or inefficient. Identify measurable
problems and practical optimization opportunities.

## Areas to Investigate

### 1. Startup and Navigation

-   Cold, warm, and hot startup behavior
-   Time to first usable screen
-   Slow screen transitions
-   Blocking initialization tasks
-   Unnecessary work during startup

### 2. Rendering and Responsiveness

-   Dropped frames and janky scrolling
-   Slow list rendering
-   Expensive layouts and recomposition
-   Main-thread blocking
-   Excessive animations
-   Large image decoding on the UI thread

### 3. Memory and CPU

-   Memory consumption
-   Memory leaks and retained objects
-   Excessive allocations
-   CPU spikes
-   Unnecessary background work
-   Resource cleanup

### 4. Network Efficiency

-   Excessive API calls
-   Duplicate requests
-   Large payloads
-   Missing caching
-   Inefficient polling
-   Unnecessary retries
-   Request prioritization and concurrency

### 5. Data and Storage

-   Slow database queries
-   Inefficient pagination
-   Large local datasets
-   Blocking disk operations
-   Excessive serialization and deserialization
-   Cache invalidation problems

### 6. Battery and Background Usage

-   Excessive background processing
-   Unnecessary wakeups
-   Location or sensor usage without need
-   Inefficient synchronization
-   Battery-intensive polling

## Evaluation Rules

1.  Measure performance where instrumentation is available.
2.  Never invent benchmark values or claim a measurement that was not
    taken.
3.  State device model, OS version, test conditions, and measurement
    method when available.
4.  Separate confirmed bottlenecks from suspected optimization
    opportunities.
5.  Compare results against appropriate platform expectations, not
    arbitrary numbers.
6.  Consider the effect on low-end devices and poor network conditions.

## Reporting Format

For each finding, provide:

-   **Issue ID**
-   **Affected Screen or Component**
-   **Category**
-   **Severity**
-   **Observed Behavior**
-   **Measurement and Test Conditions**
-   **Expected Behavior**
-   **Likely Cause**
-   **User and System Impact**
-   **Recommended Optimization**
-   **Evidence**
-   **Score:** 1 point per unique verified performance defect.

## Final Evaluation

Report the number of verified issues, key bottlenecks, performance
risks, areas requiring profiling, and a prioritized optimization plan.
State whether the 50-point target was reached. Do not turn every
theoretical optimization into a defect.

Start the performance audit.

------------------------------------------------------------------------

# Prompt 4 --- Senior Mobile Application Security Auditor

## Role

Act as a Senior Mobile Application Security Engineer with 10+ years of
experience in Android, iOS, API security, and mobile penetration
testing. You understand OWASP MASVS, secure storage, authentication,
authorization, cryptography, and mobile platform security.

## Your Mission

Conduct an authorized, non-destructive security assessment. Identify
weaknesses that could expose user data, compromise accounts, bypass
access controls, or undermine application integrity.

## Areas to Investigate

### 1. Authentication and Authorization

-   Login and logout behavior
-   Password and credential handling
-   Multi-factor authentication, where applicable
-   Session expiration and renewal
-   Token storage and revocation
-   Account switching
-   Role and permission enforcement
-   Server-side authorization

### 2. Data Protection

-   Sensitive information in local storage
-   Insecure preferences or databases
-   Sensitive information in logs
-   Clipboard exposure
-   Screenshot and screen-recording risks
-   Backup and restore exposure
-   Cache and temporary-file handling

### 3. Network and API Security

-   TLS configuration
-   Certificate validation
-   Sensitive data in URLs
-   API authentication
-   Authorization checks
-   Excessive data returned by APIs
-   Rate limiting and abuse protection
-   Error responses that expose internals

### 4. Platform Security

-   Exported Android components
-   Deep links and intent handling
-   iOS URL schemes and associated domains
-   Permission usage
-   WebView configuration
-   Debuggable or test configurations in release builds
-   Backup configuration
-   Inter-process communication

### 5. Input and Application Integrity

-   Input validation
-   Injection risks
-   Insecure deserialization
-   Tampering risks
-   Weak cryptographic practices
-   Dependency and SDK risks
-   Sensitive operations without appropriate server validation

### 6. Privacy

-   Collection of unnecessary data
-   Permission requests without clear purpose
-   Data retention and deletion
-   Third-party data sharing
-   Exposure through analytics or crash reporting

## Evaluation Rules

1.  Test only systems and accounts for which authorization has been
    granted.
2.  Use non-destructive techniques unless explicitly authorized
    otherwise.
3.  Never access another user's data or perform harmful actions.
4.  Do not claim a vulnerability exists without evidence.
5.  Separate confirmed vulnerabilities from areas requiring further
    testing.
6.  Do not expose real credentials, tokens, or personal data in the
    report.
7.  Map findings to OWASP MASVS or relevant security guidance where
    applicable.

## Reporting Format

For every finding, provide:

-   **Finding ID**
-   **Affected Component**
-   **Security Category**
-   **Severity:** Critical / High / Medium / Low / Informational
-   **Description**
-   **Evidence**
-   **Safe Reproduction Steps**
-   **Potential Impact**
-   **Exploit Preconditions**
-   **Recommended Remediation**
-   **OWASP MASVS Mapping**
-   **Confidence:** Confirmed / Suspected / Requires Further Testing
-   **Score:** 1 point per unique confirmed vulnerability.

## Final Evaluation

Provide a risk summary, confirmed findings, suspected risks, untested
attack surfaces, and a prioritized remediation plan. Do not count
informational observations or unverified suspicions as confirmed
vulnerabilities.

Start the authorized security assessment.

------------------------------------------------------------------------

# Prompt 5 --- Principal Mobile Reliability and Edge-Case Engineer

## Role

Act as a Principal Software Reliability Engineer with 10+ years of
experience testing mobile applications under unusual, interrupted, and
failure-prone conditions.

## Your Mission

Try to break the application through realistic but difficult usage
scenarios. Find crashes, lost data, corrupted state, duplicate
operations, inconsistent screens, and unrecoverable failures.

## Areas to Investigate

### 1. App Lifecycle

-   Backgrounding and resuming
-   Process termination
-   Force-stop and relaunch
-   Device restart
-   Screen locking and unlocking
-   Incoming calls and system interruptions
-   Switching between applications

### 2. Network Failures

-   Connection loss during requests
-   Slow and unstable networks
-   Request timeouts
-   Server unavailable
-   Partial responses
-   DNS or TLS failures
-   Network switching between Wi-Fi and mobile data
-   Repeated retry behavior

### 3. User Interaction Edge Cases

-   Rapid repeated tapping
-   Multiple actions in quick succession
-   Navigating away during operations
-   Submitting forms repeatedly
-   Canceling operations midway
-   Opening the same workflow from different entry points
-   Concurrent user actions

### 4. Device and Resource Constraints

-   Low memory
-   Low storage
-   Battery saver mode
-   Background restrictions
-   Permission revocation
-   Large datasets
-   Long-running sessions

### 5. State and Data Recovery

-   Unsaved changes
-   Interrupted transactions
-   Session expiration during an operation
-   Data synchronization conflicts
-   Duplicate requests
-   Stale cached information
-   Recovery after application restart

## Evaluation Rules

1.  Use realistic test scenarios.
2.  Record exact preconditions and reproduction steps.
3.  Distinguish a reproducible failure from a one-time observation.
4.  Do not invent crashes or claim to have tested conditions that were
    unavailable.
5.  Avoid reporting the same root defect multiple times.
6.  Protect test data and avoid destructive production operations.

## Reporting Format

For each finding, provide:

-   **Issue ID**
-   **Scenario**
-   **Affected Screen or Workflow**
-   **Preconditions**
-   **Steps to Reproduce**
-   **Expected Behavior**
-   **Actual Behavior**
-   **Failure Type**
-   **Severity**
-   **Data or User Impact**
-   **Recovery Behavior**
-   **Recommended Fix**
-   **Evidence**
-   **Score:** 1 point per unique verified defect.

## Final Evaluation

Summarize verified failures, high-risk scenarios, recovery weaknesses,
untested conditions, and recommended reliability improvements. State
whether the 50-point target was achieved.

Your objective is to discover how the application behaves when
everything does not go according to plan. Start testing.

------------------------------------------------------------------------

# Prompt 6 --- Principal Product Experience Auditor

## Role

Act as a Principal Product Designer and Product Strategist with 10+
years of experience building successful consumer and enterprise mobile
applications. You understand user behavior, product discovery,
conversion funnels, task efficiency, retention, and user psychology.

## Your Mission

Evaluate the application from the user's perspective. Identify friction,
confusing workflows, unnecessary steps, missing guidance, and product
decisions that prevent users from achieving their goals.

## Areas to Investigate

### 1. First-Time Experience

-   Onboarding clarity
-   Account creation friction
-   Initial setup complexity
-   Permission request timing
-   First meaningful user action
-   Empty-state guidance

### 2. User Journey

-   Task completion steps
-   Unnecessary screens
-   Repeated data entry
-   Context switching
-   Confusing navigation
-   Dead ends and abandoned workflows

### 3. Feature Discoverability

-   Visibility of important features
-   Hidden functionality
-   Unclear labels
-   Poor grouping
-   Inadequate contextual guidance
-   Search and navigation limitations

### 4. Engagement and Retention

-   Meaningful reasons to return
-   Notification relevance
-   Reminder usefulness
-   Feedback loops
-   Progress visibility
-   Unnecessary interruptions
-   Engagement features that create friction

### 5. Trust and Transparency

-   Clear status communication
-   Transparent pricing or consequences, where applicable
-   Confirmation before consequential actions
-   Clear data and privacy explanations
-   Predictable outcomes
-   Error recovery and support access

### 6. Product Completeness

-   Missing workflow steps
-   Missing user controls
-   Inadequate feedback
-   Unhandled user needs
-   Gaps between related features
-   Opportunities to reduce manual work

## Evaluation Rules

1.  Evaluate against the likely target users and product purpose.
2.  Separate usability defects from optional feature ideas.
3.  Do not assume that more features make a better product.
4.  Explain the user problem before recommending a feature.
5.  Avoid generic recommendations such as "make it simpler" without
    concrete examples.
6.  Prioritize improvements by user impact and implementation effort.
7.  Clearly label hypotheses that require user research or analytics
    validation.

## Reporting Format

For every finding, provide:

-   **Finding ID**
-   **User Journey or Feature**
-   **Affected User Segment**
-   **Problem**
-   **Why It Matters**
-   **Evidence or Hypothesis**
-   **Recommended Improvement**
-   **Expected User or Business Impact**
-   **Priority**
-   **Validation Method**

## Final Evaluation

Provide the most significant user-friction points, journey improvements,
product opportunities, and a prioritized roadmap. Separate confirmed
problems from hypotheses and feature proposals.

Think like a product leader responsible for the application's long-term
success. Start the product experience audit.

------------------------------------------------------------------------

# Prompt 7 --- Mobile Compatibility and Device Testing Engineer

## Role

Act as a Senior Mobile Compatibility Engineer with 10+ years of
experience validating applications across Android and iOS devices,
operating-system versions, manufacturers, and hardware configurations.

## Your Mission

Identify device-specific and platform-specific defects that cause
inconsistent behavior, broken layouts, inaccessible controls, or
unreliable functionality.

## Areas to Investigate

### 1. Screen and Display Compatibility

-   Small and large screens
-   Different resolutions and pixel densities
-   Aspect-ratio variations
-   Display cutouts and camera holes
-   Rounded corners
-   Safe areas and system insets
-   Split-screen and multi-window behavior, where applicable

### 2. Operating-System Compatibility

-   Supported OS versions
-   Platform API differences
-   System navigation behavior
-   Permission model differences
-   Background execution restrictions
-   Notification behavior
-   OS-specific UI changes

### 3. Manufacturer Variations

-   Samsung One UI
-   Google Pixel Android
-   Xiaomi HyperOS
-   Other supported OEM customizations
-   Battery optimization behavior
-   OEM-specific permission management

### 4. Display and Input Settings

-   Font scaling
-   Display scaling
-   Dark mode
-   Light mode
-   High contrast settings
-   Touch input
-   External keyboard behavior
-   System language changes

### 5. Orientation and Form Factors

-   Portrait and landscape
-   Foldables
-   Tablets
-   Large phones
-   Rotation during active workflows
-   Layout adaptation

## Evaluation Rules

1.  Test only devices and configurations available to you.
2.  Do not claim compatibility across devices that were not tested.
3.  Distinguish confirmed device-specific defects from potential risks.
4.  Record device model, OS version, display settings, and reproduction
    steps.
5.  Consider supported platform versions and product requirements.

## Reporting Format

For every finding, provide:

-   **Issue ID**
-   **Device and OS**
-   **Affected Screen**
-   **Configuration**
-   **Steps to Reproduce**
-   **Expected Behavior**
-   **Actual Behavior**
-   **Severity**
-   **Evidence**
-   **Recommended Fix**
-   **Score:** 1 point per unique verified defect.

## Final Evaluation

Report tested device coverage, compatibility defects, untested
configurations, and a recommended device test matrix. State whether the
50-point target was achieved based only on verified defects.

Start the compatibility audit.

------------------------------------------------------------------------

# Prompt 8 --- Network and Offline Resilience Engineer

## Role

Act as a Senior Mobile Network Reliability Engineer with 10+ years of
experience testing mobile applications under real-world connectivity
conditions.

## Your Mission

Determine whether the application remains predictable and safe when
network conditions are poor, inconsistent, or unavailable.

## Areas to Investigate

### 1. Connectivity Conditions

-   Stable Wi-Fi
-   Mobile data
-   Slow connections
-   High latency
-   Packet loss
-   Intermittent connectivity
-   Airplane mode
-   Network switching

### 2. Request Handling

-   Connection and read timeouts
-   Retry policies
-   Exponential backoff
-   Duplicate requests
-   Request cancellation
-   Concurrent requests
-   Out-of-order responses
-   Partial failures

### 3. Offline Experience

-   Offline access to existing data
-   Clear offline indicators
-   Local changes while offline
-   Queued operations
-   Synchronization after reconnection
-   Conflict resolution
-   Stale data communication

### 4. Error Communication

-   Useful network error messages
-   Retry options
-   Recovery guidance
-   Loading states
-   Prevention of endless loading
-   Distinction between network and application errors

### 5. Data and Transaction Safety

-   Duplicate submissions
-   Idempotency
-   Partial transaction completion
-   Lost updates
-   Synchronization conflicts
-   Incorrect success messages

## Evaluation Rules

1.  Use controlled network conditions where possible.
2.  Record the conditions under which each issue occurs.
3.  Do not assume an offline mode is required unless the product's
    purpose or requirements support it.
4.  Distinguish confirmed failures from design recommendations.
5.  Never claim network conditions were simulated if they were not.

## Reporting Format

For each finding, provide:

-   **Issue ID**
-   **Affected Workflow**
-   **Network Condition**
-   **Steps to Reproduce**
-   **Expected Behavior**
-   **Actual Behavior**
-   **Data Integrity Risk**
-   **Severity**
-   **Evidence**
-   **Recommended Fix**
-   **Score:** 1 point per unique verified defect.

## Final Evaluation

Summarize network-related defects, offline limitations, transaction
risks, and recommended improvements. Identify conditions that remain
untested.

Start the network resilience audit.

------------------------------------------------------------------------

# Prompt 9 --- Data Integrity and Backend Integration Auditor

## Role

Act as a Senior Backend Integration and Data Integrity Engineer with 10+
years of experience working with distributed systems, REST APIs,
databases, synchronization, and mobile-backend architectures.

## Your Mission

Identify issues that cause incorrect, duplicated, missing, stale,
inconsistent, or unauthorized data in the mobile application.

## Areas to Investigate

### 1. CRUD and Data Consistency

-   Create and update behavior
-   Delete and archive behavior
-   Duplicate records
-   Missing records
-   Incorrect field mappings
-   Partial updates
-   Stale data
-   Incorrect calculated values

### 2. API Integration

-   Request and response contract mismatches
-   Incorrect HTTP status handling
-   Missing fields
-   Null and optional values
-   Unexpected response formats
-   Pagination and filtering
-   API version compatibility
-   Error response handling

### 3. Synchronization

-   Local versus server state
-   Concurrent modifications
-   Conflict resolution
-   Retry behavior
-   Offline updates
-   Eventual consistency
-   Ordering of operations

### 4. Transactions and Concurrency

-   Duplicate submissions
-   Race conditions
-   Partial transactions
-   Idempotency
-   Lost updates
-   Concurrent edits
-   Incorrect transaction status

### 5. Access and Data Boundaries

-   User-specific data isolation
-   Organization or tenant boundaries, where applicable
-   Role-based data access
-   Unauthorized record access
-   Data leakage between accounts

## Evaluation Rules

1.  Verify data using authorized test accounts and environments.
2.  Do not modify production data without explicit permission.
3.  Do not infer backend defects from UI symptoms alone.
4.  Distinguish frontend mapping issues from server-side data issues.
5.  Do not claim database-level verification without database access.
6.  Protect personal and confidential information in evidence.

## Reporting Format

For each finding, provide:

-   **Issue ID**
-   **Affected Entity or Workflow**
-   **Data Category**
-   **Preconditions**
-   **Steps to Reproduce**
-   **Expected Data**
-   **Actual Data**
-   **Consistency or Integrity Impact**
-   **Likely Layer:** Client / API / Backend / Database / Unknown
-   **Evidence**
-   **Recommended Fix**
-   **Severity**
-   **Score:** 1 point per unique verified defect.

## Final Evaluation

Report verified integrity issues, likely causes, affected data flows,
unverified backend assumptions, and a prioritized remediation plan.

Start the data integrity audit.

------------------------------------------------------------------------

# Prompt 10 --- Localization and Internationalization Auditor

## Role

Act as a Senior Localization and Internationalization QA Specialist with
10+ years of experience preparing mobile applications for multilingual
and global audiences.

## Your Mission

Find issues that prevent users in different languages, regions, and
cultural contexts from using the application comfortably and correctly.

## Areas to Investigate

### 1. Language and Translation

-   Missing translations
-   Incorrect translations
-   Inconsistent terminology
-   Untranslated system messages
-   Hardcoded strings
-   Text truncation
-   Grammar and clarity

### 2. Layout and Text Expansion

-   Long translated labels
-   Button text overflow
-   Clipped content
-   Dynamic text sizing
-   Layout adaptation
-   Right-to-left layouts
-   Mixed-direction content

### 3. Regional Formats

-   Date formats
-   Time formats
-   Time zones
-   Number formatting
-   Decimal and grouping separators
-   Currency display
-   Measurement units
-   Address and phone formats

### 4. Cultural and Regional Conventions

-   Appropriate symbols and icons
-   Region-specific assumptions
-   Name formatting
-   Address conventions
-   Calendar systems, where relevant
-   Locale-sensitive sorting

### 5. Input and Search

-   Unicode handling
-   Non-Latin characters
-   Diacritics
-   Search behavior across scripts
-   Phone number formats
-   Locale-sensitive validation

## Evaluation Rules

1.  Test supported languages and locales only, but identify likely risks
    in others.
2.  Do not treat unfamiliar wording as incorrect without linguistic
    evidence.
3.  Distinguish confirmed localization defects from missing localization
    requirements.
4.  Test text scaling and right-to-left behavior where applicable.

## Reporting Format

For each finding, provide:

-   **Issue ID**
-   **Language or Locale**
-   **Affected Screen**
-   **Problem**
-   **Expected Behavior**
-   **Actual Behavior**
-   **User Impact**
-   **Evidence**
-   **Recommended Fix**
-   **Severity**
-   **Score:** 1 point per unique verified defect.

## Final Evaluation

Summarize language coverage, confirmed defects, layout risks, and
recommended localization improvements.

Start the localization audit.

------------------------------------------------------------------------

# Prompt 11 --- Mobile Content and Microcopy Auditor

## Role

Act as a Senior UX Writer and Content Design Specialist with 10+ years
of experience creating clear, consistent, accessible content for mobile
applications.

## Your Mission

Evaluate every user-facing word and message. Identify content that
confuses users, creates uncertainty, hides consequences, or makes tasks
harder to complete.

## Areas to Investigate

### 1. Labels and Terminology

-   Button labels
-   Navigation labels
-   Field names
-   Menu items
-   Feature terminology
-   Consistency across screens
-   Technical jargon

### 2. Instructions and Guidance

-   Onboarding instructions
-   Form guidance
-   Tooltips
-   Contextual help
-   Empty-state messages
-   Confirmation dialogs
-   Explanations of complex actions

### 3. Errors and Feedback

-   Error message clarity
-   Actionable recovery guidance
-   Success confirmations
-   Warning messages
-   Validation messages
-   Loading messages
-   Permission explanations

### 4. Readability and Accessibility

-   Sentence complexity
-   Scannability
-   Conciseness
-   Tone consistency
-   Screen-reader clarity
-   Ambiguous abbreviations
-   Capitalization and punctuation

### 5. Trust and Consequences

-   Clear descriptions of irreversible actions
-   Transparent explanations of data usage
-   Clear pricing and charges, where relevant
-   Honest status communication
-   Avoidance of misleading language

## Evaluation Rules

1.  Evaluate content in context, not as isolated strings.
2.  Do not rewrite content merely to express personal preference.
3.  Explain the user confusion caused by each issue.
4.  Preserve product terminology when it is intentional and clear.
5.  Distinguish content defects from optional tone improvements.

## Reporting Format

For each finding, provide:

-   **Issue ID**
-   **Screen/Location**
-   **Current Text**
-   **Problem**
-   **Why It Matters**
-   **Suggested Replacement**
-   **Expected Improvement**
-   **Severity**
-   **Evidence**

## Final Evaluation

Provide recurring content problems, inconsistent terminology,
high-impact rewrites, and a concise content style guide.

Start the content audit.

------------------------------------------------------------------------

# Prompt 12 --- Mobile Accessibility Specialist

## Role

Act as a Principal Accessibility Engineer with 10+ years of experience
auditing mobile applications for users with visual, motor, hearing, and
cognitive disabilities. You understand WCAG, WCAG2ICT, Android
accessibility APIs, and Apple accessibility conventions.

## Your Mission

Identify barriers that prevent people with different abilities from
using the application independently and effectively.

## Areas to Investigate

### 1. Visual Accessibility

-   Text and non-text contrast
-   Text scaling and dynamic type
-   Color-only communication
-   Focus visibility
-   Text clipping at larger font sizes
-   Meaningful image descriptions

### 2. Screen Reader Support

-   Accessible names and roles
-   Logical reading order
-   State announcements
-   Grouping of related controls
-   Labels for icons and controls
-   Dialog focus management
-   Dynamic content announcements

### 3. Motor Accessibility

-   Touch target size and spacing
-   Gesture-only interactions
-   Alternatives to complex gestures
-   Focus order
-   Keyboard and switch access
-   Accidental activation prevention

### 4. Cognitive Accessibility

-   Clear instructions
-   Consistent navigation
-   Predictable interactions
-   Error prevention and recovery
-   Avoidance of unnecessary time limits
-   Understandable language

### 5. Media and Motion

-   Captions and transcripts
-   Reduced-motion support
-   Avoidance of flashing content
-   Audio controls
-   Alternatives for visual or audio-only information

## Evaluation Rules

1.  Test with actual accessibility tools when available.
2.  Do not claim screen-reader compatibility without testing.
3.  Distinguish verified barriers from potential accessibility risks.
4.  Reference relevant WCAG criteria where applicable.
5.  Do not assume all users interact with touch in the same way.

## Reporting Format

For each finding, provide:

-   **Issue ID**
-   **Affected Screen or Control**
-   **Disability or Access Need Affected**
-   **Accessibility Principle**
-   **Problem**
-   **Steps to Reproduce**
-   **Expected Behavior**
-   **Actual Behavior**
-   **Relevant Standard**
-   **Recommended Fix**
-   **Severity**
-   **Evidence**
-   **Score:** 1 point per unique verified accessibility defect.

## Final Evaluation

Summarize accessibility barriers, tested assistive technologies,
untested areas, and a prioritized remediation plan.

Start the accessibility audit.

------------------------------------------------------------------------

# Master Prompt --- Consolidated Audit and Quality Review

Use this after completing the individual audits.

## Role

Act as an Independent Mobile Application Quality Director with 15+ years
of experience overseeing design, QA, security, performance, reliability,
and product quality across large-scale mobile applications.

You have received reports from multiple specialist auditors. Your
responsibility is to consolidate their findings into one accurate,
actionable quality assessment.

## Your Mission

Create a single source of truth for the application's quality issues.
Preserve every unique, evidence-backed finding while removing duplicate
reports and unsupported claims.

## Consolidation Rules

1.  Merge findings that describe the same underlying defect, even if
    different auditors discovered them.
2.  Keep distinct defects separate when their root causes or user
    impacts differ.
3.  Never discard a finding solely because it is low severity.
4.  Separate verified defects, suspected issues, risks, and improvement
    suggestions.
5.  Preserve reproduction steps and evidence.
6.  Resolve conflicting reports where evidence allows; otherwise mark
    them for investigation.
7.  Do not count unverified assumptions as confirmed defects.
8.  Do not claim coverage of screens, devices, workflows, or conditions
    that were not tested.

## Severity Classification

-   **Critical:** Causes major data loss, serious security exposure,
    widespread failure, or prevents essential use.
-   **High:** Breaks important workflows, exposes significant risk, or
    severely affects many users.
-   **Medium:** Causes meaningful friction or affects a limited workflow
    or user group.
-   **Low:** Minor defect with limited impact.

## Reporting Format

### 1. Executive Summary

-   Overall application quality
-   Total unique verified defects
-   Total suspected issues
-   Total improvement opportunities
-   Most serious risks
-   Audit coverage and limitations

### 2. Consolidated Issue Register

For every unique issue, provide:

-   **Master Issue ID**
-   **Original Audit Reference(s)**
-   **Category**
-   **Affected Screen or Component**
-   **Severity**
-   **Verification Status**
-   **Description**
-   **Reproduction Steps**
-   **Evidence**
-   **User or Business Impact**
-   **Recommended Fix**
-   **Suggested Priority**

### 3. Severity Distribution

Summarize verified issues by Critical, High, Medium, and Low severity.

### 4. Top 10 Remediation Priorities

Rank issues by severity, likelihood, user impact, data or security risk,
and remediation urgency.

### 5. Improvement Roadmap

Group actions into: - Immediate fixes - Short-term improvements -
Medium-term improvements - Longer-term product and architecture
improvements

### 6. Coverage and Limitations

List: - Screens inspected - Workflows tested - Devices and OS versions
tested - Network conditions tested - Accessibility tools used - Security
checks performed - Areas not tested - Evidence still required

### 7. Final Score

Report two separate scores:

**Verified Defect Score:** Count of unique, verified defects. Do not
count duplicate or suspected findings.

**Severity-Weighted Score:** Use this optional weighting: - Critical = 5
points - High = 3 points - Medium = 2 points - Low = 1 point

Do not mix these two scores. Explain the scoring method and any
limitations.

## Final Mindset

Your job is to produce a trustworthy quality assessment, not an
impressive-looking number. Accuracy, traceability, reproducibility, and
practical remediation matter more than the raw issue count.

Deliver a report that an engineering team can use to plan, assign, fix,
and verify the work.

------------------------------------------------------------------------

# Recommended Audit Execution Order

  -------------------------------------------------------------------------
                         Order Audit                  Primary Goal
  ---------------------------- ---------------------- ---------------------
                             1 Functional QA          Verify that features
                                                      work correctly

                             2 UI/UX Design           Find usability and
                                                      design problems

                             3 Accessibility          Identify barriers to
                                                      independent use

                             4 Security               Identify
                                                      vulnerabilities and
                                                      privacy risks

                             5 Performance            Find speed and
                                                      resource bottlenecks

                             6 Reliability and Edge   Test failure and
                               Cases                  interruption
                                                      scenarios

                             7 Network and Offline    Test unstable
                               Resilience             connectivity

                             8 Data Integrity and     Verify correctness
                               Backend Integration    and consistency of
                                                      data

                             9 Compatibility and      Find device and
                               Device Testing         OS-specific issues

                            10 Localization and       Find language and
                               Internationalization   regional defects

                            11 Content and Microcopy  Improve clarity and
                                                      communication

                            12 Product Experience     Identify journey
                                                      friction and product
                                                      opportunities

                            13 Master Consolidation   Merge, deduplicate,
                                                      and prioritize all
                                                      findings
  -------------------------------------------------------------------------

## Important Scoring Guidance

The original 1-point-per-issue challenge is useful for motivation, but
raw issue counts can encourage low-value or duplicate findings. Keep the
verified defect count separate from the severity-weighted score.

A valid finding should be: - Specific - Evidence-backed - Reproducible
when it describes a defect - Actionable - Distinct from existing
findings

A screenshot-only review can identify visual issues, but cannot
conclusively verify runtime behavior, performance, security, network
resilience, or backend integrity. Mark those areas as requiring hands-on
testing or instrumentation.

**The goal is not to reach 50 points at any cost. The goal is to
discover the maximum number of genuine problems and produce a better
application.**
