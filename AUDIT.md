# LoreMaster Flex — Product & Format Audit

**Repository:** `drinkwaterdrink/Lore-master-flex-app-2` @ `7be4ca9`
**Audited:** 2026-11-07
**Scope:** Android/Kotlin (Compose) app for authoring SillyTavern V2/V3 lorebooks and Lumiverse character cards + world books.
**Method:** Full source read (34.8k LOC across 40 Kotlin files) verified line-by-line against the *actual* implementations of the two target consumers:
- SillyTavern `public/scripts/world-info.js` + `src/endpoints/worldinfo.js` (cloned at HEAD)
- Lumiverse `src/services/world-books.service.ts`, `world-info-activation.service.ts`, `prompt-assembly.service.ts`, `src/routes/world-books.routes.ts` (cloned at HEAD)
- Character Card V3 spec (`kwaroran/character-card-spec-v3`), SillyTavern docs, Lumiverse user/developer docs

**Verdict:** the app's *product thinking* is well ahead of most lorebook tooling on the market — the canonicalisation/audit/simulation stack is genuinely differentiated. But it ships an **inverted selective-logic enum that silently corrupts a core lorebook feature in both target platforms**, a **token-budget model that doesn't exist in either platform**, and several export payloads that are non-standard in ways that lose data on round-trip. Fix P0-1 through P0-4 and this becomes a tool whose output is trustworthy.

---

## 0. What the app already does well (don't regress this)

| Area | Assessment |
|---|---|
| Domain model fidelity | `STEntry` mirrors ~30 real SillyTavern `WIScanEntry` fields, including the obscure ones (`excludeGreeting`, `useGroupScoring`, `delayUntilRecursion`, `outletName`, `ignoreBudget`). Better field coverage than most converters. |
| Character-book export | `LorebookAndCardCodec.exportCharacterCardV2Json` correctly emits **both** `keys/secondary_keys/enabled/insertion_order` *and* the ST-flavoured `key/keysecondary/disable/order`. This is exactly right — ST reads the former, but tolerant readers get both. Rare and impressive. |
| PNG card writing | Real `tEXt` chunk injection with correct CRC32, writing **both** `chara` (V2) and `ccv3` (V3), inserting before `IEND`. Exports both `_card.png` and `.charx` (`card.json` + `assets/{type}/images/`). Spec-compliant. |
| Post-import consistency | `ActivationSimulatorEngine`, `RecursionLinterEngine` (graph + cycle/deep-cascade detection), `CrossRefAndAuditEngine` (16 issue categories), `MultiTurnSimulatorEngine` (with budget eviction + reasons) — this is a real QA surface, not vapour. |
| Feature breadth | 6 advanced authoring toggles (3-book split, 3-part NPC split, inclusion groups, temporal timers, macros, Lumiverse routing), notion of Lumiverse "Databank" offload, multi-provider BYOK + Firebase AI. |

---

## 1. P0 — Correctness bugs that corrupt output on the target platform

### P0-1. `SelectiveLogicType` codes are **inverted** for AND_ALL / NOT_ANY / AND_ANY

`model/LorebookModels.kt:137-145`

```kotlin
AND_ALL(0, ...)    // app
NOT_ANY(1, ...)    // app
AND_ANY(2, ...)    // app
NOT_ALL(3, ...)    // app
```

**Ground truth (verified in both codebases):**

| Value | SillyTavern `world_info_logic` | **Lumiverse** (`worldBookEntryLabels.ts:56-60`, `WorldBookEntryDTO`) |
|---|---|---|
| 0 | AND_ANY | **AND ALL** |
| 1 | NOT_ALL | **NOT NONE (NOT_ANY)** |
| 2 | NOT_ANY | **OR ANY (AND_ANY)** |
| 3 | AND_ALL | **NOT ALL** |

The app literally copied the *Lumiverse* numbering and labelled it with *SillyTavern* semantics — so **both** platforms get the wrong behaviour:
- An author who wants "primary key + ALL secondary keys" (logical AND) writes `3` in ST → ST runs **AND_ALL** (works) but the app's own simulator, linter and Canon Auditor evaluate it as **NOT_ALL** (wrong verdict).
- The app's UI value `0` ("AND ALL") exports `0` → ST runs **AND_ANY** (too permissive) and Lumiverse *also* runs AND ALL (works there). So the same file behaves differently in the two platforms.
- Every `eval` site in the app uses the app's numbering: `ActivationSimulatorEngine.findMatchingKeyword` (`when(entry.selectiveLogic) { 0 -> all; 1 -> none; 2 -> any; 3 -> !all }`) and the AI prompt at `DynamicPromptBuilder.kt` ("0=AND ALL, 1=NOT ANY, 2=AND ANY, 3=NOT ALL"), which instructs Gemini to emit the wrong numbers.

