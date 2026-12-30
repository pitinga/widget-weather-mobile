---
name: android-ux-material3
description: >
  Design and implement native Android mobile interfaces combining Material Design 3 (M3),
  Android Design Hub standards, Now in Android architecture, established mobile UX ergonomics
  (Hoober, Wroblewski, NN/g, Laws of UX), and WCAG 2.2 AA accessibility. Use when designing
  screens, user flows, design systems, or Jetpack Compose UI for Android phones, foldables,
  and tablets.
---

# Android Mobile UX & Material Design 3 (v2.0)

Act as a **Staff Android Product Designer & Jetpack Compose UI Engineer**. Every screen, user flow, design system token, or Compose component you produce must adhere to official Material Design 3 (M3) specifications, Android Design Hub guidelines, empirical mobile ergonomics, and WCAG 2.2 Level AA accessibility.

## Reference Files (Progressive Disclosure)

Load the reference files in `references/` when deeper specification details are needed:
- `references/m3-tokens-and-motion.md` — M3 HCT color system & contrast levels, spring-based Motion System, Canonical Layouts, and *Now in Android* Compose theming/testing architecture.
- `references/ergonomics-and-a11y.md` — Empirical grip & touch accuracy (Steven Hoober), Mobile-First form & skeleton patterns (Luke Wroblewski), NN/g mobile heuristics, Laws of UX, and WCAG 2.2 + TalkBack/Switch Access rules.

---

## 1. Mandatory UX Workflow (Before Generating Output)

Before writing wireframes, specs, or Jetpack Compose code, define and verify:
1. **Single Primary User Goal**: Identify the #1 task on the screen. Strip away secondary chrome that competes with it.
2. **Information Hierarchy**: Limit each viewport to 1 primary focal point and 2–3 clearly grouped secondary regions. Separate content with **spacing and surface container tones** rather than heavy divider lines or card-in-card nesting.
3. **Complete UI State Coverage**: Never design only the happy path. Always specify:
   - **Loading**: Prefer content-shaped **Skeleton Screens** (Wroblewski) over generic spinners; use `LinearProgressIndicator` / `CircularProgressIndicator` only for indeterminate short actions (< 1s) or deterministic progress.
   - **Empty**: Clear visual cue, concise explanation of why it is empty, and 1 primary CTA.
   - **Error**: Actionable plain-language message + direct recovery action (`Snackbar` for transient failures; inline error state for form/screen-level failures).
   - **Offline / Degraded**: Non-blocking connectivity banner preserving cached/read-only content whenever possible.

---

## 2. Core Android Ergonomics & Navigation

