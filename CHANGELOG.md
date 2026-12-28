# Changelog

All notable changes to **LoreMaster Flex** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

---

## [Unreleased]

## [1.0.60]

### Fixed
- **Architect Scope Picker Wired to Outbound Prompt (`M-INT-02`)**: Extracted `GeminiLoreService.buildArchitectScopedContext(...)` and passed `architectScope` + `multiSelectedEntryUids` into `askArchitectCoPilot(...)` so `World index`, `Current entry`, `Current card`, and `Selected` (including Codex's `"Use as Sources (AI)"`) actually scope which full bodies are sent to the model.
- **Forge `enabledProcedural` / `enabledGenerators` Sync (`M-FRG-03`)**: Unified Architect context and codec deserialization to read `enabledGenerators` first (falling back to `enabledProcedural` for legacy backups) so toggling procedural systems in Forge UI updates Architect immediately.
- **HTTP Idle Timeouts & Automatic 429 / 5xx Retry (`M-AI-03`)**: Replaced `readTimeout = 0` with `connectTimeout = 15s` / `readTimeout = 120s` and added up to 2 automatic retries with exponential backoff (`1s`, `4s`) honoring `Retry-After` headers on HTTP `429 / 502 / 503 / 504`.
- **Architect Proposal History Persistence (`M-INT-03`)**: Persisted `proposalProjectId`, `proposalRevision`, and proposal metadata (`id`, `actionType`, `title`, `summary`, targets, `isApplied`, `isRejected`) so applied/rejected diff states survive app restarts.
- **Honest Repair Wrapper Naming (`M-AUD-04`)**: Deprecated `repairAllCriticalAndMajorIssues()` in favor of `repairAllSafeAuditIssues()`.
- **Unit Tests**: Added `ArchitectContextTest` coverage for all 4 Architect scopes, `enabledGenerators` sync, `shouldRetryHttpCode`, and `parseRetryAfterMs`.

## [1.0.59]

### Fixed
- **Modern 2026 Model Output Cap Uncap (`M-AI-11`)**: Added `ModelCapabilityRegistry` recognizing `Kimi K3.2 Flash`, `GLM-5.4`, `DeepSeek V4.1 Flash 1214`, `Gemini Helium`, `Muse Glimmer 1.5`, and `Amazon Ergo 1.0`. Replaced the hardcoded `4,096 / 8,192 / 16,384` `max_tokens` clamp with **`Auto Output Cap (Model Max)`** (`useAutoMaxTokens = true` by default, `65K–131K+` automatic ceiling, plus manual override slider up to `131K`).
- **Google AI Studio Endpoint & Header Auth (`M-AI-01`)**: Normalized native REST endpoints by stripping any trailing `/openai` suffix and moved the API key from `?key=` query string to the `x-goog-api-key` header.
- **Full-Book Digest for Canon Expander & Chat-to-Delta (`M-CTX-02`)**: Replaced the `entries.take(20)` blind spot with a cohesive full-book digest (`buildCohesiveFullBookDigest`, up to `28,000` chars) prioritizing matching/constant entries while keeping awareness of entries `#21+`.
- **Lumiverse `use_group_scoring` Export Bug (`M-COD-05`)**: Stopped hardcoding `use_group_scoring = true` in `UniversalExporter`.
- **Safe UID-Only Card↔Entry Sync (`M-CC-02`)**: Stopped matching by `comment.startsWith(card.name)` so cards like `"Finch"` cannot overwrite unrelated entries like `"Finch (the bird)"`.
- **Forge Compile Safety (`M-FRG-01` & `M-FRG-02`)**: Stopped fabricating `"Name:/Details:/Connected:"` placeholder stubs for blank/unforged plans (skips & reports them clearly) and stopped silently overwriting shorter real manual entries by length heuristic.
- **Asset Hash Validation (`M-SEC-04`)**: Guarded `AssetRepository.loadAssetBytes` / `hasAsset` with a strict `^[a-fA-F0-9]{64}$` SHA-256 regex.

### Added
- **Adaptive Large-Context Batching & Manual Batch Count Sliders (`M-AUD-06`)**: Added `AuditReview.batchesAdaptive` (auto-packing modern 1M-context models at `~18K` input tokens per batch so a 40K-token lorebook completes in **2–3 cohesive batches** with full-book orientation digest and per-batch checkpoint saving), plus **Audit Batches** (`Auto / 1–12`) and **Forge Batches** (`Auto / 1–12`) sliders and unified entry-range progress bars (`Entries X–Y of TOTAL · Batch B/N`).
- **Unit Tests**: Added `ModelCapabilityAndBatchingTest` covering modern model caps, Google endpoint normalization, 40K-token adaptive & manual batching, `use_group_scoring` export fidelity, and path-traversal rejection.

## [1.0.58]

### Fixed
- **Deep Audit Reasoning-Model Cutoff & Resilient Parsing**: Lowered `AuditReview.BATCH_CHARS` from `28,000` to `18,000` and capped primary/comparison batches at `10` entries so verbose reasoning models finish thinking and emit valid JSON instead of hitting output-token caps mid-sentence. Added a concise-reasoning system prompt hint, automatic one-level **split-retry** when a batch truncates before JSON (for batches with >4 entries), `AuditReview.parseResilient(...)` so a single malformed or paraphrased row no longer discards valid findings in the same batch (while keeping `parse(...)` strict for tests), and real error-detail reporting in the incomplete-batches summary.
- **Reasoning Viewer `↓ Latest` Pill Overlap**: Added `36.dp` bottom content padding inside `ReasoningThoughtViewer` so the floating jump-to-latest pill no longer covers the bottom line of thought text when auto-follow is paused.

### Added
- **Codex 3-State Inline Expandable Entries**: Tapping an entry row in Codex now cycles inline between **Collapsed → Semi-Expanded (6-line preview + keys + quick actions) → Full Inline (complete selectable body, full primary/secondary keys, activation/recursion chips, and `Open Full Editor`)** while staying inside the scrollable list so you can keep scrolling smoothly to the next entry.
- **Unit Tests**: Added `AuditReviewTest` coverage for the `10`-entry batch cap and `parseResilient(...)` malformed-row skipping.

## [1.0.57]

### Added
- **Alternate Greeting Naming Labels (Roadmap Phase 4)**: Added `alternateGreetingNames` on `CharacterCardV2` with backward-compatible serialization, inline label editing in Character Card Studio, and automatic index alignment when reordering, swapping with primary, or deleting alternate greetings.
- **Staged Multi-Format Export Batch (Roadmap Phase 2)**: Added a **`STAGED BATCH EXPORT`** section inside `UniversalExporterModal` to prepare **Lumiverse WorldBook DTO + SillyTavern V2 Dict + Markdown Databank** off the UI thread with per-item `Ready / Saved / Failed` status, byte sizes, and independent **`Save` / `Retry`** actions.
- **Portable Backup with Optional Checkpoint History (Roadmap Phase 3)**: Added `LorebookAndCardCodec.exportPortableBackupJson(...)` plus an **"Include checkpoints in backup"** toggle and **`Copy Backup`** action inside **Workbench → World History**.
- **Unit Tests**: Added `RoadmapFinalPolishTest` covering greeting-name alignment, explicit checkpoint inclusion/omission, and multi-target export staging.

## [1.0.56]

### Fixed
- Added missing `OutlinedButton` import in `VaultScreen.kt` for the `Try Guided Sample: Lantern Harbor` button introduced in `v1.0.55`.

## [1.0.55]

### Added
- **"Use as Sources (AI)" Multi-Select Drafting**: Added a button inside Codex's multi-select batch toolbar that attaches selected parent entries directly to World Architect (`SELECTED_ENTRIES` scope) for grounded follow-up drafting.
- **Suggest Timeline Events (Story Director Pattern)**: Added **`Suggest Timeline`** beside **`Extract Deltas`** in **Trace → Timeline** to extract reviewable `EVENT / FACT / BELIEF / THREAD` candidates from a pasted transcript with entry linking and explicit **`Add to Timeline`** / **`Dismiss`** approval.
- **Guided Sample World**: Added **`Try Guided Sample: Lantern Harbor`** in the **Worlds** vault — creates a compact sample world with 4 linked entries, 1 character card, 2 timeline events, and a pre-saved Test Lab activation regression case.
- **Unit Tests**: Added `TimelineSuggestAndSampleTest` verifying deterministic classification, entry linking, fenced JSON parsing, and unknown-UID filtering.

## [1.0.54]

### Added
- **Unified Cross-Feature Proposal Review Queue (Roadmap Phase 5)**: Added `ProposalQueueModels` + `ProposalQueueEngine` and `ProposalReviewQueueDialog` accessible from **Workbench → Review Queue**. Pulls Audit (distinguishing `Rule` vs `AI`), AI Forge, Canon Expander, and Chat-to-Delta proposals into one persistent per-world queue with `Pending / Accepted / Skipped / Conflict / Failed / Applied` states, quick skip reasons (`Keep canon`, `Duplicate`), expandable Before → Proposed diffs, manual-edit conflict detection, **`Rebase & Retry`**, and an automatic safety checkpoint before applying accepted items.
- **Unit Tests**: Added `ProposalReviewQueueTest` covering conflict blocking, retry/decision preservation, new-entry creation, and JSON persistence with dismissal reasons.

## [1.0.53]

### Added
- **Smart Import Conflict Preview (Roadmap Phase 2)**: Merging files into an existing world now opens `SmartImportReviewDialog` with detected contents, card/entry conflict detection, per-item **`Keep Both` / `Replace` / `Skip`** controls, an **`Import as New World Instead`** escape hatch, and an automatic safety checkpoint before merging.
- **Export History (Roadmap Phase 2)**: Tracks the last 20 exports per world (`format`, `fileName`, `sourceRevision`, size) inside `UniversalExporterModal` alongside durable `ReviewOrigin.EXPORT` receipts.
- **Single / Deleted Entry Checkpoint Restore (Roadmap Phase 3)**: Expanded diffs inside `WorldHistoryDialog` now offer one-tap **`Restore #UID`** (for deleted entries) and **`Revert #UID`** (for modified entries) buttons with full Undo support.
- **Unit Tests**: Added `SmartImportAndSingleRestoreTest` covering Smart Import conflict resolution, export history JSON persistence, and checkpoint diff snapshot extraction.

## [1.0.52]

### Added
- **Android Keystore BYOK Credential Vault & Session-Only Keys (Roadmap Phase 1)**: Added `ByokCredentialVault` using native Android Keystore **AES-256-GCM** encryption (`loremaster_byok_vault`, excluded from both cloud backups and device-to-device transfers in `backup_rules.xml` and `data_extraction_rules.xml`). Existing plaintext keys migrate automatically on load and are only scrubbed after verifying encrypted decryption matches. Added a **Session-only key (keep in RAM only)** toggle in Connection Profiles for zero-disk-write sessions.
- **Unit Tests**: Added `ByokCredentialVaultTest` covering encrypted persistence, session-only RAM clearing, and safe migration failure fallback.

### Fixed
- Fixed the `v1.0.51` compile error in `UniversalExporter.previewEntrySplit` (`entry.copy(content = ...)` instead of `STEntry(content = ...)` where `uid` is required).

## [1.0.51]

### Added
- **Interactive Oversized-Entry Split Preview (Roadmap Phase 2)**: Replaced blind 2x splitting with `EntrySplitPreviewDialog` and real paragraph / sentence / line boundary detection (`UniversalExporter.previewEntrySplit`). Preview both sides and their token counts, move the split boundary interactively with `◀ Earlier` / `Later ▶` or slider, edit both titles, and keep all triggers, selective logic, recursion guards, and placement intact by default. Atomic single-sentence entries safely refuse to create empty sides.
- **Alternate Greeting Reordering, Inline Edit & Swap-to-Primary (Roadmap Phase 4)**: Added `↑` / `↓` reorder buttons, inline editing, and a **Swap with Primary (`first_mes`)** button on every alternate greeting card inside Character Card Studio so you can reorganize openings without losing existing text.
- **Unit Tests**: Added `EntrySplitTest` covering sentence-boundary splits, atomic-entry guards, activation-rule preservation, and simulator verification.

## [1.0.50]

### Added
- **Durable World Checkpoints & History Restore (Roadmap Phase 3)**: Added an atomic per-world `WorldCheckpointStore` (retention capped at 15 snapshots), `WorldCheckpointDiff` comparison engine, and a **`WORLD HISTORY`** card on **Workbench** opening `WorldHistoryDialog`. Save labeled snapshots anytime, inspect added/removed/modified entry diffs, **Restore Revision** (automatically saves a safety checkpoint first so Undo/rollback is always safe), **Restore as Copy** (creates a fresh independent world), or delete old snapshots. Deleting a world removes its checkpoint file cleanly.
- **AI Forge Item-Level Retry & Partial Persistence (Roadmap Phase 5)**: Added `lastError` persistence on `BlueprintEntryPlan`, immediate chunk-by-chunk saving during Batch Forge so partial progress is never lost on failure/cancel, a **`Retry N Left`** batch action, and individual **`Forge` / `Retry`** buttons + error banners on every Forge blueprint entry card.
- **Review Receipts**: Added `ReviewOrigin.FORGE` and `ReviewOrigin.CHECKPOINT` receipts for durable audit trails.
- **Unit Tests**: Added `WorldCheckpointAndForgeRetryTest` covering checkpoint diffs, atomic per-world storage/pruning/isolation, and `BlueprintEntryPlan.lastError` codec round-trips.

## [1.0.49]

### Fixed
- Added Google's official Maven Central mirror (`maven-central.storage-download.googleapis.com/maven2/`) before `mavenCentral()` in `settings.gradle.kts` to eliminate HTTP 429 rate-limit failures when CI resolves Robolectric artifacts.

## [1.0.48]

### Fixed
- Retried `v1.0.47` Canon Timeline build after a transient Gradle dependency resolution error in CI (`:app:debugUnitTestCompileClasspath`), and expanded CI diagnostic matching to surface nested dependency resolution details.

## [1.0.47]

### Added
- **Canon Timeline (Roadmap Phase 5)**: Added a new **`Timeline`** tab inside **Trace** (`Map | Audit | Timeline | Budget`) with per-world persisted story-time events, facts, beliefs/rumors, and open threads. Story time is kept separate from edit timestamps; events support ordering (`↑`/`↓`), search, kind/conflict/expiry filters, conflict status cycling (`Clear → Conflict → Expired`), temporary expiry labels, source-turn citations, clickable `#UID` links straight to Codex, Undo support, and durable `ReviewReceipt` logging.
- **Integrated Chat-to-Delta Extractor**: Paste RP chat turns directly inside **Trace → Timeline** with an optional source-turn label to extract candidate lorebook updates (`AiTaskProgress` 2-phase tracker + Architect history log). Confirming a delta atomically updates the lorebook AND logs a linked inferred event onto the Canon Timeline.
- **Unit Tests**: Added `CanonTimelineTest` covering codec round-trip + legacy JSON compatibility, deterministic reordering, filtering, and entry linking.

## [1.0.46]

### Changed
- **Token-Adaptive Deep Audit Chunking** (`AuditReview.buildAuditPhases`): Replaced the fixed 4-phase cap with dynamic token-weighted partitioning (~20,000 tokens per phase by default). Small books collapse cleanly into 1 scan phase, medium books into 2–3 phases, large 200-entry books into 4–6 phases, and mega 400+ entry lorebooks automatically scale beyond 5 phases while staying strictly ordered from entry `#1` to `#N`.
- **Scalable Phase Progress Bar**: `MultiPhaseProgressBar` now switches to a horizontally scrollable circular stepper when there are more than 5 phases in the full Reasoning Console, and a clean 1-line `Phase X/N · range` + `done/total` summary strip when there are more than 6 phases in the compact floating bar.

## [1.0.45]

### Added
- **Back-Button Screen History**: Pressing Android's hardware or gesture Back button now steps back through the exact sequence of stations you visited (`tabBackStack`, up to 20 entries) instead of jumping straight to Workbench, and closes overlays (World Architect, Worlds Vault, Full-Screen Editors) in natural order.

### Fixed
- **Reasoning Console Bottom Cut-Off**: Enabled `decorFitsSystemWindows = false` with `statusBarsPadding()` and `navigationBarsPadding()` on `FullReasoningConsoleDialog` (plus 8dp bottom clearance and rounded bottom corners) so the footer buttons and `FOLLOW: ON / Raw / Copy` controls stay completely visible above Android's 3-button and gesture navigation bars.

## [1.0.44]

### Added
- **Ordered 4–5 Phase Deep Audit Chunking** (`AuditReview.buildAuditPhases`): Large lorebooks now group primary audit batches into up to 4 sequential contiguous scan phases (plus an optional `Cross-Check` phase for comparisons), while small books stay compact (1–2 phases). Phases execute strictly in order (`1 → 2 → 3 → 4 → Cross-Check`) with parallel sub-batches inside each phase so the displayed entry range always starts at entry `#1` and progresses linearly instead of jumping randomly to mid-book ranges like `100–120`.
- **Compact Visual Phase Pill Strip** in `MultiPhaseProgressBar`: Even inside the collapsed `DockedTelemetryBar` and floating telemetry bar, numbered phase pills (`✓ 1`, glowing `● 2 · #51–100`, `3`, `4`, `5`) appear above the animated segmented tracks so you can see exactly which phase is active at a glance.
- **Focused AI Audit**: Added a `Focused AI (N)` action in Trace Audit to review only currently flagged or multi-selected entries in fast ordered phases without re-scanning the entire lorebook or overwriting a full-book Deep Audit checkpoint.
- **Universal Multi-Phase Progress**: Wired tailored phase trackers into **AI Forge Blueprint** (`Seed`, `Blueprint`), **AI Batch Forge** (`P1..PN`), **Writing Studio** (`Analyze`, `Rewrite`), and **World Overview AI** (`Extract`, `Reconcile`).

### Fixed
- Prevented Deep Audit progress updates from jumping out of order when parallel batch coroutines completed mid-book entries first.
- Added ellipsis overflow handling on `MultiPhaseProgressBar` phase labels for narrow phone screens.

## [1.0.43]

### Fixed
- Qualified top-level `androidx.compose.animation.AnimatedVisibility` inside `Box` in `ReasoningThoughtViewer` to avoid `ColumnScope` receiver ambiguity.

## [1.0.42]

### Fixed
- Tightened CI diagnostic grep pattern in `.github/workflows/staging-apk.yml` so real Kotlin/lint/test errors are not crowded out by `> Task` lines.

## [1.0.41]

### Fixed
- Closed the composer `Row` inside `Box` before `DropdownMenu(expanded = showSlashMenu)` in `SimulatorAndModals.kt`.

## [1.0.40]

### Fixed
- Added missing `AuditAiFixDraft` import in `GeminiLoreService.kt` and simplified `ColumnScope.weight` modifier in `ReasoningThoughtViewer`.

## [1.0.39]

### Added
- **Precision Instrument HUD Redesign (Direction B)**:
  - Default-collapsed 2-line **DockedTelemetryBar** attached above World Architect chat AND floating above the bottom station bar when browsing other stations — showing phase, entry range, `%`, tokens, `tok/s`, elapsed time, chunk heartbeat pulse, `[⤢]` Full Reasoning Console icon, and `[■]/[▶]` Stop & Save / Resume buttons.
  - **MultiPhaseProgressBar**: Dynamically renders any number of phases with glowing milestone nodes, spring-animated segments, and a flowing sheen shimmer while streaming.
  - **Spiced-Up Reasoning Console** (`FullReasoningConsoleDialog` + inline `ReasoningThoughtViewer`): Structured thought cards with `#UID` highlighting and live blinking cursor, **`Cards` / `Raw` toggle**, free manual scrolling that automatically pauses auto-follow with a **`↓ Latest`** pill, soft fade masks, and animated checkmark Copy with haptics.
  - **Persistent Audit Checkpoints**: Stopping early saves progress on disk per world so you can resume right from the remaining batches later.
  - **Header `Scope ▾` Pill & Tucked `✦` / `/` Quick Commands**: Moved `World / Entry / Card / Picked` + *View exact context* into a clean header dropdown pill, and tucked built-in + custom `/commands` behind the `✦` button inside the composer.
  - **Unified Agent Settings**: Consolidated into one **Agent & Reasoning Text Size** slider (`85%–145%`), plus toggles for *Start reasoning collapsed*, *Auto-follow live stream*, *Keep screen awake during AI*, and a **Custom Quick Commands** builder.
  - **Draft AI Fix Workflow**: Upgraded Audit's `Ask AI` modal to **Draft AI Fix** with verdict badge, token delta (`before → after tok`), Before → After diff preview, structured reasoning viewer, **`Apply AI Fix`** (with Undo & Review Receipt), **`Open #UID`**, and **`Ask Architect`**.

### Fixed
- Fixed **Open in Codex** from Audit/Trace jumping to the top of the list instead of opening the exact entry (`setMainTab` now runs before `openEntryFullScreenEditor` / `openCardFullScreenEditor`).
- Shortened the World Architect opening message to a crisp 2-line greeting with zero raw markdown asterisks.

## [1.0.38]

### Fixed
- Updated `AuditReviewTest.describeOmitsDefaultNoiseAndPreservesNonDefaultFields` to parse `JSONObject` instead of matching unescaped `/` in `JSONObject.toString()`.

## [1.0.37]

### Fixed
- Fixed `STEntry.role` (`String`), `caseSensitive`, `useGroupScoring`, and `selective` field checks in `AuditReview.describe()`.

## [1.0.36]

### Fixed
- Added explicit `<Application>` type argument to `getApplication<Application>()` calls for `AiBackgroundService` in `LoreMasterViewModel`.

## [1.0.35]

### Fixed
- Fixed `FolderSuggestion.folder.label` property reference in `LoreMasterViewModel.suggestOrganization()` history logging.

## [1.0.34]

### Fixed
- Added explicit `POST_NOTIFICATIONS` permission check before updating `AiBackgroundService` notifications on Android 13+.

## [1.0.33]

### Added
- **Full AI Action History in World Architect**: AI Deep Audit, Suggest Organization, Character & Lorebook Table Read AI, World Overview AI, Writing Studio, and Entry Enhancement now record their reasoning trace, response summary, and diffs directly in the World Architect chat history.
- **Copy Reasoning & Reasoning Text Size Slider**: Added a one-tap **Copy** button on both live and saved reasoning traces, matched default reasoning text size to regular agent text (`108%`), and added a **Reasoning Text Size** slider in Prompt Studio.
- **Background AI Execution**: Added `AiBackgroundService` (`dataSync` Foreground Service) so active AI tasks continue running when LoreMaster Flex is minimized on Android.

### Improved
- **Faster AI Deep Audit**: Compacted serialized entry payloads (omitting default/empty fields), raised batch capacity, and added bounded parallel batch execution (`3` concurrent batches after batch 1) to cut audit wait times on large 250-entry lorebooks.

## [1.0.32]

### Added
- Lorebook entry editor now includes **Writing Studio** (`Proofread`, `Clarity`, `Shorten`, `Expand`, `Custom` passes) with automatic `{{...}}` macro and `<wi-exclude>` tag protection, strict range + original-text conflict checks before applying, and durable `Writing Studio` review receipts.

## [1.0.31]

### Added
- Codex now includes **Smart Collections** (`Missing triggers`, `Oversized (>500t)`, `Short stubs`, `Flagged in Audit`, `No folder`) with live counts, per-world **Saved Searches** (`+ Save search` / delete), and a hidden-selection counter when multi-selected entries are filtered out.

## [1.0.30]

### Added
- World Architect now includes a **Scope picker** (`World index`, `Current entry`, `Current card`, `Selected`), a credential-free **View context** preview (provider, model, sanitized host, mode, estimated tokens, included/omitted items), and an **Ask why** action for quoted-evidence scene/character analysis separating canon from inference.

## [1.0.29]

### Added
- Workbench → **Draft World Overview** extracts editable premise, tone, hard rules, cited Story Pillars (with entry UIDs and verbatim quotes), and unresolved questions directly from existing/imported lorebooks — with optional AI reconciliation, per-item approval checkboxes, strict preservation of locked canon and entries, durable `World Overview` review receipts, and optional one-tap handoff to Forge.

## [1.0.28]

### Added
- Test Lab now supports **Saved Regression Tests** (repeatable seeded activation checks per world with expected active/blocked entry assertions and one-tap Run All) and a **Prompt Inspector** showing included sections, placement, trigger rules, estimated tokens, over-budget flags, and excluded entries with direct jump-to-Codex links.
- Added deterministic `seed` and **Reroll** controls to the activation simulator.

### Fixed
- Fixed `Int.MIN_VALUE` signed-`abs` edge case in `ActivationSimulatorEngine` probability and weighted inclusion-group draws using bounded 64-bit masked draws.

## [1.0.27]

### Fixed
- Removed an unintended `targetCardId` reference in `assistLorebookTableReadDraft` so `GeminiLoreService` compiles cleanly and publishes existing character card expansion from 1.0.26.

## [1.0.26]

### Added
- Character Table Read now supports expanding existing character cards (with Fill gaps, Deepen details, and Check consistency goals), per-field before/after diff checkboxes, strict preservation of unrelated card fields/portraits/greetings/extensions, and durable review receipts.

## [1.0.25]

### Fixed
- Prevented unchecked starter entry ideas from leaking into `premiseSummary` during Lorebook Table Read selective approval, so only checked items reach Forge and 1.0.24's per-item review ships cleanly.

## [1.0.24]

### Added
- Lorebook Table Read review now lets you individually approve or uncheck the proposed premise, world rules, tone, Story Pillars, and starter entry ideas before sending a draft to Forge.

### Fixed
- Lorebook Table Read → Forge handoff is idempotent across duplicate save retries and leaves existing lorebook entries untouched until Forge review.

## [1.0.23]

### Fixed
- Fixed `CanonIssue.entryUid` reference in Audit review receipts so the build compiles cleanly and publishes Lorebook Table Read → Forge handoff and Audit/Organization review receipts from 1.0.21–1.0.22.

## [1.0.22]

### Fixed
- Fixed `ForgeConfig.enabledModules` set type in Lorebook Table Read → Forge handoff so the build compiles cleanly and publishes Lorebook Table Read + Audit/Organization review receipts from 1.0.21.

## [1.0.21]

### Added
- Create → Lorebook Table Read guides worldbuilding with Quick/Deep modes, field locks, optional AI suggestions, and a reviewed handoff that sends approved Story Pillars and starter ideas to AI Forge.
- Durable review receipts now also record Suggest Organization folder updates and Audit/Recursion fixes in the world's Review History.

## [1.0.20]

### Added
- Durable Room-backed review receipts (`History` in World Architect) record applied, conflicted, and failed Architect and Table Read reviews per world across restarts.
- Create → Character Table Read adds optional AI-assisted suggestions, Quick/Deep interview modes, and per-field locks that preserve author answers and deliberate blanks until explicitly accepted.

### Changed
- Staging APK workflow now builds and publishes from `Staging-Antigravity` as well as `Staging-Codex` with dynamic branch attribution in release notes.

## [1.0.19]

### Added
- Create → Character Table Read starts a guided manual interview with a resumable draft, optional follow-up questions and a card preview before saving.

### Fixed
- Architect batches validate the full selection before making one project update and one undo entry. A failed change leaves the batch unapplied. Automatic repairs and Forge recommendations remain available from their dedicated tools.

## [1.0.18]

### Fixed
- World Architect proposals check the originating world and revision before applying. Late replies cannot populate a different world's conversation, and updates require an existing entry or card.
- Architect no longer reports a proposal as applied when no project update occurred.

## [1.0.17]

### Changed
- Surface Android check failures in GitHub Actions annotations so failed staging builds can be diagnosed from the check summary.

## [1.0.16]

### Fixed
- Fixed the Android build for Codex folder filters. This release includes Suggest Organization and the GitHub Latest APK update from 1.0.15, which did not publish.

## [1.0.15]

### Added
- Trace → Audit → Suggest Organization reviews imported or existing lorebooks in batches. Preview evidence and folder changes, apply them individually or in a selection, and browse the saved folders in Codex.

### Fixed
- Successful Staging-Codex builds replace the APK on the existing GitHub Latest release. The download link and Latest badge now point to the same rolling release.

## [1.0.14]

### Fixed
- Stage Prompts opens in a separate Android dialog, keeping the Forge screen and navigation behind it.
- Token-cost findings use a neutral label even when an imported title has an NPC tag.

### Changed
- Deep Audit uses phase-specific instructions and focused runtime knowledge for entry review, canon comparisons, and Ask AI. Tag advice uses the entry body and existing folder as context.

## [1.0.13]

### Fixed
- Shared title paths, shared keys and matching introductions no longer generate merge/delete prompts. Identical text is grouped for manual review.
- Position 1 no longer classifies entries as characters. Size advice includes the configured budget. Length alone no longer proposes excluding greetings.
- Deep Audit omits the starter template's sample hard rules from imported worlds.

### Added
- Runtime-specific audit guide and editable reviewer instructions. Multi-request review of full eligible entries, targeted cross-batch comparisons, coverage reporting and retry for incomplete batches.
- Ask AI for advisory entries and test opening greetings locally. AI findings require matching source quotes and are advisory only.

## [1.0.12]

### Fixed
- CHARX imports count expanded bytes and archive entries, including unused assets. Card metadata and portraits are read in one pass with separate size limits.
- Compressed PNG metadata and bundled portrait dimensions are checked before importing a card or changing a world.

## [1.0.11]

### Fixed
- Import and export requests survive Android recreating the screen while a document picker is open. A merge stays tied to the selected world, and a missing destination prompts a retry.
- Document imports enforce a 32 MiB file limit while reading, including when a provider cannot report the file size.

### Changed
- Staging-Codex updates one rolling release with a permanent APK download link. The release title and notes identify the current version, build and source commit.

## [1.0.10]

### Fixed
- Recovery waits for each database save before retiring its checkpoint. Failed restores remain available to retry.
- Deleting a world blocks queued edits and records the deletion in Room so an old checkpoint cannot restore it after a restart.

## [1.0.9]

### Fixed
- Saves for the same world write in order and report Saved only for the revision that reached the database.
- Undo and redo assign increasing revisions. Emergency checkpoints use atomic writes.
- Room no longer falls back to deleting all tables when an upgrade lacks a migration.

## [1.0.8]

### Fixed
- Prepared lorebook exports update when the active world or lorebook revision changes. Save and Copy recheck the source before using the file.
- PNG character card metadata uses the Android Base64 decoder on supported Android versions.

## [1.0.7]

### Added
- Settings shows the APK version and build number under About.
- Staging-Codex publishes a versioned APK prerelease after unit tests, lint and APK identity checks. The workflow requires the signing certificate used by the public 1.0.6 APK.


### Added
- **Research-Backed Lorebook Auditor Overhaul (`07 Trace` → `Audit`):**
  - Added toggleable **SillyTavern** vs. **Lumiverse** runtime profiles (persisted across launches) so rules only recommend features supported by the selected runtime (`<wi-exclude>` and `excludeGreeting` are scoped strictly to Lumiverse; SillyTavern uses `preventRecursion` and standard World Info settings).
  - Organized all audit findings into **3 clear Impact Tiers** (`High Impact`, `Medium Impact`, `Low Impact · Style`) with clean **category subgroups** (`Broken Triggers & Matching`, `Inclusion Group Conflicts`, `Recursion Loops & Cascades`, `Canon Contradictions & Duplicates`, `Token Budget & Entry Sizing`, `Timing, Order & Placement`, `Keywords & Cross-Links`, `Optional Formatting & Style`) and quick impact filter cards.
  - Added **Opt-In Style Checks** toggle (**OFF by default**) so opinionated formatting suggestions (`----` dividers, `[Entity: ...]` headers, thin stubs) never spam imported lorebooks unless explicitly enabled.
  - Added **Book-Level Optimal Settings Advisor** evaluating `scanDepth`, `matchWholeWords`, `caseSensitive`, and constant-entry budget share with one-tap safe optimization.
  - Added high-value lorebook engine diagnostics: invalid `/regex/` patterns, broken `selective = true` with empty secondary keys, `0%` dead probability, short-key substring explosions (`matchWholeWords = false`), `groupOverride` order ties, `groupWeight <= 0`, no-op `sticky`/`cooldown`/`delay` timers on constant entries, insertion `order` inversions, and out-of-range `@Depth` / excessive `scanDepth`.
  - Added **Safe-by-Default Fix Policy & Undo Stack**: bulk **Fix Safe Settings** only modifies non-destructive settings/metadata; any prose edit, merge, or deletion requires opening the Diff Review modal first, and up to 10 recent audit fixes can be reverted with one-tap **Undo** (plus **Dismiss** for false positives).
  - Rebuilt the **Diff Viewer** (`StructuredDiffEngine` + `StructuredAuditDiffComponents`) with Light/Dark theme support, changed-only settings deltas (`Before → After` + `+`/`−` keyword chips), and true LCS line + inline word-level prose diff hunks with collapsed context and a *"Show Full Entry"* toggle.
- Created comprehensive GitHub `README.md` covering all 9 Workspace Stations, Live World Architect AI, standalone BYOK provider setup, supported import/export formats, large-lorebook architecture, and Android APK installation/update guidance.
- Created `CHANGELOG.md` to track all future features, fixes, and releases.

### Fixed
- **Critical SillyTavern Inclusion Group Bug:** Removed the legacy audit/AI rule that placed category tags (`[NPC]`, `[Locations]`, `[Magic]`, etc.) into the mutually-exclusive `entry.group` field (which prevented two entries in the same category from ever activating together in SillyTavern). The Auditor now actively detects and safely repairs category-tag misuse in `entry.group` (migrating to `folder` in Lumiverse mode).
- **Eliminated Destructive & Hallucinated Auto-Fixes:** Removed the destructive 3-part NPC boilerplate overwrite (`SPLIT_NPC_3_PART` — heavy `>500t` entries are now non-destructive advisories), removed steampunk/hardcoded placeholder prose injections, and protected intentional multi-part character splits (`1. Identity`, `2. Presence`, `3. Secrets`) from false duplicate/redundancy alerts.

---

## [1.0.2] - 2026-12-26

### Fixed
- **Android In-Place APK Updates ("App not installed"):**
  - Updated `app/build.gradle.kts` so `versionCode` and `versionName` accept monotonic CI build numbers via `APP_VERSION_CODE` and `APP_VERSION_NAME` (defaulting to `versionCode = 2`, `versionName = "1.0.2"` instead of remaining stuck at `1`).
  - Hardened `.github/workflows/release-apk.yml` to assign monotonically increasing versions (`100 + github.run_number`), consistently reuse a persistent signing keystore (preferring `RELEASE_KEYSTORE_BASE64` secret → repository `debug.keystore.base64` → cached CI keystore via `actions/cache@v4`), and publish the signing certificate's **SHA-256 fingerprint** in GitHub Release notes.
- **Standalone APK BYOK Independence (`Default FirebaseApp is not initialized`):**
  - Decoupled all BYOK AI providers (**NanoGPT**, **OpenRouter**, **Google Gemini Direct API Key**, and **Custom OpenAI-Compatible**) from Firebase initialization by converting eager `firebaseModel` parameters in `GeminiLoreService.executeModelCall` to lazy providers across all 13 call sites.
  - Added safe `isFirebaseAvailable()` guards in `AppCheckHelper` so standalone APKs without `google-services.json` never attempt Firebase/App Check initialization.
  - Auto-selected the first configured BYOK profile on startup in standalone builds and displayed a clear standalone status banner in the AI Connection Profiles modal.
  - Replaced OpenRouter `HTTP-Referer` header with `https://loremasterflex.app`.
  - Fixed squished/vertically wrapped context-length badges (`1048k ctx`) on long NanoGPT/OpenRouter model IDs in the model selector list.

### Performance
- **Large Lorebook Freeze & 15-Second ANR Fix (190–250+ Entries):**
  - Replaced unbounded `O(N!)` recursive DFS in `RecursionLinterEngine.findChains` with a depth-bounded, budget-capped traversal and single-pass adjacency map (`O(1)` circular lookup).
  - Replaced repeated per-call `Regex` compilations with zero-allocation whole-phrase keyword matchers across `RecursionLinterEngine`, `CrossRefAndAuditEngine`, and `ActivationSimulatorEngine`.
  - Precomputed normalized subjects and key sets (`O(N)`) in `GeminiLoreService.synthesizeSmartDeepAuditIssues`.
  - Moved `ProjectSaveCoordinator` JSON serialization and file I/O off the main thread onto `Dispatchers.IO`, eliminating redundant double-serialization and duplicate writes.
  - Moved Room flow mapping (`UniverseDatabase`), ViewModel audit/simulation/project-switch pipelines (`LoreMasterViewModel`), emergency snapshot loading, and Trace recursion graph building (`CanonAndGraphScreen`, `RecursionGraphScreen`) onto background `Dispatchers.Default` / `Dispatchers.IO` workers with revision deduplication.

### Added
- Unit tests in `ExampleUnitTest` verifying:
  - 250-entry dense cyclic/cascading lorebook stress-testing completes rapidly without hangs.
  - Standalone BYOK profiles execute without initializing or requiring `FirebaseApp`.

---

## [1.0.1] - 2026-12-26

### Added
- **GitHub Actions APK Release Pipeline (`.github/workflows/release-apk.yml`):** Automated Android APK builds on push to `main`/`master`, version tags (`v*`), and manual `workflow_dispatch`, publishing installable APKs to GitHub Releases.
- **Universal Import Improvements:**
  - Support for importing as a **New World** or **Merging into Active World**.
  - Support for UTF-8 BOM stripping, top-level JSON arrays, full `UniverseProject` JSON backups, Lumiverse Databank Markdown (`.md`), and PNG Character Cards with raw or zlib-compressed `iTXt` chunks.
  - Android Storage Access Framework (SAF) display name resolution and async `Dispatchers.IO` file reading.

### Fixed
- Fixed broken **Import** button on the `01 Worlds` Vault screen.
- Fixed dead **Architect** button on the Vault screen.
- Fixed `+ + New` double-plus button label (renamed to `New World`), Vault header button overlap, and singular `1 entry` pluralization.
- Fixed `InstrumentActionButton` minimum `48.dp` touch target height, Light/Dark theme consistency in the Universal Exporter modal, and `.md` export MIME type.

---

## [1.0.0] - 2026-12-25

### Added
- **Stage 1 Unified Core Entities:** Replaced legacy Canon Lock chips in AI Forge Stage 1 with a unified **Core Entities** list alongside **Story Pillars** and *"Flesh Out My Idea"* vs. *"Quick Idea Spark"* expansion modes.
- **Prompt Studio (5 Editable Stage System Prompts):** Built-in tailored system prompts with an in-app editor and reset controls for **Seed Reader**, **Blueprint Architect**, **Batch Forger**, **AI Auditor**, and **Canon Expander**.
- **AI Deep Auditor & One-Tap Repairs (`07 Trace`):**
  - Flags lore contradictions and timeline/rule conflicts.
  - Detects duplicate or redundant entries with merge/delete repair actions.
  - Identifies and repairs miscategorized module tags and inclusion groups (e.g., non-NPCs placed in NPC groups).
  - Audits weak trigger keywords and missing cross-links with one-tap repair previews.
- **Clean Separation of Trace vs. Canon Expander:** Consolidated contradictions, redundancies, tag repairs, and trigger hygiene into **07 Trace (AI Audit)** while dedicating **06 Canon Expander** exclusively to discovering and filling new worldbuilding lore gaps.
- **Core 9-Station Workspace:** `01 Worlds`, `02 Workbench`, `03 Codex`, `04 Create`, `05 AI Forge`, `06 Canon Expander`, `07 Trace`, `08 Test lab`, `09 Settings`, and floating `Live World Architect` AI assistant.