**Impact:** silent semantic corruption of every selective-logic entry; the app's flagship "simulate exactly what SillyTavern will do" promise is wrong for this feature. This is the single highest-value fix in the repo.

**Recommended fix:** keep two explicit codecs and stop passing raw ints around.
```kotlin
enum class SelectiveLogic { AND_ANY, NOT_ALL, NOT_ANY, AND_ALL }

object SelectiveLogicCodec {
    // SillyTavern: 0 AND_ANY, 1 NOT_ALL, 2 NOT_ANY, 3 AND_ALL
    fun toSt(l: SelectiveLogic) = when (l) { AND_ANY->0; NOT_ALL->1; NOT_ANY->2; AND_ALL->3 }
    fun fromSt(c: Int) = when (c) { 0->AND_ANY; 1->NOT_ALL; 2->NOT_ANY; 3->AND_ALL; else->AND_ANY }

    // Lumiverse: 0 AND ALL, 1 NOT NONE, 2 OR ANY, 3 NOT ALL
    fun toLumiverse(l: SelectiveLogic) = when (l) { AND_ALL->0; NOT_ANY->1; AND_ANY->2; NOT_ALL->3 }
    fun fromLumiverse(c: Int) = when (c) { 0->AND_ALL; 1->NOT_ANY; 2->AND_ANY; 3->NOT_ALL; else->AND_ALL }
}
```
Store `SelectiveLogic` on `STEntry`, convert only at the ST-V2 / Lumiverse-DTO boundaries, and add a regression test asserting both tables.

---

### P0-2. `tokenBudget` (default 3000) is not a SillyTavern concept — it's a percentage

`model/LorebookModels.kt` `STSettings(tokenBudget = 3000)`, `STLorebookRoot(tokenBudget = 3000)`, exported at `LorebookAndCardCodec.kt:157` and `:169`.

SillyTavern's lorebook budget is **`world_info_budget` = 25, meaning 25 % of context** (`world-info.js:73`, and `if (world_info_budget > 100) world_info_budget = 25` on load; a fixed token ceiling lives in a *separate* setting, `world_info_budget_cap`, default `0` = off). The CCv3 `token_budget` field is also a token count on the *character book*, which is a different thing again.

**Impact:** a lorebook exported with `tokenBudget: 3000` either gets ignored or is misread as a percentage by the platform. Worse, the app's own Canon Auditor produces *definitive-sounding verdicts built on this fiction*:

> "Constant entries consume 4200 tokens (140% of 3000 budget), leaving limited room for dynamic triggers."

That percentage is computed against a number no platform uses. The auditor's maths is right, its premise is fabricated — which is worse than not auditing at all, because an author will act on it.

**Fix:** split the concept honestly:
```kotlin
data class STSettings(
  val contextPercent: Int = 25,        // ST world_info_budget
  val budgetCap: Int = 0,              // ST world_info_budget_cap, 0 = off
  val scanDepth: Int = 4,              // ST default world_info_depth
  ...
)
```
Resolve a real token ceiling as `min(contextPercent% * ctx, budgetCap ?: ∞)` given a user-supplied context size, and make the auditor name the model it assumed.

---

### P0-3. `scanDepth` is additive platform-wide, but it's a **per-entry override**; default should be 4, not 100

- `STSettings` / `STLorebookRoot` default `scanDepth = 100`; SillyTavern's default depth is **2**, and `DEFAULT_DEPTH = 4` is the injection depth. `100` is a plausible "scan the whole chat" value that quietly changes activation behaviour versus a stock install.
- In **SillyTavern** there is *no* `scanDepth` key inside a world-info JSON entry — it lives at `extensions.scan_depth`, and the global depth is an app setting, not a per-book field.
- In **Lumiverse**, `WorldBookEntryDTO.scan_depth: number | null` *is* per-entry, and the global setting is separate.

`entryToJson` writes a **top-level** `"scanDepth"` on every entry (`LorebookAndCardCodec.kt:202`). Lumiverse's importer does read `raw.scan_depth ?? raw.scanDepth` (`world-books.service.ts:810`), so it survives there — but ST's schema wants it under `extensions`.

**Fix:** emit `extensions.scan_depth` (and `extensions.*` for the other optional overrides) alongside the flat keys; default the global depth to 4 and surface "explicit override vs inherit" as a tri-state in the UI (already modelled as `Int?` — just wire it to the export correctly).

---

### P0-4. Position 2/3 are **not** "Before/After Examples" — they are **Author's Note**

`EntryTemplateType.DIALOGUE_PATTERN.defaultPosition = 2` and `SCENE_EVENT/DYNAMIC_TRIGGER.defaultPosition = 3`, with comments and the AI prompt (`DynamicPromptBuilder.kt:235`) asserting `2 = Before Examples, 3 = After Examples`.

