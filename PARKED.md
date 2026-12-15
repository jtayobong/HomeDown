# Parked

Features we decided not to build for now. Don't start on one until it is picked up again. When that
happens, remove its entry here and record the decision in `DECISIONS.md`.

---

## One-tap enable via Shizuku

**Parked:** 2026-12-15 · **Planned branch:** `dev-shizuku-auto-enable` · **Code written:** none

**What it is.** A button that turns on HomeDown's accessibility service through Shizuku, so the user
doesn't have to go through Android's settings.

**Why it's parked.** Shizuku has many forks. Supporting them might lead to issues.

**What users do instead.** The guided steps in the app: try to turn on the service, allow restricted
settings in App info, then turn it on. Everything else in HomeDown works without Shizuku.

**Before picking it up again.**
- Decide which Shizuku versions or forks to support, and what the app does when it finds another one.
- Test turning on the service with each supported one on a real phone.
- Keep the guided steps as the fallback.
- Follow the rule in `CLAUDE.md` for changing `enabled_accessibility_services`: read the list first, add
  HomeDown, and never overwrite other services.
