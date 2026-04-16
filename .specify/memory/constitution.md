<!--
Sync Impact Report
==================
Version change: 1.0.0 → 1.1.0
Added sections: Rules to Follow (technology stack, git workflow, coding style, testing mandate)
Removed sections: N/A
Modified principles: N/A
Templates requiring updates:
  ✅ .specify/templates/plan-template.md — Technical Context section now has fixed stack values (Java 25, Spring Boot 4.0, Vaadin, PostgreSQL); Constitution Check updated
  ✅ .specify/templates/spec-template.md — no structural change required; stack constraints inherited via Constitution Check
  ✅ .specify/templates/tasks-template.md — test tasks are now MANDATORY (not optional) per Rule 9; template note updated
Follow-up TODOs: None
-->

# post-it Constitution

## Core Principles

### I. Spec-First Development

Every feature MUST begin with an approved specification in `specs/`. No implementation work
may commence before the spec is written, reviewed, and accepted by the team. Specifications
MUST capture user stories with acceptance scenarios, functional requirements, and measurable
success criteria. Ambiguity in the spec MUST be resolved through `/speckit.clarify` before
planning begins.

### II. Test-Driven Implementation

TDD is NON-NEGOTIABLE. The Red-Green-Refactor cycle MUST be followed for all implementation
work. Tests MUST be written first, confirmed to fail, and only then may implementation begin.
Each user story MUST have at least one independently runnable test that validates the story
in isolation. Skipping TDD requires explicit written justification in the plan's Complexity
Tracking section.

### III. Incremental & Independent Delivery

Features MUST be decomposed into independently testable and deployable user stories.
Each user story MUST deliver standalone value — a working slice of functionality that can be
demonstrated without requiring other stories to be complete. Stories MUST be prioritised (P1,
P2, P3…) and implemented in priority order. Cross-story dependencies that break independence
are not permitted unless documented and approved.

### IV. Simplicity (YAGNI)

The simplest solution that satisfies the specification MUST be preferred. Complexity MUST be
justified — if a design decision deviates from the simplest option, the reason MUST be
recorded in the Complexity Tracking table of the plan. Abstractions, patterns, and additional
dependencies are only introduced when proven necessary by current requirements.

### V. Observability & Traceability

All features MUST include logging for significant operations and error paths. Structured,
human-readable output is required. Every task MUST be traceable to a user story (via story
labels in tasks.md) and every story to a requirement in spec.md. Changes MUST be committed
incrementally, with clear commit messages referencing the relevant spec/story.

## Rules to Follow

### Technology Stack

- **Language**: Java 25 MUST be used. No other JVM language is permitted unless explicitly
  approved via a constitution amendment.
- **Framework**: Spring Boot 4.0 MUST be used as the application framework.
- **UI**: Vaadin MUST be used for all user interface components. No alternative frontend
  framework may be introduced.
- **Database**: PostgreSQL is the ONLY permitted database. No other storage engine (relational
  or otherwise) may be introduced without a constitution amendment.

### Git & Collaboration

- **Push approval**: Every push to any shared branch MUST be reviewed and accepted by a human
  before merging. Automated or unreviewed merges are not permitted.
- **Commit messages**: Every commit message MUST include the co-authorship trailer:
  ```
  Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
  ```
  and MUST identify the developer responsible for the change (name or handle) in the message
  body or subject line.

### System & Security

- **Privileged commands**: Any command or operation requiring system administrator (root/sudo)
  privileges MUST NOT be executed without explicit human confirmation first. The agent MUST
  pause, describe the command and its effect, and wait for approval before proceeding.

### Coding Style

- **Prefer clarity over abstraction**: When choosing between an abstraction and a direct
  reimplementation, prefer the rewrite. Abstractions MUST only be introduced when the same
  logic is used in three or more independent places, or when the abstraction demonstrably
  reduces risk. Over-engineering is a violation of this rule.

### Testing Mandate

- **All tasks MUST have tests**: Every implementation task MUST be accompanied by at least one
  automated test. Tasks without tests MUST NOT be marked complete. This rule overrides any
  "tests are optional" language in other templates or documents — for this project, tests are
  always required.

## Development Workflow

The canonical workflow for every feature follows these ordered phases, enforced by Spec Kit
commands:

1. **Specify** (`/speckit.specify`) — Write the feature spec with user stories and requirements.
2. **Clarify** (`/speckit.clarify`) — Resolve ambiguities before design begins.
3. **Plan** (`/speckit.plan`) — Produce the implementation plan, data model, and contracts.
4. **Tasks** (`/speckit.tasks`) — Generate dependency-ordered tasks from the plan.
5. **Implement** (`/speckit.implement`) — Execute tasks following TDD; commit after each task or
   logical group.

Phases MUST NOT be skipped. If a phase produces no artefact (e.g., no contracts needed), the
agent MUST document the reason in the plan.

## Quality Gates

The following gates MUST pass before progressing to the next phase:

- **Spec gate**: All user stories have acceptance scenarios and measurable success criteria.
- **Constitution check** (plan gate): Implementation plan explicitly verifies compliance with
  all five principles before Phase 0 research begins.
- **TDD gate**: All tests for a user story are written and confirmed failing before any
  implementation code is written.
- **Story gate**: Each user story is independently testable and passing before the next story
  begins.
- **Commit gate**: No uncommitted changes may exist when starting a new workflow phase.

## Governance

This constitution supersedes all other development practices and guidelines for the post-it
project. All pull requests and code reviews MUST verify compliance with the Core Principles.

**Amendment procedure**:
1. Propose the amendment in writing, describing the change and rationale.
2. Obtain team approval (or solo sign-off for single-contributor projects).
3. Update this file, increment `CONSTITUTION_VERSION` per semantic versioning rules, and set
   `LAST_AMENDED_DATE` to the amendment date.
4. Update all dependent templates and runtime guidance files as described in the Sync Impact
   Report embedded at the top of this file.
5. Commit with message: `docs: amend constitution to vX.Y.Z (<summary>)`

**Version**: 1.1.0 | **Ratified**: 2026-04-15 | **Last Amended**: 2026-04-15
