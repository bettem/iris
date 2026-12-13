# Design system

- `_tokens.scss`: palettes (light, dark), type, spacing, radii, sizes, and the functions that read them (`color()`, `space()`, `radius()`, `font-size()`, `weight()`, `leading()`, `container()`).
- `_themes.scss`: turns the palettes into `--color-*` custom properties on `:root`, switched by `data-theme`.
- `_mixins.scss`: shared patterns (focus ring, form control, surface, container, stack, headings).
- `_base.scss`: reset and page defaults.
- `index.scss`: loaded once, from `main.tsx`.

Component styles are CSS modules that pull these in with `@use '@/styles/tokens' as *;` and `@use '@/styles/mixins' as *;`. Colors always go through `color()`, so both themes apply.