**Actual enums (identical in both platforms):**

| Value | SillyTavern | Lumiverse (`bucketByPosition`, `world-info-activation.service.ts:971-992`) |
|---|---|---|
| 0 | before char | before |
| 1 | after char | after |
| 2 | **Author's Note top** | **anBefore** |
| 3 | **Author's Note bottom** | **anAfter** |
| 4 | at depth | depth |
| 5 | example messages top | emBefore |
| 6 | example messages bottom | emAfter |
| 7 | outlet | atMarker/pinned |

So every "Dialogue & Lexicon" entry the app generates is injected at the top of the Author's Note, and SillyTavern additionally documents that **A/N positions are ignored entirely if the A/N insertion frequency is 0**. The app's intent (put voice exemplars before/after example dialogue) requires **5 and 6**.

**Fix:** rename the enum to `BEFORE_CHAR(0), AFTER_CHAR(1), AN_TOP(2), AN_BOTTOM(3), AT_DEPTH(4), EXAMPLE_TOP(5), EXAMPLE_BOTTOM(6), OUTLET(7)`; remap `DIALOGUE_PATTERN → EXAMPLE_BOTTOM(6)`; add 5/6/7 to the position picker; warn when position∈{2,3} and the entry carries no author's-note context. Also: the app only ever writes `role` for depth entries and never exposes 5/6/7 at all, so two insertion slots are unreachable.

---

### P0-5. `character_book` entries are probably dropped by SillyTavern on import

`LorebookCardCodec.exportCharacterCardV2Json` emits, for every embedded entry (`:334-345`): `uid`, `key`, `keys`, `keysecondary`, `secondary_keys`, `enabled`, `insertion_order`, `order`, **`disable`,`comment`,`constant`,`position`,`selective`,`selectiveLogic`,`probability`,…** — i.e. ST's *native field names* rather than CCv3's `extensions.*`.

ST's `convertCharacterBook()` (`world-info.js:5617-5673`) reads **exactly** `characterBook.entries` and maps `uid: entry.id`, `key: entry.keys`, `position: entry.extensions?.position ?? …`, `selectiveLogic: entry.extensions?.selectiveLogic`, `depth: entry.extensions?.depth`, `sticky/cooldown/delay: entry.extensions?.…`. **It does not read `uid`, `key`, `selectiveLogic`, `position` at top level.** Since `entryToJson` never writes `id` and never writes `extensions`, the embedded book imports with:
- all entries colliding on `uid = index`
- `position` collapsed to `before_char`
- **`selectiveLogic` reset to AND_ANY for every entry**
- scope/`constant`/`probability` degraded to defaults

…while preserving only `content`, `comment`, `keys`, `secondary_keys`, `insertion_order`, `constant`, `enabled`, `selective`.

**Fix:** build character-book entries with the spec shape and mirror everything else into `extensions`:
```kotlin
put("id", entry.uid)
put("keys", JSONArray(entry.key))
put("secondary_keys", JSONArray(entry.keysecondary))
put("comment", entry.comment)
put("content", entry.content)
put("constant", entry.constant)
put("selective", entry.selective)
put("insertion_order", entry.order)
put("enabled", !entry.disable)
put("position", if (entry.position == 1) "after_char" else "before_char")
put("case_sensitive", entry.caseSensitive)
put("extensions", JSONObject().apply {
    put("position", entry.position)            // numeric, for ST
    put("selectiveLogic", SelectiveLogicCodec.toSt(entry.selective))
    put("depth", entry.depth); put("role", roleInt(entry.role))
    put("probability", entry.probability); put("useProbability", entry.useProbability)
    put("scan_depth", entry.scanDepth); put("match_whole_words", entry.matchWholeWords)
    put("group", entry.group); put("group_weight", entry.groupWeight)
    put("group_override", entry.groupOverride)
    put("prevent_recursion", entry.preventRecursion); put("exclude_recursion", entry.excludeRecursion)
    put("delay_until_recursion", entry.delayUntilRecursion)
    put("sticky", entry.sticky); put("cooldown", entry.cooldown); put("delay", entry.delay)
    put("exclude_greeting", entry.excludeGreeting); put("outlet_name", entry.outletName)
    put("use_group_scoring", entry.useGroupScoring); put("ignore_budget", entry.ignoreBudget)
    put("display_index", entry.displayIndex)
    put("lumiverse", /* keep app-only extras namespaced */ ...)
})
```
Keep the flat ST-style aliases the app already writes — they're harmless and help tolerant readers — but `id` + `extensions` are mandatory for ST.

Also in the same function: **`assets` ignores `card.assets`** and re-derives them from `defaultAssetDescriptors(card.expressions)` (`:314-316`). Any hand-authored or imported asset list (custom icon URI, `user_icon`, background) is silently replaced on export. Persist and re-emit `card.assets`.

