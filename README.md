# Deutschland 2026 — Germany live wallpaper

An Android **live wallpaper** that shows a **different image on each home-screen
page**, crossfades when you swipe between pages, and adds a slow Ken Burns
zoom/parallax so it feels alive. Motion runs only while the wallpaper is visible
(it pauses when the screen is off), so it stays battery-friendly.

It ships with the Germany flag/football wallpapers as defaults, so it works the
moment you install it. Replace them with your own photos to make it yours.

---

## 1. Build the APK (GitHub Actions)

```bash
git init
git add .
git commit -m "Deutschland 2026 live wallpaper"
git branch -M main
git remote add origin https://github.com/<you>/deutschland2026-live.git
git push -u origin main
```

The **Build Live Wallpaper** workflow runs on push (or any `v*.*.*` tag, or from
the Actions tab). When it finishes, open the run and download the artifact
**`deutschland2026-livewallpaper-apk`** — it contains `app-debug.apk` (a debug
build, auto-signed, installs directly).

## 2. Install + apply

1. Copy `app-debug.apk` to the phone and tap it (allow "install unknown apps").
2. Open the **Deutschland 2026 Live** app and tap **Set as live wallpaper**, then
   confirm with **Set wallpaper**.
   (Or: Settings → Wallpaper → Live wallpapers → Deutschland 2026.)

## 3. Use your own photos  ←  this is the custom part

1. Put your images in **`app/src/main/assets/wallpapers/`**.
2. Use **one image per home-screen page**, named so they sort in order:
   `01.jpg`, `02.jpg`, `03.jpg`, ... (jpg, jpeg, png, or webp).
   - Page 1 shows image 01, page 2 shows image 02, and so on.
   - If you have more pages than images, it wraps around (page 4 → image 01).
3. Delete the default `01_flag.png` / `02_home.png` / `03_lock.png` if you don't
   want them.
4. Commit and push — the APK rebuilds with your photos.

Portrait images sized around **1080 x 2408** look best. Bigger photos are fine;
they are downsampled automatically.

### Tip: per-page only works if the launcher scrolls the wallpaper
Most launchers do this by default. In Nova: Settings → Desktop → **Scroll
wallpaper** (on). If wallpaper scrolling is off, every page shows image 01.

---

## How it works

`GermanyWallpaperService` is a standard `WallpaperService`. It reads the home
screen scroll position from `onOffsetsChanged`, maps the page index to an image,
crossfades on change, and applies a slow zoom + parallax in `onDrawFrame`. Images
are decoded downsampled as `RGB_565` and cropped to cover the screen with a
little horizontal slack for the parallax.

## Versions

AGP 8.5.2 · Gradle 8.7 · JDK 17 · compileSdk 34 · minSdk 21 · no external libraries
