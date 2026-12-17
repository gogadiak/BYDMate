package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color

/*
 * Four more dark Graphite schemes chosen by the owner: Mocha (warm coffee), Hub (in the spirit of
 * GitHub Dark), One (in the spirit of Atom One Dark) and Code (in the spirit of VS Code Dark
 * Modern). Same 33 tokens as the mockup palettes; the data colours keep their meaning:
 * electric = battery and kWh, fuel = petrol and the engine, cold/heat = temperatures only.
 */

val GrMocha = GrPalette(
    bg = Color(0xFF1E1A16), bgGlow = Color(0xFF262019),
    cardTop = Color(0xFF2A241F), cardBottom = Color(0xFF241F1A),
    cardEdge = Color(0x0FFFF0DC), cardEdgeTop = Color(0x1AFFF0DC),
    cardInnerGlow = Color(0x00000000), cardOuterGlow = Color(0x8C000000),
    divider = Color(0x14F2E9DC), track = Color(0x1AF2E9DC),
    chip = Color(0xFF2A241F), chipEdge = Color(0x14F2E9DC),
    inset = Color(0xFF1A1612), insetEdge = Color(0x99000000),
    tabActive = Color(0xFF3A3129), tabActiveEdge = Color(0x1AF2E9DC),
    textPrimary = Color(0xFFF2E9DC), textSecondary = Color(0xFFB8AA96), textTertiary = Color(0xFF7E7262),
    electric = Color(0xFF7BC47F), fuel = Color(0xFFE0A458), fuelDeep = Color(0xFFC98A3C),
    heat = Color(0xFFE07A5F), cold = Color(0xFF8FB3D9), coldDeep = Color(0xFF5F86B0),
    progressStart = Color(0xFFB8AA96), progressEnd = Color(0xFFF2E9DC),
    playTop = Color(0xFFF6EEE2), playBottom = Color(0xFFD9CBB6),
    photoTint = Color(0xFFE8D7C0), photoShade = Color(0xB81E1A16), photoShadeBottom = Color(0xE01E1A16),
    spotify = Color(0xFF1ED760),
    look = PhotoLook(0.85f, 0.95f, 1.04f), edgeStyle = false, dimOpacity = 0.70f,
)

val GrHub = GrPalette(
    bg = Color(0xFF0D1117), bgGlow = Color(0xFF111723),
    cardTop = Color(0xFF161B22), cardBottom = Color(0xFF12171E),
    cardEdge = Color(0xFF30363D), cardEdgeTop = Color(0x1AFFFFFF),
    cardInnerGlow = Color(0x00000000), cardOuterGlow = Color(0xB3000000),
    divider = Color(0xFF21262D), track = Color(0xFF21262D),
    chip = Color(0xFF161B22), chipEdge = Color(0xFF30363D),
    inset = Color(0xFF0D1117), insetEdge = Color(0xFF30363D),
    tabActive = Color(0xFF21262D), tabActiveEdge = Color(0xFF3D444D),
    textPrimary = Color(0xFFE6EDF3), textSecondary = Color(0xFF8D96A0), textTertiary = Color(0xFF6E7681),
    electric = Color(0xFF3FB950), fuel = Color(0xFFD29922), fuelDeep = Color(0xFFBB8009),
    heat = Color(0xFFF85149), cold = Color(0xFF58A6FF), coldDeep = Color(0xFF1F6FEB),
    progressStart = Color(0xFF1F6FEB), progressEnd = Color(0xFF58A6FF),
    playTop = Color(0xFFF0F6FC), playBottom = Color(0xFFC9D1D9),
    photoTint = Color(0xFFB8C7DB), photoShade = Color(0xA80D1117), photoShadeBottom = Color(0xE60D1117),
    spotify = Color(0xFF1ED760),
    look = PhotoLook(0.8f, 0.85f, 1.06f), edgeStyle = false, dimOpacity = 0.70f,
)