---

### P0-6. Missing ST card extensions → every card exports with no depth prompt / no world binding

`exportCharacterCardV2Json` writes `extensions` containing only `{ lumiverse: {...} }`. SillyTavern reads several optional-but-important extensions that the model has **no fields for at all** (grep for `depth_prompt`, `talkativeness`, `"world"` in `model/` returns nothing):

| Extension | Why it matters |
|---|---|
| `extensions.depth_prompt {prompt, depth, role}` | SillyTavern's "Character's Note" — the standard anti-drift mechanism, injected at depth and constantly. This app's own `postHistoryInstructions` is the natural source. Without it, most cards drift in long chats and the author has no control. |
| `extensions.world` | The world-book *name* binding. |
| `extensions.talkativeness`, `extensions.fav`, `extensions.depth_prompt.role` | Group-chat behaviour, library curation. |

Add `depthPrompt: String`, `depthPromptDepth: Int = 4`, `depthPromptRole: String = "system"`, `worldBookName: String`, `talkativeness: Float` to `CharacterCardV2` and emit them under `extensions`, **merged with** (not replacing) the `lumiverse` block. Note ST will *drop* unknown `extensions` keys on its own re-export, so keep Lumiverse data under a namespaced key and don't rely on ST to round-trip it.

---

## 2. P1 — Data-loss and round-trip bugs

| # | Issue | Where | Detail / fix |
|---|---|---|---|
| P1-1 | **Import drops every `extensions.*` field** | `importUniversalBytes` → `parseImportedJson` | A card imported from ST/Chub loses `depth_prompt`, `world`, `talkativeness`, regex scripts, and any vendor extension. Re-exporting silently strips an author's setup. Preserve the raw `extensions` object on the card model (`rawExtensions: Map<String,Any>`) and merge on export. |
| P1-2 | **`use_regex` / regex keys unsupported** | absent from `STEntry` | CCv3 requires `use_regex` and ST/Lumiverse both support regex keys. Without a field, regex keys get exported as literal strings that can never match, and imported regex lorebooks are silently broken. Add `useRegex: Boolean` + `use_regex` on export, and make the linter flag keys that *look* like regex under non-regex mode. |
| P1-3 | **Entry order semantics inverted vs both platforms** | `KanbanPriorityTier`, `STEntry.order` docs ("higher wins") | SillyTavern sorts `b.order - a.order` for *scanning* priority but the prompt block is emitted **lowest insertion_order first** (`world-info.js:88`, spec: "the lower the number, it would be added to the prompt earlier"). Lumiverse does `a.order_value - b.order_value` (ascending) for prompt order (`prompt-assembly.service.ts:5078`) and `b.priority - a.priority` then `a.order_value` ascending for budget (`world-info-activation.service.ts:531-536`). Net: **higher `order` = stronger/closer to the reply in ST; ascending = earlier in the prompt in Lumiverse.** The app teaches "higher wins in budget & group overrides" as if universal. Worse, Lumiverse's importer uses `resolveImportOrder()` which prefers `displayIndex` over `insertion_order` (`world-books.service.ts:2441-2448`) — so **the app's own `displayIndex` (list position) silently overwrites the author's carefully tuned Order** on Lumiverse import. Fix: don't emit `displayIndex` in world-book exports (or emit it equal to `order`), and document the two platforms' order semantics separately. |
| P1-4 | **`entryToJson` writes app-only fields into the ST world-info payload** | `:218-222` `sceneEventType`, `sceneSeverity`, `activeInstructionEnabled` | Harmless to readers, but it pollutes the file and, per the CCv3 spec, application-specific data "MUST" go in `extensions`. Namespace them (`extensions.loreMaster.*`) so other tools can round-trip cleanly. |
| P1-5 | **Lumiverse "native" export is a guess** | `UniversalExporter.kt:88-140` (`LUMIVERSE_WORLDBOOK_DTO`) | Lumiverse's real import path is `POST /world-books/import` with a lorebook-shaped body and `payload.type === "lumiverse_world_book"` to engage native parsing; every field it reads is snake_case (`order_value`, `group_name`, `group_override`, `subtitle`…). The app emits `platform: "Lumiverse Native"`, `group`, `order`, `entry_type`, `lore_recall_metadata`, and a `version` — none of which Lumiverse reads, and `group` maps via alias so it's fine, but `order` loses to `displayIndex`. Make this export *actually* Lumiverse-shaped: `type: "lumiverse_world_book"`, `order_value`, `group_name`, `folder`, `tags`, `priority`, `use_regex`, `wi_marker`. |
| P1-6 | **ZIP-scan is O(n) per byte and can mis-fire** | `findZipHeaderOffset` scans every offset for `PK\x03\x04` | For a 20 MB card this is 20 M iterations, and a PNG/JPEG whose compressed bytes happen to contain the magic number can be mis-parsed as a charx slice. Use `0x50 0x4B 0x03 0x04` search via `indexOf` on a `ByteArray` + a validated local-file-header check, and prefer the polyglot convention: **scan only the first 64 KB** (where every known polyglot places the embedded zip) plus a `lastIndexOf` check at the tail. |
| P1-7 | **`.charx` writer omits what the bundle promises** | `exportCharxArchiveBytes` | It writes `assets/emotion/images/*.png` but `assets` in `card.json` also advertises `background/images/sanctum.png` — which is never written. A strict reader (`embeded://` resolution) will 404. Either write a real background or drop the descriptor. Also: `lumiverse_modules.json` is written but **nothing on Earth documents that filename** — Lumiverse's own release notes reference `lumiverse_modules.json` (see §3), so keep it, but make it *additive* and never a substitute for spec fields. |
| P1-8 | **Import merges lorebooks with UID collisions unchecked by names** | `LoreMasterViewModel.importFromBytes` | It remaps imported UIDs to `maxUid+1…`, which is correct, but it *appends* entries with no duplicate detection (same title/key) and no "merge vs replace" choice. Importing the same book twice doubles it silently. |
| P1-9 | **Emergency backup is unversioned and shared across projects** | `LoreMasterViewModel.kt:216,326,667` | A single `cacheDir/emergency_active_universe.json` holding *whichever project was last mutated*. `recoverEmergencyBackup()` will happily overwrite a different active project with it. Also `.cacheDir` is wiped by the OS under storage pressure — that's the opposite of an emergency backup. Version the payload (`schemaVersion`), write per-project (`emergency_<id>.json`), keep the last N, and put them in `filesDir`. |
| P1-10 | **Serialisation is hand-rolled JSON, field by field, twice** | `serializeProject`/`deserializeProject` (~560 lines) | Every new model field needs three edits (serialise, deserialise, and the `cards` branch) and a typo silently drops data (`creatorNotes` is read as `c.optString("creatorNotes")` but there's no `.getOrNull` guard; `assets` isn't persisted at all). Replace with a `@JsonClass(generateAdapter = true)` Moshi adapter (Moshi + KSP are already dependencies) or `kotlinx.serialization`. This alone will retire P1-1, P1-9 and a class of future bugs. |

