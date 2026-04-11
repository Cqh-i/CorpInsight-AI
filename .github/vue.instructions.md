---
applyTo: "**/*.{vue,js}"
---

# Vue 3 / Vite Frontend Coding Standards

## Code Style

- Use **Options API** (not Composition API / `<script setup>`).
- Component file names: **PascalCase**, multi-word (`SnapshotForm.vue`, not `Form.vue`).

## UI Library

- Use **Element Plus** as the unified component library.

## State Management

- Use **Vuex** for global state.

## Styling

- Write styles in **SCSS**.
- Colors must use global theme variables `var(--ciai-color-*)` defined in `src/assets/styles/global.scss`. Hard-coded `#rrggbb` / `rgb()` / `rgba()` / `hsl()` values are forbidden.
- Dark mode: rely on `--ciai-color-*` automatic switching under `.dark` class. Do not pile `:root.dark` overrides in business components.
- Media queries: only handle `max-width: 768px` breakpoint for now.

## Directory Structure

```
frontend/src/
├── api/                  # API request modules
├── assets/
│   └── styles/           # Global styles, theme variables
├── components/           # Shared / reusable components
├── constants/            # Constants (localStorageKeys.js, etc.)
├── store/                # Vuex store
├── views/                # Page-level components
├── App.vue
└── main.js
```

## localStorage

- All keys must be defined in `src/constants/localStorageKeys.js`. Hard-coded key strings are forbidden.

## Testing

- Framework: **Vitest** + `@vue/test-utils`.
- Test file naming: `{ComponentName}.spec.js`, co-located with component or in `__tests__/`.

## Pre-commit Checklist

1. `npm run lint` — ESLint passes with zero errors.
2. `npm run test` — All unit tests pass.
3. Commit only after both checks succeed.