val GrOne = GrPalette(
    bg = Color(0xFF21252B), bgGlow = Color(0xFF262A31),
    cardTop = Color(0xFF282C34), cardBottom = Color(0xFF24282F),
    cardEdge = Color(0x0FFFFFFF), cardEdgeTop = Color(0x14FFFFFF),
    cardInnerGlow = Color(0x00000000), cardOuterGlow = Color(0x8C000000),
    divider = Color(0x14ABB2BF), track = Color(0x1FABB2BF),
    chip = Color(0xFF2C313A), chipEdge = Color(0x14ABB2BF),
    inset = Color(0xFF1E2227), insetEdge = Color(0x80000000),
    tabActive = Color(0xFF3A3F4B), tabActiveEdge = Color(0x33C678DD),
    textPrimary = Color(0xFFE6E9EF), textSecondary = Color(0xFFABB2BF), textTertiary = Color(0xFF5C6370),
    electric = Color(0xFF98C379), fuel = Color(0xFFE5C07B), fuelDeep = Color(0xFFD19A66),
    heat = Color(0xFFE06C75), cold = Color(0xFF61AFEF), coldDeep = Color(0xFF528BFF),
    progressStart = Color(0xFFC678DD), progressEnd = Color(0xFF61AFEF),
    playTop = Color(0xFFE6E9EF), playBottom = Color(0xFFABB2BF),
    photoTint = Color(0xFFC9CEDA), photoShade = Color(0xB821252B), photoShadeBottom = Color(0xE021252B),
    spotify = Color(0xFF1ED760),
    look = PhotoLook(0.85f, 0.9f, 1.05f), edgeStyle = false, dimOpacity = 0.70f,
)

val GrCode = GrPalette(
    bg = Color(0xFF181818), bgGlow = Color(0xFF1F1F1F),
    cardTop = Color(0xFF252526), cardBottom = Color(0xFF202021),
    cardEdge = Color(0xFF2B2B2B), cardEdgeTop = Color(0x12FFFFFF),
    cardInnerGlow = Color(0x00000000), cardOuterGlow = Color(0x99000000),
    divider = Color(0xFF2B2B2B), track = Color(0xFF333333),
    chip = Color(0xFF252526), chipEdge = Color(0xFF2B2B2B),
    inset = Color(0xFF1F1F1F), insetEdge = Color(0xFF2B2B2B),
    tabActive = Color(0xFF37373D), tabActiveEdge = Color(0xFF0078D4),
    textPrimary = Color(0xFFCCCCCC), textSecondary = Color(0xFF9D9D9D), textTertiary = Color(0xFF6E7681),
    electric = Color(0xFF4EC9B0), fuel = Color(0xFFDCDCAA), fuelDeep = Color(0xFFCE9178),
    heat = Color(0xFFF14C4C), cold = Color(0xFF4FC1FF), coldDeep = Color(0xFF0078D4),
    progressStart = Color(0xFF0078D4), progressEnd = Color(0xFF4FC1FF),
    playTop = Color(0xFFE8E8E8), playBottom = Color(0xFFBDBDBD),
    photoTint = Color(0xFFC8CCD2), photoShade = Color(0xB8181818), photoShadeBottom = Color(0xE0181818),
    spotify = Color(0xFF1ED760),
    look = PhotoLook(0.82f, 0.9f, 1.06f), edgeStyle = false, dimOpacity = 0.70f,
)

/**
 * DiLink: the head unit's own UI5 dark theme (BYD DiLink 5.0, `byd_widget_color_base_color1..9`,
 * accent #45A2FF, new-energy teal and amber; ~/dev/bydmate_designkit/PALETTE.md).
 */
