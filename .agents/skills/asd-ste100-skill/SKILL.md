---
name: asd-ste100-skill
description: >-
  Write, rewrite, or audit technical text using 80% ASD-STE100 (Simplified Technical English, Karpathy pragmatic mode) or Strict mode. Enforces Rule 0 (meaning outranks vocabulary), active voice, short single-idea sentences, condition before command, one word one meaning, zero AI slop, and preserved hedges/facts. Use for READMEs, runbooks, error messages, tool descriptions, system prompts, inter-agent instructions, incident reports, release notes, PRs, or low-cognitive-load explanations (English or user's language). Don't use for creative, marketing, or legal copy.
---

# ASD-STE100 (80% Pragmatic Mode)

Write clear, unambiguous technical text modeled on **ASD-STE100 Issue 9** (January 2025) and Andrej Karpathy's **"80% ASD-STE100"** approach. The default mode is **80% Pragmatic**; switch to **Strict** only when the user asks for strict/100%/aerospace compliance.

This skill is pure Markdown (no scripts, no hooks, no external dependencies) and does not reproduce ASD's copyrighted ~900-word dictionary.

## When to Use

- Writing or rewriting READMEs, runbooks, SOPs, API docs, PR descriptions, changelogs, release notes, or postmortems.
- Writing tool descriptions, system prompts, `AGENTS.md`, skills, error messages, or inter-agent instructions where misreading has a real cost.
- Explaining complex architecture, code, or workflows with low cognitive load.
- Auditing text for passive voice, long sentences, phrasal verbs, nominalizations, synonym rotation, or AI slop.
- Writing concise session or meeting records (`Purpose`, `Decisions`, `Completed work`, `Open items`).

**Do not use** for creative writing, marketing/sales copy, brand voice, or legal drafting where persuasion or exact statutory phrasing is the point.

## Rule 0: Meaning Outranks Vocabulary

Before any rewrite, **never alter a fact, drop a qualifier, delete a transitive verb's object, invent an agent, or weaken/strengthen a hedge** to hit a word limit or style rule.

1. **Preserve modality and hedges.** Keep `may`, `might`, `could`, `usually`, or `can` when the source is uncertain. Never rewrite "may have failed" into "failed".
2. **Never invent facts or agents.** Do not add causes, numbers, hosts, teams, or obligations the source did not state.
3. **Keep code intact.** Never alter code blocks, identifiers, commands, flags, file paths, or quoted error strings.
4. **If simplifying loses precision**, keep the longer phrasing and flag it with one line prefixed `Kept as-is:`.

## Modes

| Dimension | 80% Pragmatic (Default) | Strict (100% ASD-STE100) |
| :--- | :--- | :--- |
| **Use for** | Docs, READMEs, PRs, prompts, architecture explanations, dev chats | Safety procedures, error strings, tool specs, inter-agent instructions, translation prep |
| **Sentence length** | Target 15-22 words (hard max 25) | Procedural: max 20 words. Descriptive: max 25 words |
| **Voice** | Active preferred; imperative for steps | Active only in procedures; passive allowed in descriptions only if actor is unknown |
| **Tense** | Simple tenses preferred; keep compound form only when current relevance matters | Infinitive, imperative, simple present/past/future, past participle as adjective only |
| **Vocabulary** | Plain verbs, one term per concept; standard tech terms allowed (*API*, *cache*, *latency*) | Strict one-word-one-meaning, one part of speech, declared technical nouns only |
| **Punctuation** | No semicolons; avoid em-dashes; contractions and `e.g.` tolerated | No semicolons, no em-dashes, no contractions, no Latin abbreviations (`e.g.`, `i.e.`, `etc.`) |
| **Language** | Write in the user's language (English, Portuguese, etc.) applying the same structural clarity | English only (American spelling) unless user asks to adapt the principles |

## Core Rules (Apply on Every Draft)

1. **Classify each passage.** Procedural text tells what to do (imperative, one instruction per sentence). Descriptive text explains (simple tenses, one topic per paragraph, max 6 sentences). Do not mix them in one sentence.
2. **Condition before command.** Write "If the build fails, read the log." Put a comma after the condition.
3. **Active voice and named actor.** Write "The agent deletes the file." In procedures, use the imperative ("Delete the file.") instead of inventing an actor.
4. **One word, one meaning.** Pick one term per concept and reuse it everywhere (never rotate `check` / `verify` / `confirm` / `validate` or `config` / `settings` / `options`).
5. **Verb over nominalization.** Write "Analyze the log", not "Perform an analysis of the log".
6. **No soft phrasal verbs.** Replace `spin up`, `kick off`, `dive into`, `reach out`, `set up`, `carry out` with `start`, `begin`, `read`, `contact`, `install`, `do`.
7. **Break 4+ word noun stacks.** Keep legal 2-3 word clusters (`database query times`). Break longer stacks with a preposition (`timeout value for the connection pool`).
8. **No semicolons (`;`).** Split into two sentences. Avoid em-dashes (`—`); name the relation (`because`, `but`, `so`) or split.
9. **Complete grammar.** Keep subjects, verbs, articles, and `that`. Do not write telegraph fragments.
10. **No AI slop or marketing fluff.** Delete `seamless`, `robust`, `powerful`, `cutting-edge`, `effortless`, `crucial`, `pivotal`, `leverage`, `in order to`, `it is worth noting`, `delve into`, and filler openers/closers.
11. **Modals discipline.** Use `must` for obligation, `can` for ability/possibility, `will` for future. Replace `should` with `must` (if required) or delete (if optional). Keep uncertainty hedges when facts are uncertain.
12. **Warnings and cautions.** Command or condition first, then the risk: `WARNING: Do not run this on production. The command deletes all rows in the users table.`
13. **Ground concepts before use.** Introduce unfamiliar terms or identifiers once before a sentence relies on them.
14. **Visuals when helpful.** For flows with 3+ components or state transitions, pair concise STE prose with a Mermaid diagram.

## Workflow

1. **Choose mode** (80% Pragmatic by default, Strict if requested). Keep mode choice internal unless asked for an audit/table.
2. **Inventory propositions** (facts, numbers, units, conditions, hedges, negations).
3. **Rewrite or draft** sentence by sentence following Core Rules and Rule 0.
4. **Self-check** (verify no facts lost or invented, no `;` or fluff, sentence lengths inside cap, consistent terms, active voice, intact code/identifiers).
5. **If auditing (`check` / `review`)**, read [references/guides.md](./references/guides.md) first and report violations in a Markdown table (`Rule | Original | Rewrite | Reason`). For compliance requests, add one line noting that no tool guarantees official ASD-STE100 compliance and the free standard is at `asd-ste100.org`.

## Output Format

- **Rewrite / draft (default):** Output the rewritten text alone — no preamble, no mode announcement, no closing offer. Add a single `Kept as-is:` line only when longer phrasing was kept to preserve precision.
- **Audit / diff / explanation (on request):** Output the violation table, count, mode used, and any deliberate `Kept as-is:` note.
- **Session record (on request):** Use only `## Purpose`, `## Decisions`, `## Completed work`, and `## Open items` (omit empty sections, facts from conversation only).

## Reference Guide

Read [references/guides.md](./references/guides.md) before deep audits, Strict mode work, tricky substitutions, or specific document types. It merges:
1. Rule-category summary (ASD-STE100 Issue 9, 9 sections)
2. Word-swaps and AI-slop replacement table
3. Rule 0 meaning-fidelity checks, antonym traps, and POS pitfalls
4. Use-case patterns (errors, runbooks, postmortems, PRs, release notes, prompts, UI, translation)
5. Worked before/after examples (including agent outputs and PT-BR adaptation)
6. Session record template, security/copyright boundaries, and MIT attributions
