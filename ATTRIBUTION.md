# Attribution

**Nyawit TV** is a rebranded fork of [Luncher](https://github.com/CVasilakis/luncher)
by CVasilakis, used under the MIT License (see `LICENSE`, kept unchanged).

- Upstream: https://github.com/CVasilakis/luncher
- The app icon and TV banner are derived from Android Open Source Project artwork
  under the Apache License 2.0 (see `app/README.md` / `app/NOTICE`); in this fork
  only their background color was changed (deep forest green).

## Changes in this fork

- App label: **Nyawit TV** (`com.nyawit.tv_launcher`; code namespace unchanged)
- New default accent theme **Bahaya Sawit**: ember amber over deep forest greens,
  about the dangers of oil palm and its impacts
- Banner / launcher icon background recolored to deep forest green
- CI build in GitHub Actions (`.github/workflows/build-apk.yml`), ephemeral signing
  unless keystore secrets are configured

## Bundled photo wallpaper

`app/src/main/assets/sawit-wallpaper.jpg` is a 1920x1080 center crop of "Cloudy sunset
over the palm trees (Unsplash)" by Luca Bravo, released into the public domain under
CC0 1.0: https://commons.wikimedia.org/wiki/File:Cloudy_sunset_over_the_palm_trees_(Unsplash).jpg

## Bundled font

`ui/src/main/res/font/inter_variable.ttf` is Inter by the Inter Project Authors,
licensed under the SIL Open Font License 1.1 (see `OFL-Inter.txt` at the repo root):
https://github.com/rsms/inter
