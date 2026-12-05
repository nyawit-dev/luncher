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
