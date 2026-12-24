# Zendo Launcher v0.9 — Editorial Paper Sanctuary & Asymmetric Friction OS

Date: 2026-12-24
Status: Approved (Approach 2 — Complete Layer 1 Sanctuary + Modular Shield Architecture)

## 1. First Principles & Product North Star

### Addiction First Principles
1. **Willpower depletes by evening.** Prefrontal executive control drops after a day of decisions; limbic dopamine impulses win whenever access is 1–2 taps away.
2. **Compulsion is cue-driven and basal-ganglia fast.** Under autopilot, the thumb opens the same app before conscious awareness activates (< 1s).
3. **Urges peak and decay (urge surfing).** An acute craving wave subsides when interrupted with active somatic/cognitive friction rather than a passive countdown timer.
4. **Shame fuels relapse.** Raising cortisol via streaks, guilt copy, or scolding drives users back to instant dopamine relief.

### Product North Star
> **Zendo Launcher is an *Asymmetric Friction Environment* — intentional tools feel calm, light, and immediate, while addictive impulses feel heavy, slow, and stripped of reward, without relying on willpower.**

## 2. Neuroscience × Atomic Habits Mapping

| Atomic Habits Law | Environmental Implementation |
| --- | --- |
| **Make it Invisible** | Remove the tempting `Search apps` pill from Home's thumb zone; stop auto-opening the keyboard on drawer entry; move shielded apps (Social, Games, Browsers) into a collapsed **Quarantine Vault** in Strict mode; dim and quiet Home automatically during **Circadian Night Shield**. |
| **Make it Unattractive** | **Editorial Paper & Tactile Calm** surface (warm matte charcoal / sage paper, serif clock & quotes, macro-whitespace) contrasts sharply with noisy feeds. Calm reality mirror displays factual context (`Attempt #N today`, usage duration) without guilt. |
| **Make it Difficult** | Replace passive waiting with **Active Hold-to-Breathe** (haptic-synced organic orb); escalate friction by daily attempt count and Night Shield hours; require a typed real reason on repeat opens; enforce **Night Curfew + Emergency Pass** in Strict/Focus Lock; lock protection weakening behind **Ulysses Pact** cool-off (10m Calm / 30m Strict). |
| **Make it Unsatisfying** | Reward putting the phone down with a calm confirm haptic and quiet tally (`urges paused today`). Close porn/adult web vectors across all browsers via guided OS-native **Android Private DNS** (`adult-filter-dns.cleanbrowsing.org` / `family-filter-dns.cleanbrowsing.org`). |

## 3. Visual & Tactile Identity
- **Aesthetic:** Editorial Paper & Tactile Calm + Circadian Night Shield (Muji × Dieter Rams × Nothing/Dumb Phone clarity).
- **Typography:** Offline system `FontFamily.Serif` for editorial clock (`64.sp`, tabular numerals), screen titles, Breathing Chamber app names, and 1-line Daily Anchor; crisp humanist sans for dense lists and tabular secondary readouts.
- **Circadian Palette:**
  - *Warm Sage Paper (Light)*: `#ECEEE7` ground, `#E2E5DC` elevated, `#1C1E1B` ink, `#8F5B24` warm ochre accent (reserved for active Shield / Night state).
  - *Matte Charcoal (Dark)*: `#161617` ground, `#201F1E` elevated, `#ECE9E2` ink, `#C98A4B` warm ochre accent.
  - *Night Shield (Active 22:00–06:00 or Focus Lock)*: `#0E0E0F` ground, `#171616` elevated, `#CFCBC2` dimmed ink, `#B87B3E` ochre accent.
- **Motion & Haptics:** Critically-damped spring press feedback (`0.985f`), smooth screen transitions respecting `reduceMotion`, rubber-band vertical swipe-up to drawer, tactile alphabet scrubber rail with per-letter haptic ticks, and 1-second haptic pulses synchronized to the breathing orb.

## 4. Hybrid 2-Layer Architecture & Approaches Considered

| Approach | Summary | Decision |
| --- | --- | --- |
| **Approach 1** | Visual & Gate polish inside existing screens only | Rejected — leaves Settings bloated, no Quarantine Vault, no Private DNS/Shield Hub, harder to add Layer 2. |
| **Approach 2** | **Complete Layer 1 Sanctuary + Modular Shield Hub (Selected)** | **Selected** — zero-surveillance, 100% smooth on sideloaded Android 13+ APKs (no Restricted Settings blocker), ships dedicated Shield Hub, Quarantine Vault, Breathing Chamber, Ulysses Pact, Notification Hygiene, Private DNS, and prepares a clean slot for Layer 2. |
| **Approach 3** | Layer 1 + Layer 2 (`VpnService` + `AccessibilityService`) in one release | Rejected — high OS/OEM risk and sideload Restricted Settings friction would slow validation of daily UX and friction ergonomics. |

## 5. Shield Profiles & Layer Boundary
- **Calm Mode (Default):** Escalating hold-to-breathe friction, Night Shield dimming, browser night shield toggle, optional Ulysses Pact (10m cool-off), visible drawer with quiet markers.
- **Strict / Recovery Mode (Opt-in Switch):** Quarantine Vault collapses shielded apps out of A–Z browse, Night Curfew removes normal `Continue` in favor of 25s hold + typed commitment phrase (`i choose to break my quiet`), Ulysses Pact always active (30m cool-off daytime, locked during Night Shield).
- **Dumb Phone Focus Lock:** Instant 25m / 60m / 2h / Until morning lock applying Night Curfew friction and hiding non-essential temptations behind active status.
- **Layer 2 (Phase 2 — Deep Shield Slot):** Documented honestly as "Phase 2 · Coming soon" inside Shield Hub for future opt-in on-device Local DNS VPN and optional Recents/Notification guard. No `INTERNET`, `AccessibilityService`, or `VpnService` permissions are declared in v0.9.

## 6. Three Addiction Vectors
1. **Social Media & Feeds** (`SocialAppDefaults` + Discord, Telegram)
2. **Heavy Games** (Mobile Legends, PUBG, Free Fire, Genshin, Honkai, Wuthering Waves, Wild Rift, COD Mobile, Roblox, Supercell games, Minecraft)
3. **Browsers & Adult Web Vectors** (Chrome, Brave, Firefox, Opera, Edge, Samsung Internet, DuckDuckGo, UC, Kiwi, Vivaldi, Yandex, Mi Browser, HeyTap) — auto-shielded during Night Shield when `nightShieldBrowsers` is enabled, paired with OS Private DNS setup guide.
