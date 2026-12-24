package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Photo colour grading applied to the car photo. */
data class PhotoLook(val saturation: Float, val brightness: Float, val contrast: Float)

/** Home palette: 33 colours 1:1 from the owner's design (tools/graphite/design/CarPalettes.kt) plus variant fields. */
data class GrPalette(
    val bg: Color,
    val bgGlow: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardEdge: Color,
    val cardEdgeTop: Color,
    val cardInnerGlow: Color,
    val cardOuterGlow: Color,
    val divider: Color,
    val track: Color,
    val chip: Color,
    val chipEdge: Color,
    val inset: Color,
    val insetEdge: Color,
    val tabActive: Color,
    val tabActiveEdge: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val electric: Color,
    val fuel: Color,
    val fuelDeep: Color,
    val heat: Color,
    val cold: Color,
    val coldDeep: Color,
    val progressStart: Color,
    val progressEnd: Color,
    val playTop: Color,
    val playBottom: Color,
    val photoTint: Color,
    val photoShade: Color,
    val photoShadeBottom: Color,
    val spotify: Color,
    val look: PhotoLook,
    val edgeStyle: Boolean,
    // Прошлые столбики на 70 % (владелец, 2026-11-17: на 35–42 % в машине тускло).
    val dimOpacity: Float,
    /** Selection and progress colour (media progress, equalizer, active menu bar); null = [electric]. */
    val accent: Color? = null,
    /** Header icons sit in a rounded tile tinted by the icon's own colour (the Onyx scheme, 2026-12-16). */
    val iconTiles: Boolean = false,
    /** Scales drawn as rows of dots, as Device Status+ draws its battery; set from [GrScales], not by a scheme. */
    val dotMeters: Boolean = false,
    /** The «Расход» chart as lines with a fading fill instead of columns; set from [GrChart], not by a scheme. */
    val lineCharts: Boolean = false,
    /** The title over the shaded photo; null = as on a card. A light scheme sets it: its dark text vanishes on the photo. */
    val onPhoto: Color? = null,
)

/** A light scheme: dark figures on light cards (Suede). */
val GrPalette.isLight: Boolean get() = textPrimary.luminance() < 0.5f

/** What a coloured icon must reach against a light card (WCAG AA, graphics), as LightSchemeContrastTest asks. */
internal const val ICON_RATIO = 3f

/** An icon's own colour [c] on this scheme's cards: itself on a dark scheme, on a light one darkened until it reads. */
fun GrPalette.ink(c: Color): Color {
    if (!isLight) return c
    val ground = minOf(cardBottom.luminance(), chip.luminance()) + 0.05f
    return generateSequence(c) { lerp(it, Color.Black, 0.04f) }.first { ground / (it.luminance() + 0.05f) >= ICON_RATIO }
}

/** A card header's icon: its own colour ([GrTint]) as an ink of the scheme, the scheme's grey when it has none. */
internal fun GrPalette.headerTint(icon: Int): Color = GrTint.header(icon)?.let(::ink) ?: textTertiary

/** The title of the tab not chosen: between the captions' and the axes' grey, readable in the sun (owner, 2026-12-24). */
internal val GrPalette.tabIdle: Color get() = lerp(textTertiary, textSecondary, 0.5f)

/** The colour of selection and progress: the scheme's accent, else the electric colour. */
val GrPalette.highlight: Color get() = accent ?: electric

