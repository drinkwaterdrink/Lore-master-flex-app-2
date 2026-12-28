# LoreMaster Flex

**LoreMaster Flex** is a standalone, offline-first native Android studio for building, auditing, simulating, and exporting **SillyTavern V2/V3** and **Lumiverse** World Info lorebooks and **Character Cards (V2, V3, `.charx`)**.

Designed for writers, worldbuilders, and RP creators managing anything from compact starter worlds to 200+ entry interconnected lorebooks, LoreMaster Flex runs entirely on-device using local Room/SQLite storage—with optional **Bring Your Own Key (BYOK)** AI tooling that connects directly to the provider you choose.

---

## Highlights

- **100% Standalone & Offline-First** — Your worlds, lorebook entries, character cards, and prompt presets are stored locally on your device in Room SQLite with automatic crash-safe backups. No accounts, subscriptions, or third-party cloud lock-in required.
- **SillyTavern & Lumiverse Native Fidelity** — Full support for primary/secondary keys, selective logic (`AND_ALL`, `NOT_ANY`, `AND_ANY`, `NOT_ALL`), regex triggers, probability rolls, insertion depth/order, inclusion groups & overrides, sticky/cooldown/delay timers, recursion guards (`preventRecursion`, `excludeRecursion`, `delayUntilRecursion`), `<wi-exclude>` tags, outlets, and Dream Weaver multi-book splits.
- **Built for Large Lorebooks (190–250+ Entries)** — Heavy parsing, cross-referencing, recursion linting, activation simulation, and persistence run off the UI thread with bounded graph algorithms to prevent freezes and ANRs.
- **Bring Your Own Key (BYOK) AI** — Connect directly to **NanoGPT**, **OpenRouter**, **Google Gemini (Direct API Key)**, or any **Custom OpenAI-Compatible** endpoint (including local/self-hosted servers). Standalone APKs have zero dependency on Firebase or external preview backends.
- **Automated GitHub Releases** — Every push to `main` builds and publishes an installable Android APK directly to the repository's **Releases** page with consistent signing for seamless in-place updates.

---

## Workspace Stations (09 Stations + Live World Architect)

LoreMaster Flex organizes the full worldbuilding lifecycle into **9 dedicated stations** plus an always-available **Live World Architect** panel:

