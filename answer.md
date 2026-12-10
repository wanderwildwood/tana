KIND: fix
TITLE: Cabinet 0.9.31: updated a JSON library used in tests for security
VERSION: 0.9.31
CORE: no
CHANGE: fix
NOTES: Updated the org.json library used in unit tests to the latest patched version (20260719) to address CVE-2026-59171. The app's runtime JSON parsing uses the Android platform's built-in org.json, which is unaffected. No user-facing changes.
---
1: yes, proceed with release
