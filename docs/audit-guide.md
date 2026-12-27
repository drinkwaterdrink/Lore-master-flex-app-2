# Writing and testing world books • Audit guide 1.2

The in-app reviewer uses the compact knowledge topics in [AuditReview.kt](../app/src/main/java/com/example/ai/AuditReview.kt). Entry review receives evidence, organization, activation and target-runtime guidance. Cross-batch canon comparisons use the evidence guidance. Ask AI also receives writing guidance. Prompt Studio's AI Auditor slot supplies shared reviewer preferences across these requests. This companion gives authors examples and test procedures. The host, its version and the active prompt configuration determine actual behavior.

Imported books can use a different taxonomy or omit categories entirely. Use an entry's primary purpose to distinguish a cast profile from a scene involving the cast. A scene that happens in an identifiable location can still belong under a scene path if its main job is to advance a sequence. Treat folders and title tags as author hints. A label change should leave the content, trigger keys, placement and inclusion group intact.

Open Trace → Audit → Suggest Organization to request folder proposals with an entry quote and a reason. Apply a single proposal or select several and apply them together. Find accepted folders in Codex. Lumiverse export includes the folder field. SillyTavern uses its own World Info layout.

## Start with the moment of use

Write three chat lines before writing an entry. One should need the information, one should only resemble the trigger, and one should occur after the information stops being relevant. Name the fact that must reach the model in each case. Test these lines in Trace → Audit → Test opening greeting or Test Lab. Inspect the destination prompt after export. The local simulator estimates behavior and cannot see a host's live retrieval index, hidden prompts or persistent chat state.

| Pillar | Good starting point | Avoid |
|---|---|---|
| Premise and immutable rules | Keep only rules needed in nearly every reply constant. Give exceptions their own conditions. | Putting a complete setting encyclopedia in permanent context |
| Locations | Name, unique landmarks, constraints and what changes when the place is active | Making “door” summon every building |
| Cast | Identity, motives, knowledge limits and what they do under pressure | Repeating a full character card on every name mention |
| Institutions and factions | Authority, incentives, conflicts and observable actions | Grouping all factions into one mutually exclusive bucket |
| Objects and mechanics | Prerequisite, action, cost, result and failure mode | Leaving the actor or target implicit |
| Scene sequence | Separate invitation, arrival, briefing and aftermath if different messages need them | Using a shared path as evidence that scenes are copies |
| Secrets and progression | Separate public clues from reveal conditions. Use actual state, explicit user control or a host-supported mechanism. | Treating a keyword, delay or probability roll as guaranteed secrecy |
| Current state | Keep dated changes, who knows them and when they expire | Treating an old belief and a later discovery as an automatic contradiction |

These are optional authoring patterns. A two-entry book can be complete. A prefix such as Harbor / Customs is a navigation aid. Include the subject in the body so the model can understand it without the title. Names, concrete verbs and consequences usually carry more usable information than decorative labels.

**Example.** “At North Quay, the tide clerk stamps cargo manifests only at low tide. At high tide she issues a dated queue slip. Medical boats bypass the queue.” Try “North Quay manifest” and “the clerk waves a medical boat through.” Compare with “I bought a tide clock.” If the clerk must be relevant outside the quay, give her independent triggers. If both entries always travel together, splitting could increase cost. Preserve the writer’s prose style, placeholders, intentional formatting and ambiguity.

## Activation checklist

