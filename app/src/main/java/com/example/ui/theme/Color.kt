package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ============================================================================
// LoreMaster Flex — Tactile Instrument UI Color System
// Strictly aligned with LoreMaster_Approved_Interactive_Prototype.html
// and LoreMaster_Design_System_and_UX_Spec.md
// ============================================================================

@Immutable
data class InstrumentColorPalette(
    val isDark: Boolean,
    // App Shell & Surfaces
    val bgCanvas: Color,
    val bgShell: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val topHighlight: Color,

    // Warm Porcelain Reading & Manuscript Surfaces
    val paperSurface: Color,
    val paperElevated: Color,
    val paperMuted: Color,
    val paperBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,

    // Shell Typography Hierarchy
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,

    // Instrument Accents
    val accentCopper: Color,
    val accentCopperStrong: Color,
    val accentCopperSoft: Color,
    val accentSage: Color,
    val accentSageSoft: Color,
    val accentBrass: Color,
    val accentBrassSoft: Color,

    // Semantic Status
    val semanticSuccess: Color,
    val semanticWarning: Color,
    val semanticDanger: Color,
    val semanticDangerSoft: Color,
    val semanticInfo: Color
) {
    // Convenient aliases matching CSS variable names in LoreMaster_Approved_Interactive_Prototype.html
    val bgPrimary: Color get() = bgCanvas
    val bgSecondary: Color get() = bgShell
    val bgElevated: Color get() = surface1
    val bgPressed: Color get() = surface3
    val borderStroke: Color get() = borderSubtle
    val borderFocus: Color get() = borderStrong
    val paperSheet: Color get() = paperSurface
    val paperInk: Color get() = inkPrimary
    val paperSub: Color get() = inkSecondary
    val paperRule: Color get() = paperBorder
    val copperPrimary: Color get() = accentCopper
    val copperDeep: Color get() = accentCopperStrong
    val copperSoft: Color get() = accentCopperSoft
    val eucalyptusReady: Color get() = accentSage
    val eucalyptusNote: Color get() = accentSage
    val eucalyptusSoft: Color get() = accentSageSoft
    val brassConstant: Color get() = accentBrass
    val amberWarn: Color get() = semanticWarning
    val warningText: Color get() = semanticWarning
    val warningSoft: Color get() = accentBrassSoft
    val crimsonAlert: Color get() = semanticDanger
    val dangerText: Color get() = semanticDanger
    val dangerSoft: Color get() = semanticDangerSoft
    val bgSurface: Color get() = surface1
    val bgWell: Color get() = surface2
    val borderHairline: Color get() = borderSubtle
    val porcelainSurface: Color get() = paperSurface
    val porcelainBorder: Color get() = paperBorder
    val porcelainInk: Color get() = inkPrimary
    val porcelainInkMuted: Color get() = inkMuted
}

/**
 * Primary Theme: Dark Mode ("Smoked Indigo & Porcelain")
 * Exact tokens from LoreMaster_Approved_Interactive_Prototype.html (:root)
 */
val DarkInstrumentPalette = InstrumentColorPalette(
    isDark = true,
    bgCanvas = Color(0xFF171B25),          // --base: #171B25
    bgShell = Color(0xFF171B25),           // --base: #171B25 (header & rail match base)
    surface1 = Color(0xFF212733),          // --surface: #212733
    surface2 = Color(0xFF2A3040),          // --elev: #2A3040
    surface3 = Color(0xFF34394A),          // --elev2: #34394A
    borderSubtle = Color(0xFF424758),      // --line: #424758
    borderStrong = Color(0xFF4E5569),      // Strong structural line
    topHighlight = Color(0x0FFFFFFF),      // 1dp top inner specular highlight

    paperSurface = Color(0xFFF2ECE0),      // --paper: #F2ECE0
    paperElevated = Color(0xFFFAF6EE),     // Active Input / Sheet Card
    paperMuted = Color(0xFFDCD8CE),        // .specimen-top: #DCD8CE
    paperBorder = Color(0xFFD9D7CE),       // .specimen-meta border: #D9D7CE
    inkPrimary = Color(0xFF222931),        // --papertext: #222931
    inkSecondary = Color(0xFF4F5559),      // .specimen-copy p: #4F5559
    inkMuted = Color(0xFF667070),          // .specimen-actions: #667070

    textPrimary = Color(0xFFF2EEE7),       // --text: #F2EEE7
    textSecondary = Color(0xFFB6BDC5),     // --sub: #B6BDC5
    textMuted = Color(0xFF8794A0),         // --dim: #8794A0

    accentCopper = Color(0xFFEE9578),      // --copper: #EE9578
    accentCopperStrong = Color(0xFFDA6A4C),// --copper-strong: #DA6A4C
    accentCopperSoft = Color(0xFF463137),  // --copper-mist: #463137
    accentSage = Color(0xFFB6CEBC),        // --mint: #B6CEBC
    accentSageSoft = Color(0xFF2C4742),    // --mint-deep: #2C4742
    accentBrass = Color(0xFFE0B46A),       // Warm Brass
    accentBrassSoft = Color(0xFF3E352B),   // Warm Brass Mist

    semanticSuccess = Color(0xFFB6CEBC),   // Mint positive
    semanticWarning = Color(0xFFE0B46A),   // Ochre Amber
    semanticDanger = Color(0xFFFFA49E),    // --error: #FFA49E
    semanticDangerSoft = Color(0xFF462C30),// Soft danger fill
    semanticInfo = Color(0xFFB5C0EC)       // --blue: #B5C0EC
)

