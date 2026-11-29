### 🐛 Arabic PC: Hidden Period Key & Arabic Symbols Fix (v4.8.3)

* **Arabic PC Layout & Input:** when Gboard's native setting that hides the period key is on, `العربية PC` now hides the period key like every other layout and keeps the Arabic punctuation (`، ؟ ؛`) instead of switching to English symbols.
* **Root cause:** Gboard picks the bottom row, punctuation popups and symbol pages with conditions like `variant="arabic|arabic_two"`. The PC variant was missing from most of them, so it fell back to the Latin branch whenever the period key was hidden. The patch now scans every keyboard XML in the APK (instead of a fixed list of obfuscated file names) and adds `arabic_pc_custom` wherever stock `arabic` is listed.

* **Morphe metadata:** `patches-bundle.json`, `CHANGELOG.md` and `patches-list.json` on `main` are now published by the release workflow only after the `.mpp` is attached to the GitHub release, with `created_at` in UTC. Before, `main` could point Morphe at a release that did not exist yet, so update checks failed ("Metadata N/A"), the changelog stopped at 4.5.0 and the patch list stayed at 4.6.0.