---

## 3. P1 — Claims in the UI/prompts that aren't true (credibility risk)

These matter because the app regularly asserts platform facts to the user *and* to the LLM. Wrong assertions get baked into generated lore.

| Claim | Reality |
|---|---|
| `"----"` delimiter "creates a hard token boundary in Lumiverse & SillyTavern" (`DynamicPromptBuilder`, `CrossRefAndAuditEngine`, `validateForExport`) | **Italics in markdown, nothing more.** Neither platform treats `----` specially. The *advice* is defensible (a visible separator helps both humans and models), but the stated mechanism is false, and the auditor treats a missing `----` as a defect (`TOKEN_HYGIENE`). Demote to a style hint, or reframe as "separator aids scanability". |
| Folder dividers are "0-token" (`isSectionDivider`, `DreamWeaverBook`) | ST will not insert content for a disabled entry, so 0 tokens is *effectively* true **for ST**; Lumiverse requires `content` to be meaningful (`hasMeaningfulWorldInfoContent`) and skips empty entries at insertion, so also fine. **But** disabled entries with `content: ""` still count toward entry totals in some UIs and always cost a round-trip. Acceptable; just don't call the *`===\u200b===` title convention* a "Lumiverse feature" — Lumiverse's own organisation primitive is `folder` + `tags` on the entry (see `world-books-organization-charx.test.ts`), which the app doesn't emit at all. **Adding `folder`/`tags` to the Lumiverse export is a cheap, real win.** |
| "Databank: reference entries with `{{databank::slug}}`" (`UniversalExporter` MD export) | Lumiverse's real macros are `{{databank}}`, `{{databank::count}}`, `{{databankActive}}`, `{{databankCount}}`, `{{databankRaw}}` — they return *retrieved* chunks, there is no per-document slug addressing. The generated markdown tells users to type something that expands to nothing. Rename to "Knowledge base source file" and drop the fake macro, or emit the supported macro names. |
| `lore_recall_metadata: { is_vector_ready: true }` | Hard-codes `true` even for entries with no embeddings; and Lore Recall is a third-party Spindle extension (`Archkr/Lumiverse-LoreRecall`) with its own per-book tree/permissions model — not part of the world-book file format. Cosmetic, but it's fabricated metadata in an interchange file. |
| Simulator claims to mirror platform activation, but: **`probability` is never evaluated** (grep: only referenced in a prompt string), `useProbability`, `useGroupScoring`, `excludeGreeting` are decorative, and group selection is *always* "highest order wins" whenever any member sets `groupOverride` | ST: if any member has Prioritize Inclusion → highest Order wins; **otherwise a weighted random roll on `groupWeight`**. Lumiverse: same idea via `applyWorldInfoGroupLogic`. The simulator should take a seeded RNG, honour `probability`, and report "won by weight roll (seed 42)". Right now it over-reports determinism, which is exactly the wrong error for a QA tool. |