/**
 * Secondary Theme: Light Mode ("Warm Archive Studio")
 * Exact tokens from LoreMaster_Approved_Interactive_Prototype.html ([data-theme="light"])
 */
val LightInstrumentPalette = InstrumentColorPalette(
    isDark = false,
    bgCanvas = Color(0xFFE9E7E1),          // --base: #E9E7E1
    bgShell = Color(0xFFE9E7E1),           // --base: #E9E7E1
    surface1 = Color(0xFFF8F5EF),          // --surface: #F8F5EF
    surface2 = Color(0xFFE4E4DD),          // --elev: #E4E4DD
    surface3 = Color(0xFFD9DAD4),          // --elev2: #D9DAD4
    borderSubtle = Color(0xFFC9CCC6),      // --line: #C9CCC6
    borderStrong = Color(0xFFB8BBB4),      // Strong structural line
    topHighlight = Color(0x66FFFFFF),      // Crisp top edge highlight

    paperSurface = Color(0xFFFDFBF6),      // --paper: #FDFBF6
    paperElevated = Color(0xFFFFFFFF),     // Pure Elevated Sheet
    paperMuted = Color(0xFFECE8DF),        // Muted Paper Well
    paperBorder = Color(0xFFD6D1C8),       // Archival Hairline Border
    inkPrimary = Color(0xFF242D35),        // --papertext: #242D35
    inkSecondary = Color(0xFF4F5559),      // Secondary Editorial Copy
    inkMuted = Color(0xFF667070),          // Captions, Line Numbers, Hints

    textPrimary = Color(0xFF26303C),       // --text: #26303C
    textSecondary = Color(0xFF505C66),     // --sub: #505C66
    textMuted = Color(0xFF68747B),         // --dim: #68747B

    accentCopper = Color(0xFFAA4933),      // --copper: #AA4933
    accentCopperStrong = Color(0xFF9B3F2F),// --copper-strong: #9B3F2F
    accentCopperSoft = Color(0xFFF5DDD2),  // --copper-mist: #F5DDD2
    accentSage = Color(0xFF426B60),        // --mint: #426B60
    accentSageSoft = Color(0xFFD4E0D5),    // --mint-deep: #D4E0D5
    accentBrass = Color(0xFF946619),       // Deep Antique Brass
    accentBrassSoft = Color(0xFFF0E4CE),   // Soft Brass Mist

    semanticSuccess = Color(0xFF426B60),
    semanticWarning = Color(0xFF9A6712),
    semanticDanger = Color(0xFFB63C37),    // --error: #B63C37
    semanticDangerSoft = Color(0xFFF7D9D7),
    semanticInfo = Color(0xFF485D98)       // --blue: #485D98
)

val LocalInstrumentColors = staticCompositionLocalOf { DarkInstrumentPalette }

// ============================================================================
// Backward-Compatible Token Aliases
// ============================================================================
val ObsidianAbyss = Color(0xFF12161E)
val ObsidianCanvas = DarkInstrumentPalette.bgCanvas
val ObsidianSurface = DarkInstrumentPalette.bgShell
val ObsidianCard = DarkInstrumentPalette.surface1
val ObsidianElevated = DarkInstrumentPalette.surface2
val ObsidianGlass = DarkInstrumentPalette.surface3
val ObsidianBorder = DarkInstrumentPalette.borderSubtle
val ObsidianBorderHighlight = DarkInstrumentPalette.borderStrong

val IrisPrimary = DarkInstrumentPalette.accentCopper
val IrisLight = Color(0xFFF4B09A)
val IrisGlow = DarkInstrumentPalette.accentCopperStrong
val ArcaneViolet = DarkInstrumentPalette.accentSage
val LuminaCyan = DarkInstrumentPalette.accentSage
val LuminaGold = DarkInstrumentPalette.accentBrass

val TextPrimary = DarkInstrumentPalette.textPrimary
val TextSecondary = DarkInstrumentPalette.textSecondary
val TextMuted = DarkInstrumentPalette.textMuted
val TextSubtle = Color(0xFF686D7A)

val EmeraldSuccess = DarkInstrumentPalette.semanticSuccess
val AmberWarning = DarkInstrumentPalette.semanticWarning
val RoseError = DarkInstrumentPalette.semanticDanger
val SkyInfo = DarkInstrumentPalette.semanticInfo

// Entity & Entry Template Accents (Tactile Instrument Palette)
val ColorWorldRule = Color(0xFFE0B46A)      // Warm Brass
val ColorCharacter = Color(0xFFEE9578)      // Oxidized Signal Copper
val ColorLocation = Color(0xFFB6CEBC)       // Muted Eucalyptus
val ColorFaction = Color(0xFFDF6C62)        // Crimson Rust
val ColorItem = Color(0xFFB5C0EC)           // Slate Blue
val ColorSceneEvent = Color(0xFFD99B82)     // Warm Terracotta
val ColorDialogue = Color(0xFF8FB8C9)       // Patina Blue
val ColorDynamicTrigger = Color(0xFFC9A66B) // Antique Brass
val ColorConcept = Color(0xFF9EC4B0)        // Soft Sage