val GrDiLink = GrPalette(
    bg = Color(0xFF0F1117), bgGlow = Color(0xFF151A24),
    cardTop = Color(0xFF20242E), cardBottom = Color(0xFF1B1F28),
    cardEdge = Color(0x992F3543), cardEdgeTop = Color(0x1AEEF5FF),
    cardInnerGlow = Color(0x00000000), cardOuterGlow = Color(0xB3000000),
    divider = Color(0xCC2F3543), track = Color(0xFF2F3543),
    chip = Color(0xFF252A34), chipEdge = Color(0x14EEF5FF),
    inset = Color(0xFF171A22), insetEdge = Color(0x99000000),
    tabActive = Color(0xFF2F3543), tabActiveEdge = Color(0x3345A2FF),
    textPrimary = Color(0xFFEEF5FF), textSecondary = Color(0xFFB3BCCB), textTertiary = Color(0xFF717D90),
    electric = Color(0xFF00C9A7), fuel = Color(0xFFFFB16A), fuelDeep = Color(0xFFDA7D3A),
    heat = Color(0xFFFF4D66), cold = Color(0xFF45A2FF), coldDeep = Color(0xFF2270BE),
    progressStart = Color(0xFF2270BE), progressEnd = Color(0xFF45A2FF),
    playTop = Color(0xFFEEF5FF), playBottom = Color(0xFFB3BCCB),
    photoTint = Color(0xFFDDE6F5), photoShade = Color(0xB80F1117), photoShadeBottom = Color(0xE00F1117),
    spotify = Color(0xFF1ED760),
    look = PhotoLook(0.85f, 0.95f, 1.04f), edgeStyle = false, dimOpacity = 0.70f,
    accent = Color(0xFF45A2FF),
)

/**
 * DIAK (owner, 2026-12-14): the brand's dark background, near-black with grey contour lines (the lines
 * are the «Топография» material, chosen with this scheme). Neutral greys, sand #EFE9DC text and the
 * brand's orange #E2611B as the accent and the petrol colour; battery green and temperatures as everywhere.
 */
val GrDiak = GrPalette(
    bg = Color(0xFF0F0F0F), // Фон экрана
    bgGlow = Color(0xFF0F0F0F),
    cardTop = Color(0xFF161616), // Карточка: почти чёрная, как фон брендбука
    cardBottom = Color(0xFF131313),
    cardEdge = Color(0x0AFFFFFF),
    cardEdgeTop = Color(0x14FFFFFF),
    cardInnerGlow = Color(0x00000000),
    cardOuterGlow = Color(0x8C000000),
    divider = Color(0x14FFFFFF),
    track = Color(0x16FFFFFF),
    chip = Color(0xFF171717),
    chipEdge = Color(0x10FFFFFF),
    inset = Color(0xFF121212),
    insetEdge = Color(0x99000000),
    tabActive = Color(0xFF262626),
    tabActiveEdge = Color(0x14FFFFFF),
    textPrimary = Color(0xFFEFE9DC), // sand
    textSecondary = Color(0xFFA6A39C),
    textTertiary = Color(0xFF6B6A66),
    electric = Color(0xFF5AD6A4),
    fuel = Color(0xFFE2611B), // orange бренда
    fuelDeep = Color(0xFFC4521A),
    heat = Color(0xFFF07A45),
    cold = Color(0xFF7AB2FF),
    coldDeep = Color(0xFF4F7FD6),
    progressStart = Color(0xFFC9C3B6),
    progressEnd = Color(0xFFEFE9DC),
    playTop = Color(0xFFF6F2EA),
    playBottom = Color(0xFFD9D2C3),
    photoTint = Color(0xFFEFE9DC),
    photoShade = Color(0xB80F0F0F),
    photoShadeBottom = Color(0xE00F0F0F),
    spotify = Color(0xFF1ED760),
    look = PhotoLook(0.9f, 1.0f, 1.03f),
    edgeStyle = false,
    dimOpacity = 0.70f,
    accent = Color(0xFFE2611B),
)

/**
 * Onyx (owner, 2026-12-16, after the Device Status+ app): a black screen, graphite cards with a
 * clear 1 px rim, white figures, quiet grey captions, and every header icon in a tile of its colour.
 */
