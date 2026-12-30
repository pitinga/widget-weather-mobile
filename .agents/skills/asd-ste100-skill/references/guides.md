# ASD-STE100 Merged Reference Guide

Consolidated, zero-dependency reference distilled from four MIT-licensed repositories. Does **not** reproduce ASD's copyrighted ~900-word Part 2 dictionary. Request the free authoritative PDF at [asd-ste100.org](https://www.asd-ste100.org/).

---

## 1. ASD-STE100 Issue 9 Rule Categories (Paraphrased Summary)

Issue 9 (January 2025) defines **53 writing rules across 9 sections**:

| Section | Focus | Key Takeaways for Software & Agents |
| :--- | :--- | :--- |
| **1. Words** | Approved words, one meaning, one POS, technical nouns/verbs, American spelling | Pick the plainest word and keep it consistent across the doc. Do not mix synonyms (`start`/`begin`/`initiate`). Keep domain nouns (`API`, `pod`, `container`), define unfamiliar ones once. |
| **2. Multi-Word Nouns** | Max 3 consecutive nouns | Keep clear 2–3 word clusters (`database query times`). Break 4+ word stacks with prepositions (`timeout value for the connection pool`). |
| **3. Verbs** | Simple tenses, no `-ing` verbs, active voice (3.6), verbs over nominalizations (3.7) | Prefer infinitive, imperative, simple present/past/future, and past participle as adjective. Avoid `has completed` unless current relevance carries meaning. Use `analyze` instead of `perform an analysis of`. |
| **4. Clarity** | Short sentences, complete grammar, vertical lists, connectors, articles | Keep subjects, verbs, articles, and `that`. Use `then`, `but`, `because`, `so` to show relations. Use vertical lists for 3+ parallel items or steps. |
| **5. Procedures** | Max 20 words, one instruction per sentence, imperative, condition first | `If the test fails, examine the log.` Notes give information only, never hidden instructions. |
| **6. Descriptions** | Max 25 words, one topic per paragraph, max 6 sentences | Most important fact first. Vary sentence length and frame so prose does not repeat the same opener three times in a row. |
| **7. Safety** | `WARNING` / `CAUTION` signal words, command/condition first, then risk | In software, apply to data loss, security risk, or production outages. Example: `WARNING: Do not run this migration on production. It deletes all rows in the users table.` |
| **8. Punctuation & Counts** | No semicolons (8.1), hyphens for tight compounds | Always split `;` into two sentences. Numbers, units, and code identifiers count as 1 token. In Strict mode also drop em-dashes, contractions, and Latin abbreviations (`e.g.`, `i.e.`, `etc.`). |
| **9. General Practices** | Rewrite structure when swap fails, no phrasal verbs (9.3), clear pronoun refs | Replace `set up`, `spin up`, `carry out`, `find out`, `reach out` with `install`, `start`, `do`, `find`, `contact`. Make clear what `it` and `this` refer to. |

---

## 2. Word Swaps & AI-Slop Removal

Use this table as a direction of travel (not a substitute for the official ASD dictionary). Always verify replacements against Rule 0.

| Avoid | Prefer |
| :--- | :--- |
| utilize, utilization | use |
| terminate, abort, cease | stop |
| commence, initiate, embark | start |
| shut | close |
| modify, alter | change |
| obtain | get |
| prior to / subsequent to | before / after |
| in order to / for the purpose of | to |
| in the event that | if |
| due to the fact that / in view of the fact that | because |
| as well as / furthermore / moreover | and / also |
| facilitate / foster / empower / bolster | help, support, let |
| functionality | function, feature |
| enables you to / allows you to | you can |
| perform an analysis / inspection of | analyze / inspect |
| addresses the issue / tackles | fixes the error / removes the fault |
| streamline | make simpler, make faster |
| enhance / elevate | improve / increase |
| harness / leverage | use |
| plethora / myriad | many (or exact count) |
| intricate / holistic | complex / full |
| out of the box / under the hood | by default / internally |
| gracefully handles | (state exact behavior: "retries 3 times, then stops") |
| e.g. / i.e. / etc. | for example / that is / (list the items) |
| and/or | pick one, or write "X, Y, or both" |
| spin up / kick off / dive into / delve into | start / begin / read, examine |
| reach out / circle back / touch base | contact / follow up |
| should / ought to | must (if required) or delete (if optional) |
| adequately / properly / sufficiently / approximately | exact value or concrete rule |
| simply, just, easily, seamless(ly), effortless(ly) | (delete) |
| robust, powerful, comprehensive, performant | (delete, or give measurement) |
| cutting-edge, state-of-the-art, groundbreaking, game-changer | new (or delete) |
| pivotal, crucial, paramount | important (or delete) |
| it is worth noting that, it is important to, in conclusion | (delete) |
| certainly, great question, I hope this helps, let me know | (delete) |

