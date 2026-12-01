# CAD-Mobile Agent Guidelines

## Local-First Execution Rules
- **Edit locally only:** Modify code and verify compilation locally on Windows Desktop (`./gradlew :composeApp:compileKotlinDesktop` from `mobile-cad-kmp/`).
- **No automatic git or version changes:** NEVER increment `BUILD_NUMBER`, stage files, commit, or push to `origin main` unless the user explicitly says `"release"` or `"push an iOS build"`.
- **On-demand release:** Only when explicitly asked to release, read and follow `.agents/rules/release-workflow.md`.