val GrOnyx = GrPalette(
    bg = Color(0xFF000000), // Фон экрана: чёрный
    bgGlow = Color(0xFF070B14), // Едва заметное синее свечение
    cardTop = Color(0xFF171C25), // Карточка — верх
    cardBottom = Color(0xFF11151B), // Карточка — низ
    cardEdge = Color(0x40FFFFFF), // Чёткий контур 1 px
    cardEdgeTop = Color(0x1AFFFFFF),
    cardInnerGlow = Color(0x00000000),
    cardOuterGlow = Color(0x00000000),
    divider = Color(0x17FFFFFF),
    track = Color(0xFF2C3039), // Пустая часть шкал
    chip = Color(0xFF141920),
    chipEdge = Color(0x2EFFFFFF),
    inset = Color(0xFF0D1015),
    insetEdge = Color(0x99000000),
    tabActive = Color(0xFF1E2430),
    tabActiveEdge = Color(0x24FFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8E9198),
    textTertiary = Color(0xFF63666E),
    electric = Color(0xFF60BE61), // зелёный шкал
    fuel = Color(0xFFF09748), // оранжевый
    fuelDeep = Color(0xFFE07A2A),
    heat = Color(0xFFFF5A4E),
    cold = Color(0xFF3F8EF7), // синий
    coldDeep = Color(0xFF2A62C4),
    progressStart = Color(0xFF3F8EF7),
    progressEnd = Color(0xFF7DB3FF),
    playTop = Color(0xFFFFFFFF),
    playBottom = Color(0xFFD5D8DE),
    photoTint = Color(0xFFA7BDE0),
    photoShade = Color(0xA8000000),
    photoShadeBottom = Color(0xE6000000),
    spotify = Color(0xFF1ED760),
    look = PhotoLook(0.8f, 0.82f, 1.08f),
    edgeStyle = false,
    dimOpacity = 0.70f,
    accent = Color(0xFF4F85F5), // синий выбора и прогресса
    iconTiles = true,
)

/**
 * Suede (owner, 2026-12-17, from a photo of the Leopard 5's suede trim): the one light scheme. A warm grey screen in
 * the trim's mid tone (#979289), cards a step lighter, near-black figures and darker greys for captions; green, orange,
 * red and blue deepened to 4.5:1 on the cards (bolatbekb's light schemes, 5.0.1.5; LightSchemeContrastTest), the
 * thermometer's olive between green and orange (the coolant at 105–110 °C) with them. Edges: a light top rim and a
 * faint dark outline.
 */
val GrSuede = GrPalette(
    bg = Color(0xFF8F8A82), // Фон экрана: средний тон замши, чуть темнее
    bgGlow = Color(0xFF99948C),
    cardTop = Color(0xFFC0BBB3), // Карточка: светлый тон замши
    cardBottom = Color(0xFFB8B3AB),
    cardEdge = Color(0x1F000000),
    cardEdgeTop = Color(0x40FFFFFF),
    cardInnerGlow = Color(0x00000000),
    cardOuterGlow = Color(0x33000000),
    divider = Color(0x24000000),
    track = Color(0x2B000000), // Пустая часть шкал
    chip = Color(0xFFBAB5AD),
    chipEdge = Color(0x1F000000),
    inset = Color(0xFFB0ABA3),
    insetEdge = Color(0x26000000),
    tabActive = Color(0xFFCCC7BF),
    tabActiveEdge = Color(0x1F000000),
    textPrimary = Color(0xFF1C1A17), // почти чёрный
    textSecondary = Color(0xFF3F3B35),
    textTertiary = Color(0xFF615C55),
    electric = Color(0xFF114F30), // зелёный: 4.5:1 на карточке
    fuel = Color(0xFF733205),
    fuelDeep = Color(0xFF5E2904),
    heat = Color(0xFF80241C),
    cold = Color(0xFF144483),
    coldDeep = Color(0xFF0F3466),
    progressStart = Color(0xFF3F3B35),
    progressEnd = Color(0xFF1C1A17),
    playTop = Color(0xFF2E2B27), // Тёмная кнопка на светлом
    playBottom = Color(0xFF1C1A17),
    photoTint = Color(0xFFE9E3DA),
    photoShade = Color(0xA81C1A17),
    photoShadeBottom = Color(0xD91C1A17),
    spotify = Color(0xFF1DB954),
    look = PhotoLook(0.9f, 1.0f, 1.02f),
    edgeStyle = false,
    dimOpacity = 0.70f,
    onPhoto = Color(0xFFF1EEE8),
)