---

## 3. Rule 0: Meaning Fidelity, Antonym Traps & POS Pitfalls

A sentence made only of plain words that states something false or vague is **worse** than a sentence that keeps one flagged word.

### Four Safe Moves (in order)

1. **Restructure the sentence** to express the exact fact with simpler syntax.
2. **Use a plain verb phrase** (`get access to`, `make sure that`, `find the cause of`).
3. **Declare a technical noun or verb** in a short glossary note.
4. **Keep the accurate word** and flag it under `Kept as-is:` with the reason.

### Five Quick Fidelity Checks

1. **Proposition inventory:** List every fact, relation, number, unit, negation, and qualifier. Verify all survive in the rewrite.
2. **Substitution safety:** Confirm the replacement means the *exact same thing* in context.
3. **No invented agent:** If the source says "backups should be taken daily", do **not** invent "the teams must make backups daily". Reclassify as imperative ("Make backups daily.") or keep descriptive passive if actor is truly unknown.
4. **Keep transitive objects:** Do not turn "lets the platform scale" into "helps the platform increase" (increase *what*?). Write "lets you add more instances when load increases."
5. **Keep hedges & articles:** Never delete `may`, `might`, `could`, `can`, or `usually` when uncertainty is part of the claim. Do not put `a`/`an` before uncountable nouns (`high CPU use`, not `a high CPU use`).

### Antonym & Near-Miss Traps

| Do NOT substitute | For | Why it breaks meaning |
| :--- | :--- | :--- |
| `decrease` | lose, delete, corrupt | Decrease is a quantity change; loss is disappearance of data |
| `fall` | decrease, drop in value | In strict STE, `fall` means gravity only |
| `stop` | fail, crash, break down | A stop can be intentional; a failure is not |
| `find` | detect, monitor | Finding is one event; monitoring is continuous |
| `change` | migrate, convert, upgrade | `change` drops the specific operation |
| `make sure that` | verify, validate, formally test | Use only for simple confirmation, not formal verification |
| `many` / `much` | variable count (`multiple` instances) | Prefer `more than one` when count varies by design |

### Part-of-Speech (POS) & Derived-Form Pitfalls

In Strict mode, check words **by how they are used**, not as raw strings:
- **Imperatives look like nouns:** `Check the valve` uses `check` as a verb; in Strict ASD-STE100 `check` is approved as a noun only (`do a check of the valve`).
- **Noun-to-verb conversion:** Prefer `apply oil to the valve` over `oil the valve`, and `put the result in the cache` over `cache the result` (in Strict mode).
- **Past participles as adjectives:** They inherit their base verb's ruling (`installed` follows `install`; `required` fails if `require` is unapproved — use `necessary`).
- **Nominalizations:** Approval of a verb (`install`) does not automatically approve its noun (`installation`). Prefer the verb phrase when clearer.
- **`-ing` forms:** Use only as technical nouns or modifiers inside technical nouns (`load balancing`), not as progressive verbs.

---

## 4. Use-Case Patterns

- **Error messages (procedural):** Name what failed, why (if known), and what to do next. Keep quoted error text intact.
  - *Before:* `Oops! Something went wrong while attempting to establish a connection. Please ensure your credentials are properly configured.`
  - *After:* `Connection to the database failed. The password for user app was incorrect. Set DB_PASSWORD and connect again.`
