# Contributing to Boticaria

Thank you for your interest in contributing to **Boticaria**. This guide covers the branching workflow, design rules, and checks required before submitting a pull request.

## Project boundaries

Boticaria is strictly a local, offline demonstration app:

- **No network access:** Never add `INTERNET` permission, HTTP clients, cloud backends, analytics, telemetry, or ads.
- **No dangerous permissions:** Do not request `CAMERA`, `READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`, or `CALL_PHONE`. Use Android system contracts (`TakePicture` with `FileProvider`, `PickVisualMedia`, `ACTION_DIAL`).
- **No sensitive payment forms:** Never ask for or store credit/debit card details.
- **Generic fictional data only:** Never add real pharmacy chains, pharmaceutical labs, commercial brands, or real people's names, emails, phones, or photos. Product descriptions must remain neutral and refer to packaging rather than giving medical or dosage advice.

## Branching & pull request flow

1. **Branch from `dev`:** Feature and fix branches target `dev`. The `main` branch only receives changes from `dev` after a release candidate has been tested on a real device.
2. **One PR per change:** Keep each pull request focused on a single feature, bug fix, or documentation update. Fill in all sections of [`.github/pull_request_template.md`](.github/pull_request_template.md), including manual test steps when UI changes are involved.
3. **Small, clear commits:** Keep commits self-contained. Never commit `key.properties` or signing keystores.
4. **No new dependencies without discussion:** Avoid adding third-party dependencies unless strictly necessary and discussed first.

## Code & architecture rules

- **Architecture:** Follow MVVM (`ui` → `data` → `domain`) as documented in [`docs/arquitectura.md`](docs/arquitectura.md). Keep `domain/` in pure Java with no `android.*` imports. UI screens interact only with `BoticariaRepository` and `CartStore`, never with Room DAOs directly.
- **Java 11 & Android 7.0 (`minSdk` 24):** Do not use Java features above Java 11 (`record`, switch arrows, text blocks `"""`, pattern `instanceof`) or post-API 24 APIs (`List.of`, `Map.of`, `Set.of`, `String.isBlank`, `String.strip`, `String.repeat`, `Stream.toList`, `java.time`, `java.util.Base64`, `Objects.requireNonNullElse`).
- **Threading:** Never perform database or file I/O on the main thread; deliver repository `Callback<T>` results on the `main` executor. Never use `Thread.sleep` or `allowMainThreadQueries` outside tests.
- **Tests:** Business logic in `domain/` and `data/` must include JUnit 4 tests under `app/src/test/java/dev/yoner/boticaria/`. Room and Android component tests use Robolectric.

## Design, localization, and accessibility (`docs/diseno.md`)

All UI contributions must respect [`docs/diseno.md`](docs/diseno.md):

- **No hardcoded colors or sizes:** Use theme attributes (`?attr/colorPrimary`, `?attr/colorOnSurfaceVariant`, `?attr/colorSuccess`, etc.) and dimension resources (`@dimen/...`). Never call `Color.parseColor` or place `#RRGGBB` hex literals outside `res/values*/colors.xml` and vector illustrations (`img_*`, `ic_logo`, `ic_launcher_*`).
- **No hardcoded visible strings:** Place every visible string in both `app/src/main/res/values/strings_<area>.xml` (English) and `app/src/main/res/values-es/strings_<area>.xml` (Spanish) with identical keys. Use sentence case (e.g., "My cart", "Place order"). Include `one`, `many`, and `other` quantities in every Spanish `<plurals>` block.
- **Vector icons only:** Use vector drawables (`res/drawable/ic_*.xml`). Never use emojis as icons or inside UI text.
- **Accessibility & touch targets:**
  - Every interactive element must have a touch target of **48 dp or larger** (`@dimen/touch_target`).
  - Maintain at least **4.5:1** contrast for normal text in both light and dark themes.
  - Provide `android:contentDescription` on interactive or informative icons and set `android:importantForAccessibility="no"` on decorative images.
  - Mark screen/section headers with `accessibilityHeading="true"` and dynamic totals/stages with `accessibilityLiveRegion="polite"`.

## Required checks before opening a PR

Run both the static analyzer and the Gradle test/lint suite from the repository root:

```bash
# Static check on changed files (EN/ES string parity, no hardcoded colors/text, API 24 compatibility)
tool/verificar.sh dev

# Unit tests and Android lint (must pass with zero warnings)
./gradlew testDebugUnitTest lintDebug

# Release build check (verifies R8 and resource shrinking)
./gradlew assembleRelease
```