| # | Station | What It Does |
|---|---|---|
| **01** | **Worlds** | Multi-project Vault for managing all of your universes. Create new worlds, launch the **Lantern Harbor** guided sample (pre-loaded with linked entries, card, timeline, and a saved Test Lab regression case), switch active projects, import existing lorebooks/cards (as a new world or merged via Smart Import), duplicate, or export. |
| **02** | **Workbench** | Command dashboard for the active project—quick health snapshot, token budget telemetry, entry counts, active card status, **Draft World Overview** (extract cited premise, rules, Story Pillars, and open questions from existing/imported lorebooks), **Unified Review Queue** (batch-review Audit, Forge, Canon Expander, and Chat-to-Delta proposals with conflict guards), **World History & Checkpoints** (save labeled snapshots, diff changes, restore as revision/copy, or recover one deleted/modified entry), and rapid jumps into editing or auditing. |
| **03** | **Codex** | Full Lorebook & Character Card studio with **Detailed**, **Dense**, and **Compact** layouts, **3-state inline expandable entries** (Collapsed → Semi-Expanded preview → Full Inline while continuously scrolling), **Smart Collections** (`Missing triggers`, `Oversized (>500t)`, `Short stubs`, `Flagged in Audit`, `No folder`) and per-world **Saved Searches**, full-screen entry editor with **Writing Studio** prose passes (macro & conflict protection), Character Card V2/V3 Specimen viewer, Dream Weaver book filters (`Rules`, `Atlas`, `Cast`, `Dynamics`), Inclusion Group manager, Batch operations, Find & Replace, Event Groups, Token Budget editor, Blind-Spot synonym tester, and Chat-to-Delta updater. |
| **04** | **Create** | Create lorebook entries and character cards, start a resumable Character or Lorebook Table Read interview (with Quick/Deep modes, field locking, and optional AI suggestions), or open AI Forge. Character Table Read can create new cards or expand existing cards with per-field diff approval, and Lorebook Table Read lets you approve individual premise, rule, Story Pillar, and starter idea items before sending a draft to Forge. |
| **05** | **AI Forge** | **4-Stage Hybrid Agentic World Forge** for generating cohesive, canon-strict lorebooks from scratch or expanding your own written setting: <br>1. **Seed Reader & Idea Spark** — Unified **Core Entities** list & **Story Pillars** with *"Flesh Out My Idea"* (strict canon lock) or *"Quick Idea Spark"* modes, speculative intensity controls, and anti-cliché guardrails. <br>2. **Blueprint Architect** — Generates a structured multi-module blueprint before spending tokens on full prose. <br>3. **Batch Forger** — Forges full entries in batches with consistent tone, keys, and cross-references, immediate partial saving, **`Retry N Left`** batch resume, and per-item **Retry / Forge** controls with error display. <br>4. **Review & Commit** — Inspect, tweak, and commit forged entries straight into your Codex. |
| **06** | **Canon Expander** | Structural world gap analyzer that scans your existing lorebook for missing connective tissue (unwritten factions, referenced locations, power-structure gaps, everyday logistics) and proposes canon-constrained new entries—kept cleanly separate from contradiction/cleanup audits. |
| **07** | **Trace** | **Cross-Reference & Recursion Graph + Dual Canon Auditor + Canon Timeline**: <br>• **Interactive Recursion Graph** — Visualizes trigger chains, hubs, orphan entries, and recursive loops. <br>• **Real-Time Deterministic Auditor & Recursion Linter** — Catches runaway cascades, circular loops, missing keys, high token overhead, and offers one-tap `<wi-exclude>` and `preventRecursion` fixes with before/after previews. <br>• **AI Deep Auditor & Focused AI Audit** — Adaptive large-context batching with a **manual Audit Batches slider (`Auto / 1–12`)**, full-book orientation digest, unified live entry progress bar, per-batch resumable checkpoints, and automatic split-retry fallback. Ask AI / Draft AI Fix gives before/after diffs, and test opening greetings locally. <br>• **Canon Timeline & Chat-to-Delta** — Track story-time events, facts, beliefs, open threads, expiry notes, conflicts, and source-turn citations per world; extract RP chat deltas and log confirmed updates straight to the Timeline. [Audit and world book guide](docs/audit-guide.md) |
| **08** | **Test lab** | **Single-Turn & Multi-Turn Activation Simulator + Saved Regression Tests & Prompt Inspector** — Paste sample roleplay chat messages to test which entries fire, why they triggered (direct vs. recursive pass), selective logic evaluation, seeded probability rolls with Reroll, inclusion group weights/overrides, sticky/cooldown/delay state across turns, and live token budget usage. Save repeatable regression tests per world and tap any result to inspect the structured assembly trace and jump directly to entries in Codex. |
| **09** | **Settings** | Theme switching (**Light** & **Dark** *"Smoked Indigo & Porcelain"* palette), Codex display density, **AI Connection Profiles & BYOK** manager, and **Prompt Studio** (view, customize, and reset all 5 tailored stage system prompts—Seed Reader, Blueprint Architect, Batch Forger, AI Auditor, Canon Expander—plus Quick Prompts). |
| **AI** | **Live World Architect** | Context-aware worldbuilding co-pilot with **real scoped context** (`World index`, `Current entry`, `Current card`, `Selected` wired directly to outbound prompts), credential-free **View context** preview, **Ask why** advisory analysis (quoted evidence, canon vs. inference, competing interpretations), durable **History** receipts (preserving applied/rejected proposal states across restarts), diff-card proposals, persistent AI action logs with reasoning & diffs, **Copy Reasoning** + **Reasoning Text Size** slider, background foreground-service execution when minimized, and optional live reasoning / `<think>` tokens. |

---

## Standalone AI & BYOK Providers

AI features are completely optional—manual editing, importing, exporting, deterministic auditing, recursion linting, and activation simulation all work 100% offline.

When you want AI assistance, configure one or more **Connection Profiles** under **Settings → AI Connection Profiles & BYOK**:

| Provider | Highlights |
|---|---|
| **NanoGPT** | Live model catalog pull with built-in filters (**Subscription Included**, **All Models**, **Dashboard Visible**, **Paid / Pay-Per-Use**), context-length badges, and reasoning token support. |
| **OpenRouter** | Access hundreds of models via your OpenRouter API key with live `/models` lookup and custom model IDs. |
| **Google Gemini (Direct API Key)** | Direct REST calls to the Gemini API using your own API key—works cleanly in standalone APKs without Firebase. |
| **Custom OpenAI-Compatible** | Point to any `/v1/chat/completions` endpoint (OpenAI, Together, Groq, DeepSeek, Ollama, LM Studio, vLLM, etc.) with custom base URL and model ID. |

> **Privacy Note:** Saved API keys are encrypted locally on your device using **Android Keystore (AES-256-GCM)**, excluded from cloud backups and device-to-device transfers (`backup_rules.xml` & `data_extraction_rules.xml`), and transmitted **only** directly to the AI provider endpoint you configure. You can also toggle **Session-only key** to keep a key in RAM only until the app closes.

---

## Supported Import & Export Formats

LoreMaster Flex includes a universal codec (`LorebookAndCardCodec`) supporting bidirectional workflows across SillyTavern, Lumiverse, and Character Card ecosystems:

