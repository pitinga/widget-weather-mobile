# Material Design 3: Tokens, Motion & Reference Architecture

Distilled from official Google specifications: **Material Design 3 (`m3.material.io`)**, **Android Design Hub (`developer.android.com/design/ui/mobile`)**, and **Now in Android (`github.com/android/nowinandroid`)**.

---

## 1. M3 Color System (HCT & Surface Hierarchy)

Material 3 uses the **HCT (Hue, Chroma, Tone)** color space to guarantee perceptually accurate contrast across Light, Dark, and Dynamic Color themes.

### Semantic Color Roles (Never Hardcode Hex)
- **Accent Roles**: `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer` (same pattern for `secondary`, `tertiary`, `error`).
- **Surface Hierarchy (Preferred over Drop Shadows)**:
  Use tonal surface roles to express elevation and visual grouping:
  1. `surface` / `surfaceDim` / `surfaceBright` — Base canvas.
  2. `surfaceContainerLowest` — Recessed areas or high-contrast white cards in light mode.
  3. `surfaceContainerLow` — Subtle elevated cards/containers.
  4. `surfaceContainer` — Default navigation bars, sheets, and standard containers.
  5. `surfaceContainerHigh` — Dialogs, search bars, prominent interactive containers.
  6. `surfaceContainerHighest` — Highest-emphasis static surfaces or filled chips/fields.
- **Content & Borders**: `onSurface` (high emphasis text), `onSurfaceVariant` (secondary text/icons), `outline` (meaningful borders like `OutlinedTextField`), `outlineVariant` (subtle decorative dividers).

### Dynamic Color & Contrast Levels
- Support **Dynamic Color** (`dynamicLightColorScheme` / `dynamicDarkColorScheme`) on Android 12+ (API 31+) with a curated brand fallback scheme.
- Provide **Standard**, **Medium**, and **High** contrast color schemes (generated via Material Theme Builder) to honor Android's system contrast setting.

---

## 2. M3 Typography & Shape Scales

### Typography (`sp` Only)
| Role | Typical Use |
| :--- | :--- |
| `displayLarge/Medium/Small` | Hero numbers, short expressive headers (rare on small phones). |
| `headlineLarge/Medium/Small` | Screen titles, key section breaks. |
| `titleLarge/Medium/Small` | Top app bar titles, card headers, dialog titles. |
| `bodyLarge` (16 sp) / `bodyMedium` (14 sp) | Primary readable copy (never drop body reading text below 14 sp). |
| `labelLarge/Medium/Small` | Buttons, tabs, chips, navigation bar labels, metadata badges. |

### Shape Scale
- `extraSmall`: `4.dp` (menus, snackbars, text fields)
- `small`: `8.dp` (chips, rich tooltips)
- `medium`: `12.dp` (cards, small FABs)
- `large`: `16.dp` (extended FABs, nav drawers, large cards)
- `extraLarge`: `28.dp` (dialogs, bottom sheets, large containers)
- `full`: `CircleShape` (pills, standard buttons, badges, search bars)

### Grid & Spacing
- Strict **8 dp baseline grid** (4 dp permitted for tight icon-to-label micro-spacing).
- Standard horizontal margins: **16 dp** (Compact), **24 dp** (Medium/Expanded).

---

## 3. M3 Motion System (Spring Physics)

M3 replaces rigid linear/cubic-bezier timings with **physics-based springs** so animations feel responsive, natural, and interruptible mid-flight.

### Two Spring Categories
1. **Spatial Springs** (position, size, bounds, shared-element transitions):
   - Slight controlled overshoot allowed for expressive warmth (e.g., `dampingRatio = 0.8f` to `0.9f`, `stiffness = Spring.StiffnessMediumLow` to `Medium`).
   - Example: expanding a FAB, opening a container transform, dragging/snapping a `ModalBottomSheet`.
2. **Effects Springs** (opacity, color, elevation tint):
   - **Zero overshoot** (`dampingRatio = Spring.DampingRatioNoBouncy` / `1.0f`).
   - Fast and crisp (`stiffness = Spring.StiffnessMedium` to `High`).
   - Example: state color changes, fade-in of loaded content, ripple settle.

### Motion Rules
- **Interruptible**: Animations must smoothly redirect if the user taps or gestures mid-transition.
- **Predictive Back**: Use standard AndroidX Navigation / Compose predictive back transitions so swiping from the edge previews the previous destination.
- **Reduced Motion**: Always respect system animator scale (`ANIMATOR_DURATION_SCALE == 0f`) by replacing spatial motion with instant cuts or short crossfades.

---

## 4. Canonical Adaptive Layouts

From Android Design Hub & Material 3 Adaptive (`androidx.compose.material3.adaptive`):
1. **List-Detail (`ListDetailPaneScaffold`)**:
   - Compact: List screen navigates to Detail screen.
   - Expanded: Side-by-side list (left, ~360–412 dp) + detail (right, flexible).
2. **Supporting Pane (`SupportingPaneScaffold`)**:
   - Main focus pane (e.g., document, media, map) + secondary contextual pane (comments, controls, metadata) that collapses into a `ModalBottomSheet` on Compact screens.
3. **Feed**:
   - Configurable multi-column `LazyVerticalGrid` / `LazyVerticalStaggeredGrid` adapting column count to `WindowSizeClass` width.

---

## 5. Now in Android (NiA) Architecture Best Practices

Use Google's official **Now in Android** reference app patterns for Compose UI structure:
- **Design System Module (`core:designsystem`)**:
  - Centralize `Theme.kt`, `Color.kt`, `Type.kt`, `Shape.kt`, `Background.kt`, and `Tint.kt`.
  - Expose thin branded wrappers around M3 primitives (e.g., `AppButton`, `AppNavigationBar`, `AppTopAppBar`) so product feature modules never import raw styling decisions.
- **State Hoisting & Unidirectional Data Flow (UDF)**:
  - Keep Composables stateless where possible (`state: UiState`, `onAction: (UiAction) -> Unit`).
  - Use sealed interfaces for UI states (`Loading`, `Empty`, `Success`, `Error`).
- **Visual Regression & Accessibility Testing**:
  - Pair `@Preview` annotations with multi-configuration preview packs: Light + Dark, Font Scale `1.0f` & `2.0f`, Compact + Expanded widths.
  - Validate visual fidelity automatically in CI via screenshot testing (e.g., **Roborazzi** or **Paparazzi**) and Compose Semantics tests.
