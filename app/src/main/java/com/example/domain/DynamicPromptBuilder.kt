package com.example.domain

import com.example.model.CreationWizardConfig
import com.example.model.NamingTaxonomyStyle
import com.example.model.TargetPlatform

object DynamicPromptBuilder {

    /**
     * Builds the exact conditional Entry Naming Taxonomy & Visual Folder Divider prompt rules
     * controlled by `enableSmartNaming`, `namingStyle`, and `insertSectionHeaders`.
     */
    fun buildNamingTaxonomyPromptRules(
        enableSmartNaming: Boolean,
        namingStyle: NamingTaxonomyStyle,
        insertSectionHeaders: Boolean
    ): String = buildString {
        appendLine("ENTRY NAMING TAXONOMY (`comment` / TITLE FIELD RULES):")
        appendLine("Note: The `comment` (title) field in SillyTavern V2/V3 and Lumiverse WorldBookEntryDTO JSON is strictly for human UI navigation and metadata indexing (like Lumiverse-LoreRecall).")
        if (!enableSmartNaming) {
            appendLine("• Name each entry's `comment` (title) using simple, natural proper nouns (e.g., 'Aria Blackwood', 'Royal Tavern'). Do not add bracketed category tags.")
        } else {
            appendLine("• Selected Naming Style: ${namingStyle.label} (Example: `${namingStyle.example}`).")
            appendLine("1. Module-Specific Category Prefix & Group Alignment: Every entry's `comment` (title) MUST begin with its exact world-building module tag, AND its `group` MUST match that module tag (unless part of a dedicated state-override / weighted event deck):")
            appendLine("   - `[Rules]` (Hard world laws, axioms, metaphysics, constants — module=foundation, group='[Rules]')")
            appendLine("   - `[Magic]` (Magic systems, rituals, spells, abilities, tech mechanics — module=systems, group='[Magic]')")
            appendLine("   - `[NPC]` (Individual named characters ONLY; NEVER tag places, gates, spells, or doctrines as [NPC] — module=characters, group='[NPC]')")
            appendLine("   - `[Locations]` (Locations, regions, buildings, rooms, gates — module=locations, group='[Locations]')")
            appendLine("   - `[Factions]` (Factions, houses, guilds, orders, institutions — module=factions, group='[Factions]')")
            appendLine("   - `[Items]` (Weapons, relics, grimoires, artifacts, consumables — module=objects, group='[Items]')")
            appendLine("   - `[Lore]` (History, eras, treaties, myths, cosmology — module=history/cosmology, group='[Lore]')")
            appendLine("   - `[Secrets]` (Conspiracies, forbidden truths, mysteries, rumors — module=secrets, group='[Secrets]')")
            appendLine("   - `[Culture]` (Daily life, etiquette, traditions, economy, politics — module=sociology/economy/politics, group='[Culture]')")
            appendLine("   - `[Speech]` (Slang, idioms, honorifics, dialogue patterns — module=lexicon, group='[Speech]')")
            appendLine("   - `[Flora/Fauna]` (Bestiary, creatures, flora, fauna, ecosystems — module=biology, group='[Flora/Fauna]')")
            appendLine("   - `[Dynamics]` (Scene events, combat phases, reactive hooks — module=dynamics, group='[Dynamics]')")
            appendLine("   - `[Hazards]` (Curses, anomalies, environmental threats — module=hazards, group='[Hazards]')")
            appendLine("   - `[<CustomModuleName>]` (For any user-defined custom module, use its exact bracketed name as both title prefix and `group`).")
            appendLine("2. Entity-First Clustering (For Split or Multi-State Entries): Whenever generating multiple entries for the same entity (such as the 3-Part NPC Split or Inclusion Group State Overrides), ALWAYS place the entity's name immediately after the category tag, followed by ` — ` and the sub-part so alphabetical sorting keeps them grouped together:")
            appendLine("   - `[NPC] Aria Blackwood — 1. Identity`")
            appendLine("   - `[NPC] Aria Blackwood — 2. Presence & Voice`")
            appendLine("   - `[NPC] Aria Blackwood — 3. Secrets`")
            appendLine("   - `[NPC] Aria Blackwood — State: Transformed`")
            appendLine("3. Breadcrumb Hierarchy for Locations: When generating sub-locations (cities inside kingdoms, rooms inside buildings), format the title using ` > ` breadcrumbs so child locations sort directly underneath their parent region:")
            appendLine("   - `[Locations] Area 51`")
            appendLine("   - `[Locations] Area 51 > Hangar 18`")
            appendLine("   - `[Locations] Area 51 > Hangar 18 > Cryo Lab`")
            appendLine("4. Trigger Keyword Hygiene: Keep `key` and `keysecondary` to short, natural 1–3 word roleplay triggers (never include parenthetical explanations or `...` placeholders inside trigger keys).")
        }
        if (insertSectionHeaders) {
            appendLine()
            appendLine("AUTO-INSERT VISUAL FOLDER DIVIDERS (ACTIVE):")
            appendLine("• Include disabled, 0-token blank divider entries (`disable: true`, `key: []`, `content: \"\"`) with tiered `order` values (`100`, `80`, `60`, `40`, `20`) formatted as:")
            appendLine("  - `═══ 01. SYSTEMS & RULES ═══` (order: 100)")
            appendLine("  - `═══ 02. CAST & NPCS ═══` (order: 80)")
            appendLine("  - `═══ 03. ATLAS & LOCATIONS ═══` (order: 60)")
            appendLine("  - `═══ 04. FACTIONS & ITEMS ═══` (order: 40)")
            appendLine("  - `═══ 05. LORE & EVENTS ═══` (order: 20)")
        }
        appendLine()
        appendLine("STOP SENDING ANONYMOUS ENTRIES (ENTITY SELF-IDENTIFICATION RULE):")
        appendLine("• Because SillyTavern and Lumiverse do NOT send `entry.comment` to the LLM prompt, NEVER start an entry's `content` with nameless pronouns like 'She has silver hair...'.")
        appendLine("• Immediately after the opening `----` delimiter line, explicitly state the entity name and category on the first content line (e.g., `[Entity: Aria Blackwood (Character)]` or `Name: Aria Blackwood`).")
    }