| Format | Import | Export | Notes |
|---|:---:|:---:|---|
| **SillyTavern V2/V3 JSON (Keyed Dictionary)** | Yes | Yes | Standard standalone World Info (`{"entries": {"0": {...}, "1": {...}}}`) |
| **SillyTavern V2/V3 JSON (Array Format)** | Yes | Yes | Sequential array format & embedded `character_book` lorebooks |
| **Lumiverse `WorldBookEntryDTO` JSON** | Yes | Yes | Preserves `entry_type`, `folder`, `outlets`, `exclude_greeting`, `use_regex`, and Lore Recall metadata |
| **Lumiverse Databank Markdown (`.md`)** | Yes | Yes | Long-form lore offloader referenced via `#slug` or `{{databank::slug}}` |
| **Character Card V2 / V3 PNG (`.png`)** | Yes | Yes | Reads & writes `chara` / `ccv3` PNG chunks (`tEXt` and raw/zlib-compressed `iTXt`), including embedded lorebooks |
| **CHARX / ZIP Packages (`.charx`, `.zip`)** | Yes | Yes | Extracts `card.json`, embedded lorebooks, and bundled assets |
| **Polyglot PNG + ZIP** | Yes | Yes | Dual-compatible card image + archive containers |
| **LoreMaster Universe Backup (`.json`)** | Yes | Yes | Full multi-entry + character card + project settings backup |

Imports handle UTF-8 BOMs, Android Storage Access Framework (SAF) display names, and allow choosing **Import as New World** or **Merge into Active World**.

---

### Import limits

Individual documents can be up to 32 MiB. CHARX archives can contain up to 512 files and folders and expand to at most 64 MiB. Card and lorebook metadata is limited to 4 MiB per archive member or PNG card chunk, with a 12 MiB combined archive metadata limit. Imported portraits are limited to 16 MiB, 16 megapixels, and 8,192 pixels per side. If an import exceeds a limit, the app reports the problem before applying any world changes.

## Installing & Updating from GitHub Releases

Download the [latest APK](https://github.com/drinkwaterdrink/Lore-master-flex-app-2/releases/latest/download/LoreMaster-Flex-latest.apk) from the [rolling Latest release](https://github.com/drinkwaterdrink/Lore-master-flex-app-2/releases/latest). Each successful staging build (`Staging-Antigravity` / `Staging-Codex`) replaces the APK at that link. Settings → About shows the installed version and build number. The release notes identify the source branch, commit, and signer. Android requires a compatible signer and will reject an older build as an in-place update.


### Quick Install on Android (Android 7.0 / API 24+)

1. Open the repository's **Releases** page on GitHub and select the latest release.
2. Under **Assets**, download **`LoreMaster-Flex-latest.apk`** (or the tagged release `.apk`).
3. Tap the downloaded `.apk` on your Android device and approve **Install unknown apps** if prompted.

### Seamless In-Place Updates

The Staging-Codex workflow uses the version committed in `version.properties`, runs tests and lint, and verifies the APK's package, version and signing certificate before publishing.

> **First-Time Migration Note:** If you previously installed an APK signed with a different key (for example, an older unsigned/ad-hoc debug build), Android requires uninstalling that older build once before installing the consistently signed GitHub Release APK. Export a **LoreMaster Universe Backup (`.json`)** before uninstalling if you want to preserve existing worlds.

### Optional: Custom Permanent Release Signing in GitHub Actions

By default, CI signs builds consistently using the repository's persistent debug keystore (or a cached fallback). If you prefer to sign GitHub Releases with your own private upload keystore, add these **Repository Secrets** in GitHub (**Settings → Secrets and variables → Actions**):

- `RELEASE_KEYSTORE_BASE64` — Base64-encoded `.jks` keystore (`base64 -w 0 my-upload-key.jks`) containing key alias `upload`
- `STORE_PASSWORD` — Keystore password
- `KEY_PASSWORD` — Key password for alias `upload`

When all three secrets are set, the workflow automatically builds and publishes a signed `release` APK (`:app:assembleRelease`).

---

## Tech Stack & Architecture

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (Adaptive & Edge-to-Edge)
- **Architecture:** MVVM (`ViewModel`, `StateFlow`, unidirectional UI state, Kotlin Coroutines on `Dispatchers.IO` / `Dispatchers.Default`)
- **Local Persistence:** Room SQLite (`androidx.room` + KSP) + atomic emergency snapshot backups + local preferences for BYOK connection profiles
- **Networking & Serialization:** OkHttp, Gson, Moshi, `org.json`
- **Image Loading:** Coil Compose
- **SDK Targets:** `minSdk = 24` (Android 7.0), `targetSdk = 36`, `compileSdk = 36.1`

### Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt               # Single-activity Compose shell & 9-station navigation
├── data/                         # Room DB, Lorebook/Card codecs, local persistence
├── engine/                       # Recursion linter, cross-ref & audit engine, activation simulator
├── model/                        # Lorebook, Character Card, Forge, Audit & BYOK models
├── network/                      # Standalone BYOK HTTP clients & AI orchestration service
├── ui/                           # Modular Compose screens, editors, modals & Material 3 theme
└── viewmodel/                    # Reactive state management & background job coordination
```

---

## Building From Source

### Prerequisites
- **JDK 21** (Temurin / OpenJDK)
- **Android SDK** with platform 36 / build-tools installed

### Commands

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run JVM unit tests (includes large-lorebook stress tests & standalone BYOK checks)
./gradlew :app:testDebugUnitTest
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Changelog

See [CHANGELOG.md](./CHANGELOG.md) for a complete, continuously updated history of features, performance improvements, and bug fixes.