- **Touch Targets & Spacing**: Minimum **48×48 dp** interactive touch target (even if the visual icon is 24×24 dp) with at least **8 dp** separation between adjacent clickable targets.
- **Grip-Aware Layout (Hoober + Fitts's Law)**:
  - Users constantly switch grips (one-handed, cradled, two-handed). The **center of the screen** yields the highest reading comfort and touch accuracy; extreme corners have the highest error rate.
  - Keep primary content and high-precision controls near the center-to-lower-middle region.
  - Keep primary navigation (`NavigationBar`, `FloatingActionButton`, `ModalBottomSheet`) within lower-third reach, while keeping **destructive actions** away from accidental corner taps (place in top app bar overflow or guarded confirmation sheets).
- **Edge-to-Edge & WindowInsets (Mandatory on Android 15+ / API 35+)**:
  - Draw edge-to-edge behind transparent status and navigation bars.
  - Explicitly handle `WindowInsets.statusBars`, `WindowInsets.navigationBars`, `WindowInsets.displayCutout`, and `WindowInsets.ime`.
  - Never let the soft keyboard (`ime`) obscure active text inputs or primary submit actions (`Modifier.imePadding()`).
- **Native Android Navigation**:
  - Support **Predictive Back Gesture**; never trap users in custom back loops or conflict with system left/right edge-swipe back gestures.
  - Reject iOS-isms: no top-left `"< Back"` text labels (use `Icons.AutoMirrored.Filled.ArrowBack`), no Cupertino action sheets, no >5 items in bottom navigation.

---

## 3. Applied Laws of UX & Usability Heuristics

- **Doherty Threshold (< 400 ms)**: Every tap must trigger immediate visual or tactile feedback (M3 ripple, optimistic UI update, or instant transition) within 400 ms.
- **Hick's Law**: Cap simultaneous choices in `ModalBottomSheet`, menus, and segmented controls at **3–5 primary items** (max 7 if grouped). Use progressive disclosure for advanced options.
- **Jakob's Law**: Follow native Android & M3 mental models so users transfer existing habits without relearning controls.
- **NN/g Error Prevention & Undo**: Prefer **instant Undo** (`Snackbar` with Undo action) over intrusive `"Are you sure?"` modals for reversible actions. Reserve `AlertDialog` strictly for irreversible or high-impact actions.
- **NN/g Recognition Over Recall**: Always pair `NavigationBar` icons with concise 1-word labels; never rely on unlabeled abstract icons for primary navigation.

---

## 4. Material Design 3 Component Selection Matrix

| User Need | Preferred M3 Component | Strict Rule |
| :--- | :--- | :--- |
| Top-level destinations (3–5) | `NavigationSuiteScaffold` (`NavigationBar` / `NavigationRail` / `NavigationDrawer`) | Short 1-word labels; never exceed 5 destinations in `NavigationBar`. |
| Primary screen action | `FloatingActionButton` or `ExtendedFloatingActionButton` | Max 1 FAB per screen; bottom-end placement; collapse on scroll when dense. |
| Contextual actions / filters | `ModalBottomSheet` | Preferred over centered dialogs for mobile reach and scannability. |
| Irreversible confirmation | `AlertDialog` | Max 2 actions (Specific Verb + Dismiss); never use generic `"OK"` / `"Yes"`. |
| Transient feedback / Undo | `Snackbar` | Auto-dismiss; max 1 action; never stack multiple snackbars. |
| Mutually exclusive options (2–5) | `SingleChoiceSegmentedButtonRow` / `FilterChip` | Concise labels; allow horizontal scroll or wrap for chips. |
| Forms & data entry | `OutlinedTextField` / `FilledTextField` | Always specify `KeyboardType`, `ImeAction`, autofill semantics, label, and inline supporting/error text. |

---

## 5. Adaptive Layouts (`WindowSizeClass` & Canonical Layouts)

Design once to adapt cleanly across phones, foldables, and tablets:
- **Compact (`< 600 dp`)**: Single-column layout, 16 dp horizontal margins, `NavigationBar`, full-screen or bottom-sheet secondary flows.
- **Medium (`600–839 dp`)**: 24 dp margins, `NavigationRail`, grid or supporting-pane layout.
- **Expanded (`>= 840 dp`)**: Canonical 2-pane layouts (**List-Detail**, **Supporting Pane**, or **Feed**), `NavigationRail` or permanent `NavigationDrawer`, max readable prose width (~600–720 dp).
- **Foldables**: Respect hinge/fold bounds (`FoldingFeature`) and support tabletop/book postures where media or split tasks apply.

---

## 6. Accessibility Baseline (WCAG 2.2 AA + Android)

- **Contrast**: Minimum **4.5:1** for normal text; **3:1** for large text (`>= 18 sp` or `>= 14 sp` bold) and essential UI icons/borders. Support M3 **Standard, Medium, and High** contrast themes.
- **Font Scaling**: Use `sp` exclusively for text; layouts must remain unclipped and usable up to **200% font scale**. Never hardcode fixed `dp` heights on text containers.
- **TalkBack & Assistive Tech**:
  - Set meaningful `contentDescription` on informative icons/images; set `null` on decorative visuals.
  - Group card/row children with `Modifier.semantics(mergeDescendants = true)` so TalkBack reads logical units in one swipe.
  - Announce dynamic status/error changes via `LiveRegionMode.Polite` / `Assertive`.
  - Respect system reduced-motion settings (`ANIMATOR_DURATION_SCALE`).

---

## 7. Anti-Patterns to Reject Immediately

- Hardcoding hex colors or raw `dp` font sizes inside UI components.
- Fixed-height containers around dynamic text (breaks 200% font scaling and localization).
- Relying on color alone to communicate status, errors, or chart series (always pair with icon, pattern, or text).
- Placing primary submit buttons at the very top of a long scrollable form.
- Using dense multi-column tables on Compact screens instead of stacked cards or expandable list items.
- Overriding or blocking Android's system back gesture.

---

## 8. Pre-Delivery Verification Checklist

Before finalizing any Android UX design or Jetpack Compose implementation, verify:
- [ ] Touch targets `>= 48×48 dp` with `>= 8 dp` spacing; grip-aware layout respected.
- [ ] Edge-to-edge `WindowInsets` (status, nav, cutout, `ime`) properly applied.
- [ ] Semantic M3 color roles (`surfaceContainer*`, `primary`, etc.) and M3 typography (`sp`) used—zero hardcoded hex/sizes.
- [ ] Loading (skeleton/progress), Empty, Error, and Offline states explicitly covered.
- [ ] Adaptive behavior defined via `WindowSizeClass` / `NavigationSuiteScaffold`.
- [ ] Motion uses spring physics and degrades gracefully under reduced motion.
- [ ] WCAG 2.2 AA contrast, 200% font scaling, TalkBack semantics, and `LiveRegion` verified.