- **Runbooks / SOPs (procedural):** Imperative, one command per step, condition first, `WARNING`/`CAUTION` before the risky step.
- **Incident reports / postmortems (descriptive, simple past):** State exact times, impact, known root cause, and write `unknown` for what is not yet confirmed. Keep hedges only where cause is uncertain.
- **Commit messages & PR descriptions:** Imperative subject line, concise descriptive body. Delete "this PR aims to".
- **Release notes / changelogs:** One entry, one change. Breaking entries start with the required action (`Update calls to /v2/users. The name field split into first_name and last_name.`).
- **Agent prompts, `AGENTS.md`, tool descriptions (procedural):** Condition first (`If tests fail, stop.`), one rule per sentence, one verb per action, `must` instead of `should`.
- **Chat replies (default prose):** Answer first. No filler openers/closers. No bold emphasis or em-dashes unless structure requires it. Use lists only for 3+ parallel items or ordered steps.
- **Translation / localization prep:** Use Strict mode (complete grammar, articles, `that`, no phrasal verbs, no idioms).
- **UI copy / empty states:** Short, literal, direct (`No projects yet. Create a project to start.`).

---

## 5. Worked Before / After Examples

### Example 1 — Tool Description (English, 80% Mode)
- **Before:** `This tool will attempt to synchronize state across the various backends that have been configured, and if a conflict is detected it may resolve it automatically depending on the strategy that has been set, or otherwise it will surface the conflict for manual review.`
- **After:** `The tool tries to synchronize state across the configured backends. If it finds a conflict, it reads the configured strategy. If the strategy allows automatic resolution, the tool may resolve the conflict automatically. If the tool does not resolve the conflict, it reports the conflict for manual review.`
- *(Preserves "tries to" and "may resolve" hedges while splitting 44 words into 4 short sentences.)*

### Example 2 — Error Message With Honest Uncertainty
- **Before:** `An error may have occurred while processing your request due to a possible mismatch in the expected data format, which could be caused by an outdated client version.`
- **After:** `An error may have occurred while processing the request. The data format may not match the expected format. An outdated client version could cause this mismatch.`
- *Kept as-is:* `may have occurred`, `may not match`, `could cause` (removing hedges would fabricate certainty).

### Example 3 — Portuguese (PT-BR) Adaptation (80% Mode)
- **Before:** `É importante notar que, a fim de realizar a inicialização adequada do serviço, deve-se efetuar a verificação prévia das credenciais configuradas no ambiente, evitando assim potenciais falhas inesperadas.`
- **After:** `Antes de iniciar o serviço, confirme se as credenciais do ambiente estão corretas. Isso evita falhas na conexão.`

---

## 6. Session Record Template

When asked to summarize or record a session, conversation, or meeting, include only sections that have content, using facts from the conversation only:

```markdown
## Purpose
What the user wanted.

## Decisions
- Decision and reason.

## Completed work
1. Action completed in time order.

## Open items
- Pending work or unresolved risk.
```

---

## 7. Security, Scope & Attributions

- **Security:** Pure Markdown instructions only. No bundled scripts, hooks, installers, network calls, or executable payloads.
- **Compliance boundary:** Unofficial clarity aid inspired by ASD-STE100 Issue 9. Not affiliated with or endorsed by ASD or STEMG. Cannot guarantee aerospace/defense compliance; human review is final.
- **Sources (all MIT-licensed):**
  - `danyuchn/asd-ste100-skill` (MIT, Dustin Yuchen Teng) — structural/lexical split, modality preservation, inter-agent lens, default output format.
  - `AminBlg/SimpleEnglish` (MIT, AminBlg) — Document vs Reply registers, word swaps, AI-slop removal, use-case patterns, concept grounding.
  - `nuelcyoung/asd-ste100` (MIT, Nuel Young Chukwunalu) — Rule 0 meaning fidelity, proposition inventory, antonym traps, POS/derived-form analysis.
  - `JAICHANGPARK/ASD-STE100` (MIT) — Karpathy 80% Pragmatic Mode table, multilingual principle, session record template.
