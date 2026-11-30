# PageSwipe — Collector's Edition (v2.4.0)

Built for **Samsung Galaxy Z Fold 7** (Unfolded Two-Page Spread + Cover Screen) and Android.

## What's New in v2.4.0
1. **Z Fold 7 Two-Page Hardcover Spread Mode**: Automatically detects unfolded aspect/width (`>= 680px`, plus a manual top-bar toggle) to render a left plate with a 3D clothbound cover, gyroscope/pointer foil sheen, proportional page-edge thickness, and woven silk match ribbon alongside a right cream-vellum page with drop-cap typography and central gutter shadow.
2. **Interactive First-Page Flip (`180°` Y-axis)**: Tap any hardcover to flip to the back-cover blurb and 5-line prose voice opening hook.
3. **Custom Ex-Libris Bookplate PNG Generator**: Renders a vintage burgundy-and-brass collector's plate with your **HJ** monogram, archetype, and top 3 DNA traits to PNG.
4. **Study Lamp Ambient Soundscapes & 25-Min Sprint Timer**: Procedural Web Audio rain, crackling hearth, and vinyl lo-fi warmth (100% offline).
5. **Mood & Time Window Quick Filters**: One-tap pills for *Weekend Binge (<320p)*, *Late-Night Mind-Bender*, *Palette Cleanser*, and *Deep Focus Non-Fiction*.
6. **Why You'll Love / Might Skip Split Callout**: Green-flag and red-flag micro-bullets on every card.
7. **Series & Author Continuity Tracker**: Automatically promotes Book #2 with a *Next in Series* badge when Book #1 is Loved/Liked, and suppresses sequels when Book #1 is marked *Too Slow* or *DNF*.
8. **Google Play Books Takeout / Goodreads CSV / JSON Importer**: Bulk-import your library in the **Import/Vault** tab.
9. **DNF "Stopped Midway %" Slider & Top 3 "Up Next" Queue**: Weighted early drop-off calibration (`<35%`) plus pinned priority reads with runtime estimates and a 3D Cloth Spine Streak Shelf.

---

## Option A: Install Immediately on Android as a Standalone App (PWA — Zero PC Required)
1. Extract this `.zip` into a clean folder on your phone or host the folder via any static server (e.g., Termux `npx vite --host`, GitHub Pages, Vercel, or Netlify).
2. Open the URL in **Chrome** or **Samsung Internet** on your Galaxy Z Fold 7.
3. Tap **Menu (⋮) → Add to Home screen / Install app** — it installs with a custom clothbound `PS` icon and runs full-screen offline (`sw.js` cache `pageswipe-v2.4.0-collector`).

## Option B: Build a Native Android APK (Capacitor 8)
```bash
npm install
npm run build
npx cap add android
npx cap sync android
npx cap open android
```
In Android Studio, select **Build → Build Bundle(s) / APK(s) → Build APK(s)** to install `app-debug.apk` directly onto your Z Fold 7.
