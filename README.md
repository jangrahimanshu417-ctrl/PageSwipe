# PageSwipe v5.0 — Illuminated First Edition (Android APK Project)

## What's Inside This Package
1. **Illuminated Hardcover & Gilded Vellum UI (`MainActivity.kt`):**
   - Bound in a midnight-emerald cloth & leather hardcover frame with gilded corner filigree, a crimson silk bookmark ribbon, raised-rib collector's volumes on your shelves, and 3D perspective page-turn animations (`graphicsLayer { rotationY }`) with spring physics and haptics.
   - Guarantees full visibility for both the **Back-Cover Synopsis** and **Why Recommended** across both the compact cover screen and the **2:1 Open Book Spread** on unfolded screens.
2. **Full On-Device Preferences & Library Vault (`IlluminatedVault` in `Models.kt`):**
   - Permanently saves your Google Play Books connection state, custom-added titles, conversational shelf impressions (`Loved It`, `Liked It`, `Too Slow`, `Yet to Read`), Bookmarked Reading Bag items (including completion checkmarks), dismissed page turns, and active Genre/Pacing/Length/Mood filters in on-device storage (`SharedPreferences`).
3. **One-Click Cloud `.apk` Compiler (`.github/workflows/build-apk.yml`):**
   - Upload the extracted files to your `PageSwipe` GitHub repository and download **`PageSwipe-v5-Illuminated-APK`** (`app-debug.apk`) directly from the **Actions** tab.