    /**
     * Dynamically builds the system and user instructions for AI Lorebook synthesis.
     * Strictly follows the Dynamic Prompt Assembly Rule:
     * Only appends instructions for modules that are toggled ON.
     * When toggles are OFF, enforces standard, flat, clean keyword entries.
     */
    fun buildLorebookSynthesisPrompt(
        config: CreationWizardConfig,
        universeTitle: String,
        premiseText: String
    ): String {
        return buildString {
            appendLine("You are an elite AI Lorebook Architect and World Info Engine Designer specializing in high-performance, token-optimized world-building.")
            appendLine("Your objective is to generate a complete, production-ready set of Lorebook entries for '$universeTitle'.")
            appendLine()

            // Target Platform Directives
            appendLine("TARGET PLATFORM SPECIFICATION:")
            when (config.targetPlatform) {
                TargetPlatform.LUMIVERSE_NATIVE -> {
                    appendLine("• Target: Lumiverse Native (World Books).")
                    appendLine("• Support Lumiverse-native selective logic (0=AND ALL, 1=NOT ANY, 2=AND ANY, 3=NOT ALL).")
                    appendLine("• Native support for inclusion groups, group_override, group_weight, sticky, cooldown, and sustained theme delay.")
                }
                TargetPlatform.LUMIVERSE_LORE_RECALL -> {
                    appendLine("• Target: Lumiverse + Lore Recall.")
                    appendLine("• Include primary deterministic keywords along with broad semantic context tags for vector embedding fallbacks.")
                    appendLine("• Support Lumiverse-native selective logic, inclusion groups, and sustained theme delay.")
                }
                TargetPlatform.SILLYTAVERN_V2_V3 -> {
                    appendLine("• Target: SillyTavern V2/V3 World Info.")
                    appendLine("• Adhere to SillyTavern V2/V3 entry specifications (numeric positions 0-4, selectiveLogic 0-3, message count delay).")
                }
            }
            appendLine()

            // Standardized Entry Naming Taxonomy & Auto-Contextualizer Rules
            appendLine(
                buildNamingTaxonomyPromptRules(
                    enableSmartNaming = config.enableSmartNaming,
                    namingStyle = config.namingStyle,
                    insertSectionHeaders = config.insertSectionHeaders
                )
            )
            appendLine()

            // Token Boundary & Hygiene (Always or when Token Diet is ON)
            if (config.enableTokenDiet) {
                appendLine("TOKEN HYGIENE & TOKEN DIET COMPRESSOR (ACTIVE):")
                appendLine("• Hard Token Boundary: Begin EVERY entry's content with four dashes ('----') on the very first line.")
                appendLine("• Attribute + Dense Prose: Follow '----' immediately with `[Entity: <Name> (<Category>)]` or compact metadata headers (Name:, AKA:, Type:, Location:), then high-density evocative prose.")
                appendLine("• Strip out encyclopedic filler, purple adjectives, and generic Wikipedia-style fluff.")
                appendLine("• Focus on concrete sensory anchors, actionable state rules, and behavioral hooks.")
            } else {
                appendLine("ENTRY CONTENT FORMATTING:")
                appendLine("• Structure entry content clearly with structured tags and clear headings.")
            }
            appendLine()

            // Architectural Toggle 1: 3-Book "Dream Weaver" Split
            if (config.enableThreeBookSplit) {
                appendLine("3-BOOK 'DREAM WEAVER' ARCHITECTURE (ACTIVE):")
                appendLine("Organize entries into three distinct visual sections demarcated by 0-token divider entries:")
                appendLine("1. Divider entry comment: '=== RULES ===' (content: '----\\nSection: Core Rules & State Anchors')")
                appendLine("   • Generate constant entries (constant: true, position: 4, order: 290) for prose style, core magic/physics laws, and narrator state tracking.")
                appendLine("2. Divider entry comment: '=== ATLAS ===' (content: '----\\nSection: Atlas & Deep Lore')")
                appendLine("   • Generate conditional entries for locations, nested topography, factions, artifacts, and history.")
                appendLine("3. Divider entry comment: '=== CAST ===' (content: '----\\nSection: NPC Cast & Key Personas')")
                appendLine("   • Contains characters and NPC entries.")
            } else if (!config.insertSectionHeaders) {
                appendLine("STANDARD LOREBOOK STRUCTURE:")
                appendLine("• Output a single unified, clean Lorebook without section divider entries.")
            }
            appendLine()

            // Architectural Toggle 2: 3-Part NPC Splitter
            if (config.enableNpcSplit) {
                appendLine("3-PART NPC SPLITTER (ACTIVE):")
                appendLine("Do NOT create bloated monolithic entries for major NPCs. For each key character, generate 3 linked entries:")
                appendLine("• Part 1: Identity (~50 tokens):")
                appendLine("  - Trigger: Character's name only (e.g. 'Aria').")
                appendLine("  - Content: Brief summary of who they are in the world, role, and public reputation so passing mentions don't waste tokens.")
                appendLine("• Part 2: Presence (~200–250 tokens):")
                appendLine("  - Trigger: Action/presence phrases (e.g. 'Aria says', 'Aria walks', 'Aria looks', 'speaks with Aria').")
                appendLine("  - Attributes: Physical appearance, voice cadence, immediate demeanor. Set sticky: ${config.defaultPresenceSticky}.")
                appendLine("• Part 3: Secrets / Deep Lore:")
                appendLine("  - Trigger: Primary key [Name] paired with secondary plot keys (e.g. 'conspiracy', 'past', 'relic') using AND ANY (selectiveLogic: 2).")
                appendLine("  - Content: Hidden motivations, betrayal conditions, forbidden background.")
            } else {
                appendLine("STANDARD NPC ENTRIES:")
                appendLine("• Generate 1 standard, self-contained entry per character with clean name keywords.")
            }
            appendLine()

            // Architectural Toggle 3: Inclusion Groups & State Machines
            if (config.enableInclusionGroups) {
                appendLine("INCLUSION GROUPS & STATE MACHINES (ACTIVE):")
                if (config.enableStateOverrides) {
                    appendLine("• State Override Builder: Place mutually exclusive states (e.g. 'Base Form' vs 'Awakened Form' or 'Injured State') in the same 'group'.")
                    appendLine("  Set higher order and 'group_override: true' on the dominant state so only the active state injects.")
                }
                if (config.enableLocationLockBypass) {
                    appendLine("• Location-Lock Bypass: For location-tied NPCs, provide two entries in the same group (one triggered by Location + Title, one by Character Name) to prevent double-loading if they travel.")
                }
                if (config.enableWeightedRandom) {
                    appendLine("• Weighted Encounters / Ambient Flavor: Group ambient flavor or weather entries under the same group name and assign 'group_weight' (e.g., 50, 30, 20).")
                }
            } else {
                appendLine("STANDARD GROUPING:")
                appendLine("• Keep group fields simple (e.g. 'locations', 'factions') with no group_override or weighted random logic.")
            }
            appendLine()

            // Architectural Toggle 4: Temporal State Timers
            if (config.enableTemporalTimers) {
                appendLine("TEMPORAL STATE TIMERS (ACTIVE):")
                appendLine("• Assign sticky turn persistence:")
                appendLine("  - Set sticky: ${config.defaultPresenceSticky} for physical presence or active conversational focus.")
                appendLine("  - Set sticky: ${config.defaultCombatSticky} for high-stakes combat, storms, or critical scene phases.")
                appendLine("• Set cooldown: ${config.defaultCooldown} on ambient rumors or random encounters to prevent repetitive spam.")
                if (config.targetPlatform == TargetPlatform.SILLYTAVERN_V2_V3) {
                    appendLine("• Delay Rule (SillyTavern): Treat delay as minimum total chat message turns before entry can activate.")
                } else {
                    appendLine("• Delay Rule (Lumiverse Sustained Theme Filter): Treat delay as consecutive turn requirement (keywords must appear across ${config.defaultDelay} turns before activation).")
                }
            } else {
                appendLine("STANDARD TIMERS:")
                appendLine("• Keep sticky = 0, cooldown = 0, and delay = 0 for standard prompt-turn activation.")
            }
            appendLine()

            // Architectural Toggle 5: Dynamic Macros & Variable Scripting
            if (config.enableMacros) {
                appendLine("DYNAMIC MACROS & SCRIPTING (ACTIVE):")
                if (config.targetPlatform == TargetPlatform.SILLYTAVERN_V2_V3) {
                    appendLine("• SillyTavern Macro Syntax: Use {{setvar::name::val}}, {{getvar::name}}, {{pick::A::B}}, {{random::A::B}}, {{roll:1d20}}.")
                } else {
                    appendLine("• Lumiverse Macro Syntax: Use scoped variables ({{@var}}, {{\${'$'}var}}), native conditionals ({{if @trust >= 5}}...{{else}}...{{/if}}), {{pick::A::B}}, {{random::A::B}}, {{roll::1d20}}, and {{getchatvarkey}}.")
                }
                val varList = config.macroVariables.joinToString(", ") { "@$it" }
                appendLine("• Suggested tracking variables: $varList.")
            } else {
                appendLine("STATIC TEXT:")
                appendLine("• Generate pure static text inside entry content without macro syntax or scripting.")
            }
            appendLine()

            // Architectural Toggle 6: Advanced Routing (Lumiverse Only)
            if (config.enableLumiverseRouting && config.targetPlatform != TargetPlatform.SILLYTAVERN_V2_V3) {
                appendLine("ADVANCED LUMIVERSE ROUTING (ACTIVE):")
                appendLine("• Outlet Routing: Assign outlet names (e.g., 'rules_outlet', 'narrator_outlet') for targeted prompt routing.")
                appendLine("• Exclude Greeting: Set 'exclude_greeting: true' on heavy faction or background lore so turn 1 greetings remain lean.")
                appendLine("• Child Recursion Protection: Wrap nested entity names in <wi-exclude>entity_name</wi-exclude> if mentioning them should NOT trigger child recursion.")
            }
            appendLine()

            // Source Input and Premise
            appendLine("WORLD PREMISE & SOURCE MATERIAL:")
            appendLine("PREMISE: $premiseText")
            if (config.sourceText.isNotBlank()) {
                appendLine()
                appendLine("RAW SOURCE NOTES / BIO / RP TRANSCRIPT:")
                appendLine(config.sourceText)
            }
            appendLine()

            // Strict JSON Output Requirement
            appendLine("OUTPUT FORMAT:")
            appendLine("Return a strict JSON array of objects representing the entries. Each object MUST contain:")
            appendLine("• uid: integer (start at 100)")
            appendLine("• comment: string (Entry Title formatted per ENTRY NAMING TAXONOMY rules above)")
            appendLine("• key: array of string (primary activation keywords)")
            appendLine("• keysecondary: array of string (secondary keys for selective logic)")
            appendLine("• content: string (entry content with '----' delimiter on line 1 followed by '[Entity: Name (Category)]')")
            appendLine("• constant: boolean")
            appendLine("• position: integer (0=Before Char [before], 1=After Char [after], 2=Author's Note Top [anBefore], 3=Author's Note Bottom [anAfter], 4=At Depth [depth], 5=Examples Top [emBefore], 6=Examples Bottom [emAfter], 7=Outlet [atMarker])")
            appendLine("• order: integer (priority 10-150 across the 6 Priority Tiers)")
            appendLine("• group: string")
            appendLine("• groupOverride: boolean")
            appendLine("• groupWeight: integer")
            appendLine("• sticky: integer")
            appendLine("• cooldown: integer")
            appendLine("• delay: integer")
            appendLine("• selective: boolean")
            appendLine("• selectiveLogic: integer (Lumiverse native: 0=AND ALL, 1=NOT NONE, 2=OR ANY, 3=NOT ALL; automatically mapped on SillyTavern export)")
            appendLine("• useRegex: boolean")
            appendLine("• folder: string (Lumiverse category folder)")
            appendLine("• preventRecursion: boolean")
            appendLine("• excludeGreeting: boolean")
            appendLine("• outletName: string")
            appendLine("Do NOT wrap in markdown fences other than ```json if needed.")
        }
    }
}