val GrSoft = GrPalette(

    bg = Color(0xFF121316), // Фон экрана
    bgGlow = Color(0xFF121316), // Центральное свечение фона (radial 1600×900, центр 50%/40%)
    cardTop = Color(0xFF1E2024), // Карточка — верх градиента
    cardBottom = Color(0xFF191B1E), // Карточка — низ градиента
    cardEdge = Color(0x06FFFFFF), // Контур карточки 1 px
    cardEdgeTop = Color(0x12FFFFFF), // Блик верхней кромки 1 px
    cardInnerGlow = Color(0x00000000), // Внутреннее свечение (blur 40)
    cardOuterGlow = Color(0x8C000000), // Внешняя тень/свечение
    divider = Color(0x12FFFFFF), // Разделители, сетка графика
    track = Color(0x14FFFFFF), // Пустая часть шкал/слайдеров
    chip = Color(0xFF1D1F23), // Фон плашек верхней строки
    chipEdge = Color(0x0FFFFFFF), // Контур плашек
    inset = Color(0xFF151619), // Утопленные блоки (громкость, табы, футер)
    insetEdge = Color(0x99000000), // Контур утопленных блоков
    tabActive = Color(0xFF2A2D32), // Активная вкладка / кнопка меню
    tabActiveEdge = Color(0x14FFFFFF), // Контур активной вкладки
    textPrimary = Color(0xFFF3F4F6), // Основной текст, цифры
    textSecondary = Color(0xFFA7ABB3), // Подписи
    textTertiary = Color(0xFF6D727B), // Второстепенное, оси
    electric = Color(0xFF5AD6A4), // Электро: батарея, кВт·ч, активная точка меню
    fuel = Color(0xFFF2B45C), // Бензин, ДВС
    fuelDeep = Color(0xFFE09A3C), // Конец градиента бензина
    heat = Color(0xFFF08A64), // Подогрев, тепло
    cold = Color(0xFF7AB2FF), // Холод, наружная температура
    coldDeep = Color(0xFF4F7FD6), // Начало шкалы холода
    progressStart = Color(0xFFC9CCD1), // Прогресс трека — начало
    progressEnd = Color(0xFFF3F4F6), // Прогресс трека — конец
    playTop = Color(0xFFF6F7F8), // Кнопка Play — верх
    playBottom = Color(0xFFD4D7DC), // Кнопка Play — низ
    photoTint = Color(0xFFECEEF2), // Фото: тонирование (multiply)
    photoShade = Color(0xB8121316), // Фото: затемнение сверху/виньетка
    photoShadeBottom = Color(0xE0121316), // Фото: затемнение снизу
    spotify = Color(0xFF1ED760), // Значок источника
    look = PhotoLook(0.9f, 1.0f, 1.03f),
    edgeStyle = false,
    dimOpacity = 0.70f,
)

/** Grey (owner's request, 2.0.3 candidate): Soft one step lighter, neutral graphite greys. */
val GrGrey = GrPalette(

    bg = Color(0xFF1B1C1F), // Фон экрана
    bgGlow = Color(0xFF1E1F22), // Центральное свечение фона (radial 1600×900, центр 50%/40%)
    cardTop = Color(0xFF2D2F33), // Карточка — верх градиента
    cardBottom = Color(0xFF26282B), // Карточка — низ градиента
    cardEdge = Color(0x0AFFFFFF), // Контур карточки 1 px
    cardEdgeTop = Color(0x18FFFFFF), // Блик верхней кромки 1 px
    cardInnerGlow = Color(0x00000000), // Внутреннее свечение (blur 40)
    cardOuterGlow = Color(0x8C000000), // Внешняя тень/свечение
    divider = Color(0x16FFFFFF), // Разделители, сетка графика
    track = Color(0x1AFFFFFF), // Пустая часть шкал/слайдеров
    chip = Color(0xFF2A2C30), // Фон плашек верхней строки
    chipEdge = Color(0x12FFFFFF), // Контур плашек
    inset = Color(0xFF222427), // Утопленные блоки (громкость, табы, футер)
    insetEdge = Color(0x99000000), // Контур утопленных блоков
    tabActive = Color(0xFF383B40), // Активная вкладка / кнопка меню
    tabActiveEdge = Color(0x18FFFFFF), // Контур активной вкладки
    textPrimary = Color(0xFFF5F6F7), // Основной текст, цифры
    textSecondary = Color(0xFFB1B5BB), // Подписи
    textTertiary = Color(0xFF7A7F87), // Второстепенное, оси
    electric = Color(0xFF5AD6A4), // Электро: батарея, кВт·ч, активная точка меню
    fuel = Color(0xFFF2B45C), // Бензин, ДВС
    fuelDeep = Color(0xFFE09A3C), // Конец градиента бензина
    heat = Color(0xFFF08A64), // Подогрев, тепло
    cold = Color(0xFF7AB2FF), // Холод, наружная температура
    coldDeep = Color(0xFF4F7FD6), // Начало шкалы холода
    progressStart = Color(0xFFC9CCD1), // Прогресс трека — начало
    progressEnd = Color(0xFFF3F4F6), // Прогресс трека — конец
    playTop = Color(0xFFF6F7F8), // Кнопка Play — верх
    playBottom = Color(0xFFD4D7DC), // Кнопка Play — низ
    photoTint = Color(0xFFECEEF2), // Фото: тонирование (multiply)
    photoShade = Color(0xB81B1C1F), // Фото: затемнение сверху/виньетка
    photoShadeBottom = Color(0xE01B1C1F), // Фото: затемнение снизу
    spotify = Color(0xFF1ED760), // Значок источника
    look = PhotoLook(0.9f, 1.0f, 1.03f),
    edgeStyle = false,
    dimOpacity = 0.70f,
)

