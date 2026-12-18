package dev.tripmory.ui.theme

import androidx.compose.ui.graphics.Color

// iOS-inspired neutral palette with system blue as the single accent.
// Only generic color values are used here; no Apple fonts, logos or assets.

// Accent
val IosBlue = Color(0xFF007AFF)
val IosBlueDark = Color(0xFF0A84FF)

// Light surfaces
val IosBackground = Color(0xFFFFFFFF)
val IosSurface = Color(0xFFFFFFFF)
val IosSecondaryBackground = Color(0xFFF2F2F7)
val IosTertiaryBackground = Color(0xFFF7F7FA)

// Light labels
val IosLabel = Color(0xFF000000)
val IosSecondaryLabel = Color(0xFF6C6C70)
val IosTertiaryLabel = Color(0xFFAEAEB2)

// Light separators
val IosSeparator = Color(0xFFE5E5EA)
val IosOpaqueSeparator = Color(0xFFC6C6C8)

// Dark surfaces
val IosBackgroundDark = Color(0xFF000000)
val IosSurfaceDark = Color(0xFF1C1C1E)
val IosSecondaryBackgroundDark = Color(0xFF2C2C2E)
val IosTertiaryBackgroundDark = Color(0xFF3A3A3C)

// Dark labels
val IosLabelDark = Color(0xFFFFFFFF)
val IosSecondaryLabelDark = Color(0xFFAEAEB2)

// Dark separators
val IosSeparatorDark = Color(0xFF38383A)

// Status colors
val IosRed = Color(0xFFFF3B30)
val IosRedDark = Color(0xFFFF453A)

// Liquid Glass tokens. Generic translucent greys/whites and soft ambient tints;
// no textures, fonts or assets from other platforms are bundled.

// Translucent card fills (top -> bottom gradient).
val GlassCardFillTopLight = Color(0xBFFFFFFF)
val GlassCardFillBottomLight = Color(0x8CFFFFFF)
val GlassCardFillTopDark = Color(0xCC1C1C1E)
val GlassCardFillBottomDark = Color(0x991C1C1E)

// Lighter inset panels (day summary, inline hints).
val GlassPanelFillLight = Color(0x8CFFFFFF)
val GlassPanelFillDark = Color(0x801C1C1E)

// Specular edge highlight for cards.
val GlassBorderTopLight = Color(0xD9FFFFFF)
val GlassBorderBottomLight = Color(0x40FFFFFF)
val GlassBorderTopDark = Color(0x40FFFFFF)
val GlassBorderBottomDark = Color(0x0FFFFFFF)

// Pills / chips.
val GlassPillFillLight = Color(0x99FFFFFF)
val GlassPillFillDark = Color(0x33FFFFFF)
val GlassPillBorderLight = Color(0x99FFFFFF)
val GlassPillBorderDark = Color(0x29FFFFFF)

// Floating bar haze tint + old-Android fallback scrim.
val GlassBarTintLight = Color(0x8CFFFFFF)
val GlassBarTintDark = Color(0x8C0D0D0F)
val GlassBarFallbackLight = Color(0xDBFFFFFF)
val GlassBarFallbackDark = Color(0xDB151517)

// Soft shadows used to float glass surfaces over the page.
val GlassShadowLight = Color(0x1F0B1B33)
val GlassShadowDark = Color(0x66000000)

// Ambient backdrop tints (soft aurora behind the glass).
val GlassAmbientBlue = Color(0xFFB7D6FF)
val GlassAmbientLavender = Color(0xFFE4D4FF)
val GlassAmbientMint = Color(0xFFBFF2E6)
val GlassAmbientPeach = Color(0xFFFFE2CF)
val GlassAmbientBlueDark = Color(0xFF1B4B8F)
val GlassAmbientVioletDark = Color(0xFF3B2A78)
val GlassAmbientTealDark = Color(0xFF0F4A47)
