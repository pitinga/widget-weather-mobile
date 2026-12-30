# Mobile Ergonomics, UX Heuristics & WCAG 2.2 Accessibility

Distilled from **Steven Hoober** (*Designing Mobile Interfaces* / UXmatters empirical studies), **Luke Wroblewski** (*Mobile First*), **Nielsen Norman Group (NN/g)**, **Jon Yablonski** (*Laws of UX*), and **W3C WCAG 2.2 Level AA + Android Accessibility Guidelines**.

---

## 1. Empirical Mobile Ergonomics (Steven Hoober)

Avoid oversimplified "green/red thumb arc" diagrams. Empirical observation of thousands of real-world mobile users shows:
- **Dynamic Grips**: Users continuously shift between one-handed thumb use (~49%), cradled palm + other-hand index/thumb (~36%), and two-handed typing (~15%).
- **Center-Screen Sweet Spot**: Users naturally scroll content to the **middle third** of the viewport to read and tap accurately. Touch precision is highest in the center and drops sharply near screen edges and corners.
- **Actionable Layout Rules**:
  1. Place primary reading content and precision interactive controls in the **center** of the screen.
  2. Place top-level navigation and primary creation actions (`NavigationBar`, `FAB`) at the **bottom** for low-effort reach, keeping targets generously sized (`>= 48×48 dp`).
  3. Never place destructive actions (`Delete`, `Discard`, `Reset`) in the bottom corners where palm/thumb brushes cause accidental taps.
  4. Never require horizontal edge-swipes on list items that conflict with Android's system back gesture.

---

## 2. Mobile-First Interaction & Forms (Luke Wroblewski)

- **Ruthless Input Reduction**: Ask only for data strictly required right now. Replace text inputs with sensible defaults, chips, pickers, or toggles whenever possible.
- **Contextual Keyboards & Autofill**:
  - Always set exact `KeyboardOptions(keyboardType = ..., imeAction = ...)`: e.g., `KeyboardType.Email`, `KeyboardType.Phone`, `KeyboardType.Number`, `ImeAction.Next`, `ImeAction.Done`.
  - Enable Android Autofill (`ContentType` semantics) for credentials, addresses, and payment fields.
  - Format masks automatically (dates, phone numbers, currency) without rejecting spaces or dashes typed by the user.
- **Inline Validation**: Validate on blur or after a brief debounce—never scream red errors before the user finishes typing a field.
- **Skeleton Screens Over Spinners**:
  - Render structural placeholders matching the incoming layout to reduce perceived wait time and prevent jarring layout shifts (CLS).
  - Reserve circular spinners for button-level submissions or transitions under 1 second.
- **Progressive Disclosure**: Show essential summary information first; reveal advanced settings or secondary metadata via expandable sections or `ModalBottomSheet`.

---

## 3. NN/g Mobile Heuristics & Laws of UX

| Principle | Concrete Android Implementation Rule |
| :--- | :--- |
| **Visibility of System Status** (NN/g) | Show immediate pressed ripple, disabled/loading button state during network calls, and clear progress indicators for multi-step flows. |
| **Error Prevention** (NN/g) | Prefer Undo via `Snackbar` for reversible deletes. Use clear helper text and input constraints to prevent invalid states before submission. |
| **Recognition Rather Than Recall** (NN/g) | Pair icons with 1-word labels in `NavigationBar` and key actions. Keep search history / recent filters visible. |
| **Fitts's Law** | Make frequent primary CTAs wide, prominent, and close to natural thumb resting zones; keep infrequent/dangerous controls smaller and further away. |
| **Hick's Law** | Limit top-level destinations to 3–5 and bottom-sheet action lists to 5–7 grouped items. Break complex forms into short steps. |
| **Jakob's Law** | Respect standard Android patterns (back arrow top-start, overflow `MoreVert` top-end, pull-to-refresh, standard share sheet). |
| **Doherty Threshold** | Acknowledge every tap within **< 400 ms** via ripple, optimistic state update, or immediate navigation transition. |

---

## 4. WCAG 2.2 Level AA & Android Accessibility Checklist

### Visual & Contrast
- **Text Contrast**: `>= 4.5:1` for normal text; `>= 3:1` for large text (`>= 18 sp` regular or `>= 14 sp` bold).
- **Non-Text Contrast**: `>= 3:1` for active input borders, toggle tracks, icons conveying meaning, and focus indicators.
- **Color Independence**: Never convey error, success, or selection purely via color; combine with icons, bolding, underlines, or explicit text labels.
- **Reflow & Font Scaling**: Layouts must remain legible and functional at **200% system font scale** and display size scaling without horizontal clipping or overlapping text.

### TalkBack, Switch Access & Voice Access
- **Content Descriptions**:
  - Meaningful icons/images: concise description of the **action or meaning** (e.g., `"Filter results"`, not `"Funnel icon"`).
  - Purely decorative imagery: `contentDescription = null`.
- **Semantic Grouping**:
  - Use `Modifier.semantics(mergeDescendants = true)` on clickable cards and list rows so TalkBack reads the entire item in a single focus stop instead of 5 separate swipes.
  - Use `Modifier.clearAndSetSemantics` when combining complex text/badge layouts into one clean spoken phrase.
- **Role & State Semantics**:
  - Declare explicit `Role` (`Role.Button`, `Role.Checkbox`, `Role.Switch`, `Role.Tab`) and `stateDescription` (e.g., `"Expanded"` / `"Collapsed"`, `"Selected"`) on custom interactive composables.
  - Mark section headers with `Modifier.semantics { heading() }` for fast TalkBack heading navigation.
- **Dynamic Updates (`LiveRegion`)**:
  - Attach `liveRegion = LiveRegionMode.Polite` to inline validation errors, filter result counts, and status banners so screen readers announce changes without moving user focus.
- **Focus Traversal Order**:
  - Ensure logical top-to-bottom, start-to-end traversal order for hardware keyboards, D-pads, and Switch Access (`Modifier.semantics { isTraversalGroup = true }`).
- **Touch Target Size (WCAG 2.2 2.5.8 + Android)**:
  - Enforce Android's stricter **48×48 dp** minimum (exceeds WCAG's 24×24 CSS px baseline) via `Modifier.minimumInteractiveComponentSize()`.