/** Silver (owner's request, 2.0.3 candidate): light grey cards on a mid-grey ground, deeper accents for contrast. */
val GrSilver = GrPalette(

    bg = Color(0xFF2B2D31), // Фон экрана
    bgGlow = Color(0xFF303236), // Центральное свечение фона (radial 1600×900, центр 50%/40%)
    cardTop = Color(0xFF46494E), // Карточка — верх градиента
    cardBottom = Color(0xFF3D4044), // Карточка — низ градиента
    cardEdge = Color(0x10FFFFFF), // Контур карточки 1 px
    cardEdgeTop = Color(0x22FFFFFF), // Блик верхней кромки 1 px
    cardInnerGlow = Color(0x00000000), // Внутреннее свечение (blur 40)
    cardOuterGlow = Color(0x8C000000), // Внешняя тень/свечение
    divider = Color(0x1CFFFFFF), // Разделители, сетка графика
    track = Color(0x24FFFFFF), // Пустая часть шкал/слайдеров
    chip = Color(0xFF404348), // Фон плашек верхней строки
    chipEdge = Color(0x18FFFFFF), // Контур плашек
    inset = Color(0xFF383B3F), // Утопленные блоки (громкость, табы, футер)
    insetEdge = Color(0x99000000), // Контур утопленных блоков
    tabActive = Color(0xFF54575D), // Активная вкладка / кнопка меню
    tabActiveEdge = Color(0x20FFFFFF), // Контур активной вкладки
    textPrimary = Color(0xFFFFFFFF), // Основной текст, цифры
    textSecondary = Color(0xFFCDD1D6), // Подписи
    textTertiary = Color(0xFF969BA3), // Второстепенное, оси
    electric = Color(0xFF4CE0A0), // Электро: батарея, кВт·ч, активная точка меню
    fuel = Color(0xFFFFB44A), // Бензин, ДВС
    fuelDeep = Color(0xFFF09A30), // Конец градиента бензина
    heat = Color(0xFFFF8A60), // Подогрев, тепло
    cold = Color(0xFF86BCFF), // Холод, наружная температура
    coldDeep = Color(0xFF4F7FD6), // Начало шкалы холода
    progressStart = Color(0xFFC9CCD1), // Прогресс трека — начало
    progressEnd = Color(0xFFF3F4F6), // Прогресс трека — конец
    playTop = Color(0xFFF6F7F8), // Кнопка Play — верх
    playBottom = Color(0xFFD4D7DC), // Кнопка Play — низ
    photoTint = Color(0xFFECEEF2), // Фото: тонирование (multiply)
    photoShade = Color(0xB82B2D31), // Фото: затемнение сверху/виньетка
    photoShadeBottom = Color(0xE02B2D31), // Фото: затемнение снизу
    spotify = Color(0xFF1ED760), // Значок источника
    look = PhotoLook(0.9f, 1.0f, 1.03f),
    edgeStyle = false,
    dimOpacity = 0.70f,
)

