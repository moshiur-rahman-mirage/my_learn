# App icons

Source of truth (referenced by `app.json`): `assets/icon.png`, `assets/android-icon-foreground.png`, `assets/splash-icon.png`.

1. Replace those assets (1024px, transparent where appropriate).
2. Either run `npx expo prebuild` (regenerates everything), or, to refresh only the
   native icon resources quickly: `python scripts/regen-android-icons.py` (needs Pillow).
3. Rebuild the app.

Note: `android/` is generated and untracked, so the script's output is lost on `prebuild --clean` (prebuild regenerates it from the same assets anyway).
