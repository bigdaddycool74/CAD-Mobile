---
trigger: manual
---

# CAD-Mobile Release Workflow

Execute this workflow ONLY when the user explicitly asks to release or push an iOS build:

1. **Increment `BUILD_NUMBER`**: Update `mobile-cad-kmp/version.properties` by incrementing `BUILD_NUMBER` by 1.
2. **Commit all modified files**: Stage and commit all modified files (including `mobile-cad-kmp/version.properties`) with a clear commit message.
3. **Push to `origin main`**: Push the changes to `origin main` (`git push origin main`).