val GrDark = GrPalette(

    bg = Color(0xFF03050A), // Фон экрана
    bgGlow = Color(0xFF08101C), // Центральное свечение фона (radial 1600×900, центр 50%/40%)
    cardTop = Color(0xFF0B1019), // Карточка — верх градиента
    cardBottom = Color(0xFF070A11), // Карточка — низ градиента
    cardEdge = Color(0x0F78A0DC), // Контур карточки 1 px
    cardEdgeTop = Color(0x1A96BEFF), // Блик верхней кромки 1 px
    cardInnerGlow = Color(0x00000000), // Внутреннее свечение (blur 40)
    cardOuterGlow = Color(0xCC000000), // Внешняя тень/свечение
    divider = Color(0x178CAAD2), // Разделители, сетка графика
    track = Color(0x1C8CAAD2), // Пустая часть шкал/слайдеров
    chip = Color(0xFF0A0F17), // Фон плашек верхней строки
    chipEdge = Color(0x0FFFFFFF), // Контур плашек
    inset = Color(0xFF05080D), // Утопленные блоки (громкость, табы, футер)
    insetEdge = Color(0x99000000), // Контур утопленных блоков
    tabActive = Color(0xFF16202E), // Активная вкладка / кнопка меню
    tabActiveEdge = Color(0x14FFFFFF), // Контур активной вкладки
    textPrimary = Color(0xFFEEF3FA), // Основной текст, цифры
    textSecondary = Color(0xFF8E9BB0), // Подписи
    textTertiary = Color(0xFF56627A), // Второстепенное, оси
    electric = Color(0xFF22E06A), // Электро: батарея, кВт·ч, активная точка меню
    fuel = Color(0xFFFF8A1F), // Бензин, ДВС
    fuelDeep = Color(0xFFFF6A1A), // Конец градиента бензина
    heat = Color(0xFFFF4D3A), // Подогрев, тепло
    cold = Color(0xFF5AA2FF), // Холод, наружная температура
    coldDeep = Color(0xFF2F62C8), // Начало шкалы холода
    progressStart = Color(0xFF3C78D8), // Прогресс трека — начало
    progressEnd = Color(0xFF9CC4FF), // Прогресс трека — конец
    playTop = Color(0xFFF2F6FB), // Кнопка Play — верх
    playBottom = Color(0xFFC9D3E0), // Кнопка Play — низ
    photoTint = Color(0xFFA7BDE0), // Фото: тонирование (multiply)
    photoShade = Color(0xA803050A), // Фото: затемнение сверху/виньетка
    photoShadeBottom = Color(0xE603050A), // Фото: затемнение снизу
    spotify = Color(0xFF1ED760), // Значок источника
    look = PhotoLook(0.8f, 0.82f, 1.08f),
    edgeStyle = false,
    dimOpacity = 0.70f,
)

val GrEdge = GrPalette(

    bg = Color(0xFF03050A), // Фон экрана
    bgGlow = Color(0xFF03050A), // Центральное свечение фона (radial 1600×900, центр 50%/40%)
    cardTop = Color(0xFF04070C), // Карточка — верх градиента
    cardBottom = Color(0xFF03050A), // Карточка — низ градиента
    cardEdge = Color(0x335A96EB), // Контур карточки 1 px
    cardEdgeTop = Color(0x52A0CDFF), // Блик верхней кромки 1 px
    cardInnerGlow = Color(0x0D326EDC), // Внутреннее свечение (blur 40)
    cardOuterGlow = Color(0x12326EDC), // Внешняя тень/свечение
    divider = Color(0x178CAAD2), // Разделители, сетка графика
    track = Color(0x1C8CAAD2), // Пустая часть шкал/слайдеров
    chip = Color(0x00000000), // Фон плашек верхней строки
    chipEdge = Color(0x2E5A96EB), // Контур плашек
    inset = Color(0x00000000), // Утопленные блоки (громкость, табы, футер)
    insetEdge = Color(0x245A96EB), // Контур утопленных блоков
    tabActive = Color(0x1F3C78DC), // Активная вкладка / кнопка меню
    tabActiveEdge = Color(0x596EAAFF), // Контур активной вкладки
    textPrimary = Color(0xFFEEF3FA), // Основной текст, цифры
    textSecondary = Color(0xFF8E9BB0), // Подписи
    textTertiary = Color(0xFF56627A), // Второстепенное, оси
    electric = Color(0xFF22E06A), // Электро: батарея, кВт·ч, активная точка меню
    fuel = Color(0xFFFF8A1F), // Бензин, ДВС
    fuelDeep = Color(0xFFFF6A1A), // Конец градиента бензина
    heat = Color(0xFFFF4D3A), // Подогрев, тепло
    cold = Color(0xFF5AA2FF), // Холод, наружная температура
    coldDeep = Color(0xFF2F62C8), // Начало шкалы холода
    progressStart = Color(0xFF3C78D8), // Прогресс трека — начало
    progressEnd = Color(0xFF9CC4FF), // Прогресс трека — конец
    playTop = Color(0xFFF2F6FB), // Кнопка Play — верх
    playBottom = Color(0xFFC9D3E0), // Кнопка Play — низ
    photoTint = Color(0xFF86A2D0), // Фото: тонирование (multiply)
    photoShade = Color(0xBD03050A), // Фото: затемнение сверху/виньетка
    photoShadeBottom = Color(0xEB03050A), // Фото: затемнение снизу
    spotify = Color(0xFF1ED760), // Значок источника
    look = PhotoLook(0.7f, 0.74f, 1.12f),
    edgeStyle = true,
    dimOpacity = 0.70f,
)