1. **Availability.** Check that the correct book is enabled and attached to the intended chat or character. Count disabled entries, section markers and unavailable sources separately. Constants skip ordinary keyword gating but still have costs. A retrieval-only entry may have no useful keyword.
2. **Primary keys.** Prefer names, aliases and natural phrases characters actually say. Include meaningful spelling variants and multilingual forms when useful. A common noun may be legitimate in a narrowly scoped book. Test an unrelated sentence before removing it.
3. **Secondary logic.** Given a primary match, ANY accepts one or more secondary hits, ALL requires all, NOT ANY requires none and NOT ALL rejects only a complete set. For two keys, test neither, each individually and both. Preserve host-specific encodings when converting. Flex’s internal codes differ from SillyTavern export codes.
4. **Text matching.** Resolve inherited scan depth, case and word boundaries. Whole-word matching can avoid accidental substrings but can miss inflections or languages without spaces. Regex is useful for structured stage cues. Test punctuation, literal slashes and host dialect before suggesting a pattern. Scan depth selects messages to inspect. Injection depth places the result.
5. **Scan sources.** Participant names or configured character fields may trigger a match even when absent from dialogue. SillyTavern depth zero has special behavior. Lumiverse greeting exclusion removes the opening message from keyword scanning. An intentionally triggered first scene is a reason to keep greeting scanning enabled.
6. **Selection.** Probability acts on an eligible candidate. A disabled probability toggle changes how to interpret its stored value. A weight is relative to other eligible members of a group. Group scoring and overrides can change which members compete. Test each alternative alone and then all together.
7. **Recursion.** A direct hit on a quay may activate an entry naming the clerk. If the clerk also references the quay, inspect the actual chain. Blocking incoming recursive activation on the clerk differs from blocking onward recursion from the quay. Delay-until-recursion is appropriate only when a parent can actually supply the trigger. Test recursion enabled and disabled. Avoid host-specific markup without target verification.
8. **Timing.** In SillyTavern, sticky retains an activation, cooldown starts after persistence ends, and delay requires a minimum chat length. Try the same key before eligibility, at activation, during persistence, during cooldown and after expiry. Check Lumiverse separately. Timers cannot establish whether a plot milestone happened.
9. **Budget.** Compare the host’s context percentage, fixed cap, actual configured window, reserved output and tokenizer. Measure one active turn, including constants and chains. An entry using 600 tokens costs 5% of a 12,000-token book budget when included. Annualized book size and raw entry count do not predict a particular turn. Ignoring budget can displace other prompt material. Reserve it for a tested need.

## Order, placement and grouping

**SillyTavern.** Choose the destination first. Before/after character definitions provides background. Example positions use example formatting and may disappear under example handling. Author’s Note positions depend on that feature being active. At-depth places content within chat history with the chosen role, with depth zero at the bottom. Outlets require a corresponding macro in a supported prompt field. Confirm the result in the assembled prompt. Within a comparable position, higher insertion order generally places material later. When the budget is tight, constant and direct matches can take precedence over other candidates. Compare the same conversation with a smaller budget to identify displaced facts.

**Lumiverse.** The API distinguishes order within a position bucket from activation priority. Inspect both values in the original file and destination. Position 0, 1 and 4 correspond to before, after and at-depth placement. None is a subject category. Use the host activation preview when available. Do not infer compatibility from field names alone.

**Worked order example.** Within a single SillyTavern position, try general port law at 100, a local customs exception at 120 and a current emergency at 140. Leave gaps for revisions. Write the exception explicitly. Verify all three fit and inspect their final order. Only port law and the emergency may both be needed. Give the emergency a distinct activation condition. Avoid globally renumbering an imported book or copying these values into Lumiverse priority.

**Groups.** Organize the index with folders or title paths. Reserve one inclusion group for mutually exclusive variants such as fog, clear and storm. If two states must coexist, keep them out of the same competition. In SillyTavern, scoring narrows candidates by matching keys, priority selection can resolve competing overrides by order, and weighted selection is relative. Try one eligible state, two competing states and a tie. A folder called People is usually appropriate. An inclusion group called People could accidentally silence a second character.

## What AI can establish

Deep Audit sends batches of enabled, non-divider entries to the configured provider. A title index supplies orientation, with titles shortened to 90 characters and the index capped at 12,000 characters. Each primary batch carries complete bodies, selected settings and author rules. The batch target is 18,000 serialized entry characters or 16 entries. A large single entry travels whole and may exceed a provider limit. A targeted follow-up pass compares entries from different batches sharing a sufficiently specific key or full title. It chooses one earlier match per later entry, so it cannot cover every possible pair. A successful response means the provider returned parseable findings or an empty list. It cannot prove the model understood every fact.

The reviewer must quote the body of each referenced entry. Flex checks those spans and ignores model edit commands. Evidence of a quotation alone cannot prove the conclusion. Use Ask AI to challenge an advisory and compare its recommendation with a local activation test. AI advice is read-only. Open Codex for edits. Incomplete batches can be retried during the current session. A fresh full run costs additional requests.

## Sources and interpretation

- [SillyTavern World Info](https://docs.sillytavern.app/usage/core-concepts/worldinfo/) covers placement, triggers, scan sources, groups, recursion, timed effects, budgeting and retrieval.
- [Lumiverse World Books API](https://docs.lumiverse.chat/backend-api/world-books/) documents fields, greeting exclusion, priority, order and activation preview.
- [Bunzai lorebook guide](https://github.com/Vaudeville-Studios/Bunzai/blob/3e2f85e/docs/guide/lorebooks.md) provides an editor-oriented distinction between triggering and placement.
- [Community discussion on authoring lorebooks](https://www.reddit.com/r/SillyTavernAI/comments/1dob905/) offers examples of character-specific and world-specific organization. Treat this as writing inspiration. Prefer reproducible host evidence for engine behavior.