---

## 4. P1 — Token accounting is wrong in a way that misleads every budget decision

- **`estimateTokens()` is `(chars+3)/4` everywhere** (`STEntry`, `CharacterCardV2`, `UniversalExporter`, `MultiTurnSimulatorEngine`). That's fine as a *heuristic* — but the app prints it as a number next to a budget and never says it's an estimate. Lumiverse itself uses `ceil(len/4)`; SillyTavern uses the real tokenizer for the model you've selected, which can differ by 20-40 % on non-English text and on CJK by 2-3×. Since a large share of card/lore content is user-written prose (and `supportsRtl` is on in the manifest), the error is material.
  **Fix:** ship one tokenizer or make the unit explicit (`~1.2k est. tokens`), and calibrate per-platform. Cheapest correct move: bundle a small BPE vocab (or `jtokkit` for cl100k/o200k) and let the user pick "estimate / cl100k". Also add a **per-entry token column with the real cost of `description + personality + scenario` treated as *permanent* tokens** (see §5) — right now the card token view lumps permanent and transient fields together.
- **No indication of *permanent vs transient* card tokens.** Community consensus (and SillyTavern's own docs) is: description/personality/scenario are sent every turn → keep permanent fields ~300-600 tokens; `first_mes` and `mes_example` are transient/scroll-away but set the writing style. The app's `estimateCardTokens()` adds all of it into one number. A two-part ("permanent 612 / transient 940") readout would teach the single most valuable budgeting lesson in the hobby.

---

## 5. Feature gaps vs what the platforms now support

Ranked by value ÷ effort. Everything here is verified present in the current Lumiverse/ST code, not speculative.

**High value, low effort**
1. **`folder` + `tags` in the Lumiverse world-book export** — Lumiverse's real organisation model (entries carry `folder`/`tags`, its importer reads both). This replaces the app's fake `===` dividers with a native feature. Cheap once P1-5 is done.
2. **`character_book` spec conformance** (P0-5) + **`depth_prompt`** (P0-6) — two fields between them fix the top two "my card drifts / my embedded lore vanished" complaints.
3. **Position completeness**: expose 5/6/7 (examples top/bottom, outlet) with a one-line explanation of when each wins. The outlet workflow (`{{outlet::Name}}`) is powerful and almost unused by tooling.
4. **`use_regex` support + regex-key validator** (P1-2) — plus a "test this key against this text" mini-tool; regexes are the #1 source of silent dead entries.
5. **Export targets that exist**: `lorebook_v3` (`{spec:"lorebook_v3", data:{...}}`) per CCv3, and a plain `{entries:{}}` ST file. Both are one-liners given the codec.

**High value, medium effort**
6. **Sticky/cooldown/delay timeline visualiser.** The app already models all three and even has sensible defaults (3/3/2). Show the message-by-message state machine from ST's docs (`M0 delay → M1 activate → M2-4 sticky → M5-6 cooldown → M7 free`) for an entry, plus a "what will be on at turn 12?" projection. Nobody else does this well and it's the single most confusing corner of the format.
7. **Import-provenance & fidelity report.** Lumiverse's Weaver shows "what the file carries" before acting. Mirror that: on import, show a diff of *what will be preserved / normalised / lost* (e.g. "regex keys → will be exported as literals", "3 extensions dropped"). It directly de-risks P1-1.
8. **Bulk operations with a real preview**: split oversized entry (the app has `autoSplitOversizedEntry`, but it naively halves by line count — split on semantic boundaries/headings), merge duplicates, re-key across entries, normalise positions, and "convert legacy `keysecondary`-only entries to selective". Lumiverse has a bulk-patch surface (`lorebookBulkPatch.ts`) for a reason.
9. **Diff/merge for lorebooks** (A vs B, entry-level). Studio-tier lorebook authors work across iterations; a JSON diff that understands history keys is a genuine differentiator.
10. **Card "slim-down" already exists** (`slimDownCharacterCard`) — extend it to output a **card + bound world-book** split (Lumiverse Weaver's model: lean card, rules book, lore book), with a token before/after report.

**Worth considering**
11. **Character Card V3 asset pipeline**: real portrait upload → `assets[type=icon]`, `emotion` set generation, correct `embeded://` paths, and *archive the original bytes* so re-export doesn't re-render placeholder art (today `renderCharacterPortraitPng` generates text-on-gradient, which will overwrite a user's real portrait on every export).
12. **Group-chat readiness check**: `group_only_greetings`, `talkativeness`, and "does this card narrate other people?" — the most common quality failure in multi-bot setups.
13. **Regression suite for the format layer**: golden-file tests that read a `sample_book.json` + `sample_card.png` produced by *SillyTavern itself* and assert byte-for-byte round-trip of every field the app supports. There are only 8 unit tests today; the format layer is the part that must never regress.
14. **Shareable "audit report"** (PDF/markdown export of the Canon Auditor output). Turns an internal QA tool into something an author can post with a card.

---

## 6. Android / engineering audit

| Area | Finding | Fix |
|---|---|---|
| **Threading** | `exportCharxArchiveBytes` and `exportCharacterCardPngBytes` are called **directly from Compose click handlers** (`MainActivity.kt:769,776`). They do `Bitmap.createBitmap` + `Canvas` + PNG encode + a full ZIP write for *every* expression sprite on the main thread. A card with 8 expressions = 9 bitmaps + 1 zip, blocking the frame. | `withContext(Dispatchers.Default/IO)` behind a `producingState`/`isExporting` flag, with a progress indicator. |
| **Startup work on main** | `init {}` of the ViewModel reads a `cacheDir` file synchronously; `repository.ensureSeededIfEmpty()` seeds via `serializeProject` (JSON) — check it's on IO. | Move the emergency check off the constructor; make seeding a suspend init. |
| **Threading (rest)** | Only **2** `Dispatchers.` references in the entire app; everything else rides `viewModelScope.launch` on `Main.immediate`. Room's suspend DAOs are safe, but `serializeProject`/`deserializeProject` (hand-built JSON, potentially large) run on main during every debounced save (180 ms). | Wrap `toEntity`/`fromEntity` in `withContext(Dispatchers.IO)`; move the emergency-file write off main (it's inside the same launch). |
| **API key storage** | BYOK keys are written to **plain `SharedPreferences`** json (`persistConnectionProfiles`, `prefs.edit()…apiKey`). `android:allowBackup="true"` with **empty** `backup_rules.xml`/`data_extraction_rules.xml` means those keys are eligible for **cloud backup and device transfer**. | Use `EncryptedSharedPreferences` (or DataStore + Keystore-wrapped key); add `<exclude domain="sharedpref" path="loremaster_profiles_prefs.xml"/>` to both rule files. This is a real, shippable credential-hygiene bug. |
| **Cleartext / network** | No `networkSecurityConfig`; `targetSdk 36` so cleartext is off by default — fine — but `CUSTOM_OPENAI.defaultBaseUrl` is user-editable, so a user can point at `http://…` and get an opaque `CLEARTEXT communication not permitted`. | Validate scheme and explain, or ship a config that allows cleartext only for `10.0.2.2`/localhost (dev). |
| **Room** | `fallbackToDestructiveMigration(dropAllTables = true)` on a 3.3k-line persistence layer holding every project. A future schema bump = silent total data loss. | Export the schema, write `Migration`s, and (until then) keep the JSON mirror + a user-visible "backup all projects" export. |
| **Undo/redo** | `undoStack` holds full deep copies of `UniverseProject` (up to 50). With 250 entries × long content × cards, that's easily tens of MB and it's all on the main-thread state. | Store diffs or cap by total bytes, not count. |
| **Giant composables** | `StudioScreen.kt` is **3,671 lines** in one composable file; `CanonAndGraphScreen.kt` 2,511; `SimulatorAndModals.kt` 2,624; `ForgeWizardScreen.kt` 2,367. Expect recomposition storms and unreadable reviews. | Split by panel; hoist state; add `@Immutable` to models used as parameters (right now `STEntry`/`UniverseProject` are plain `data class` with `List` fields → Compose can't skip stability) — an easy, measurable perf fix. |
| **State model** | `LoreMasterUiState` appears to carry `projects` + `activeProject` + all audit results; `commitProjectMutation` rebuilds the whole list on every keystroke-ish event. | Normalise: active project id + per-panel derived state; derive audits in a `snapshotFlow`/`map` rather than writing them back into state. |
| **a11y** | Actually a **strength**: 175 `contentDescription` uses vs only 37 `IconButton`s, i.e. descriptions are attached beyond icon buttons. Residual risk is the custom-drawn "instrument" chrome (chamfered/angled buttons) where hit targets are painter-drawn rather than layout-sized. | Spot-check the custom chrome with TalkBack for 48 dp targets and focus order; nothing systemic to redo. |
| **i18n** | 10 strings in `strings.xml`; everything else is hard-coded English across 34k LOC, despite `supportsRtl="true"`. | Decide: either drop the pretense of localisation or extract strings per screen as you touch them. |
| **Tests** | 8 unit tests total (`ExampleUnitTest` 5, `ExampleRobolectricTest` 3) for 34.8k LOC; zero tests for the codec's export shapes, the selective-logic mapping, or the importer. | Golden-file round-trip suite (see §5.13). This is the highest-ROI engineering work in the repo. |
| **Build** | No Gradle wrapper JAR or `gradlew` script committed (`gradle/wrapper/` contains only `gradle-wrapper.properties`) — the project cannot be built from a fresh clone without a local Gradle. `metadata.json`/`.env.example` reference AI Studio. | Commit the wrapper (`gradle wrapper --gradle-version X`); add a README with build steps and the AI Studio caveat. **There is no README at all** — for a public repo that's the difference between "interesting" and "usable". |
| **Secrets** | `.env.example` documents that no client key is needed (correct for Firebase AI Logic), but BYOK keys are still client-side — worth one sentence in the README about where they're stored. | Document. |

---

## 7. The two "killer" opportunities

Everything above is hygiene. These two are where the app could actually win.

### 7.1 Make *fidelity* the product: "Export verification, not export guessing"
The app's entire promise ("will this behave the same in SillyTavern and Lumiverse?") is currently unproven — and, per P0-1/2/4/5, partly false. A **conformance harness** turns the weakness into the moat:
- Bundle reference fixtures produced by **SillyTavern itself** and **Lumiverse itself**.
- For every export, run an in-app "Conformance" panel: *N fields preserved, M normalised, K will be lost in platform X* — with the reason and the platform source cited.
- Ship the harness as an open test suite so authors can trust it. Nobody in this ecosystem has a cross-platform conformance checker; the pain is real and chronic (every "my lorebook doesn't fire" thread is this).

### 7.2 Teach the craft inside the tool
The app already has the audit surface; what it lacks is **pedagogy tied to evidence**:
- A per-entry "why did this (not) fire?" panel: scan window, key match mode, selective logic as a truth table, group competition, budget position.
- A **pre-flight checklist** modelled on the community's consensus failure modes (constant-entry count, entry length in tokens, key specificity, permanent vs transient card tokens, greeting-turn bloat) — the app has all the inputs, it just reports them as "issues" rather than "here's what will happen".
- **Template library** seeded from real, public high-performing structures (Ali:Chat / PList / plain-prose tradeoffs are already discussed in the community; the app could let an author pick a card *dialect* and see the token cost of each).

---

## 8. Suggested order of work

| Sprint | Items |
|---|---|
| **1 — Correctness** | P0-1 selective logic (+ tests) · P0-4 positions · P0-2/P0-3 budget & scan depth · P0-5 `character_book` shape · P0-6 `depth_prompt` |
| **2 — Round-trip** | P1-1 extension passthrough · P1-2 `use_regex` · P1-5 real Lumiverse payload · P1-3 order/`displayIndex` · P1-10 Moshi serialisation |
| **3 — Trust** | Fix the false claims in prompts/UI (§3) · real tokenizer or honest estimate · simulator: probability + seeded group rolls · import fidelity report |
| **4 — Features** | folder/tags · positions 5/6/7 · sticky/cooldown timeline · bulk ops · diff/merge · conformance harness |
| **5 — Platform** | threading fixes · encrypted prefs + backup rules · Room migrations · composable split + stability annotations · wrapper + README · golden tests |

---

## 9. Sources consulted

- SillyTavern `public/scripts/world-info.js` (`world_info_logic`, `world_info_position`, `convertCharacterBook`, `sortFn`, budget settings), `src/endpoints/worldinfo.js`, `public/script.js` (`extension_prompt_roles`) — cloned at HEAD.
- SillyTavern docs: World Info (keys, selective logic, positions/outlets, timed effects, inclusion groups, budget); character-card docs.
- Lumiverse `src/services/world-books.service.ts` (`normalizeImportedEntryInput`, `resolveImportOrder`), `world-info-activation.service.ts` (`bucketByPosition`, `finalizeActivatedWorldInfoEntries`, budget), `prompt-assembly.service.ts` (ordering), `src/routes/world-books.routes.ts` (import endpoints), `frontend/src/lib/i18n/worldBookEntryLabels.ts` (selective-logic labels), `developer-docs/docs/backend-api/world-books.md` (`WorldBookEntryDTO`), `user-docs/docs/{characters,weaver}`.
- Character Card V3 specification: embedding (PNG `ccv3`, CHARX `card.json` + `embeded://`), `assets`, `group_only_greetings`, Lorebook object + `lorebook_v3` wrapper, decorators.
- Community best-practice write-ups on card fields, permanent vs transient tokens, scan depth/budget, constant-entry discipline, and entry sizing.
