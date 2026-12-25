package com.bydmate.app.ui.design

import androidx.compose.ui.graphics.Color

/* The colour schemes offered in Settings (owner, 2026-12-24: five). */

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
    cardOuterGlow = Color(0x8C000000),
    divider = Color(0x14FFFFFF),
    track = Color(0x16FFFFFF),
    chip = Color(0xFF171717),
    chipEdge = Color(0x10FFFFFF),
    inset = Color(0xFF121212),
    tabActive = Color(0xFF262626),
    tabActiveEdge = Color(0x14FFFFFF),
    textPrimary = Color(0xFFEFE9DC), // sand
    textSecondary = Color(0xFFA6A39C),
    textTertiary = Color(0xFF6B6A66),
    electric = Color(0xFF5AD6A4),
    fuel = Color(0xFFE2611B), // orange бренда
    fuelDeep = Color(0xFFC4521A),
    heat = Color(0xFFFF5A4E), // alarm and delete: red, apart from the brand's orange
    cold = Color(0xFF7AB2FF),
    coldDeep = Color(0xFF4F7FD6), // Начало шкалы холода
    progressStart = Color(0xFFC9C3B6),
    progressEnd = Color(0xFFEFE9DC),
    playTop = Color(0xFFF6F2EA),
    playBottom = Color(0xFFD9D2C3),
    photoTint = Color(0xFFEFE9DC),
    photoShade = Color(0xB80F0F0F),
    photoShadeBottom = Color(0xE00F0F0F),
    look = PhotoLook(0.9f, 1.0f, 1.03f),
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
    cardOuterGlow = Color(0x00000000),
    divider = Color(0x17FFFFFF),
    track = Color(0xFF2C3039), // Пустая часть шкал
    chip = Color(0xFF141920),
    chipEdge = Color(0x2EFFFFFF),
    inset = Color(0xFF0D1015),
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
    coldDeep = Color(0xFF2A62C4), // Начало шкалы холода
    progressStart = Color(0xFF3F8EF7),
    progressEnd = Color(0xFF7DB3FF),
    playTop = Color(0xFFFFFFFF),
    playBottom = Color(0xFFD5D8DE),
    photoTint = Color(0xFFA7BDE0),
    photoShade = Color(0xA8000000),
    photoShadeBottom = Color(0xE6000000),
    look = PhotoLook(0.8f, 0.82f, 1.08f),
    accent = Color(0xFF4F85F5), // синий выбора и прогресса
    iconTiles = true,
)

val GrSoft = GrPalette(
    bg = Color(0xFF121316), // Фон экрана
    bgGlow = Color(0xFF121316), // Центральное свечение фона (radial 1600×900, центр 50%/40%)
    cardTop = Color(0xFF1E2024), // Карточка — верх градиента
    cardBottom = Color(0xFF191B1E), // Карточка — низ градиента
    cardEdge = Color(0x06FFFFFF), // Контур карточки 1 px
    cardEdgeTop = Color(0x12FFFFFF), // Блик верхней кромки 1 px
    cardOuterGlow = Color(0x8C000000), // Внешняя тень/свечение
    divider = Color(0x12FFFFFF), // Разделители, сетка графика
    track = Color(0x14FFFFFF), // Пустая часть шкал/слайдеров
    chip = Color(0xFF1D1F23), // Фон плашек верхней строки
    chipEdge = Color(0x0FFFFFFF), // Контур плашек
    inset = Color(0xFF151619), // Утопленные блоки (громкость, табы, футер)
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
    look = PhotoLook(0.9f, 1.0f, 1.03f),
)

val GrDark = GrPalette(
    bg = Color(0xFF03050A), // Фон экрана
    bgGlow = Color(0xFF08101C), // Центральное свечение фона (radial 1600×900, центр 50%/40%)
    cardTop = Color(0xFF0B1019), // Карточка — верх градиента
    cardBottom = Color(0xFF070A11), // Карточка — низ градиента
    cardEdge = Color(0x0F78A0DC), // Контур карточки 1 px
    cardEdgeTop = Color(0x1A96BEFF), // Блик верхней кромки 1 px
    cardOuterGlow = Color(0xCC000000), // Внешняя тень/свечение
    divider = Color(0x178CAAD2), // Разделители, сетка графика
    track = Color(0x1C8CAAD2), // Пустая часть шкал/слайдеров
    chip = Color(0xFF0A0F17), // Фон плашек верхней строки
    chipEdge = Color(0x0FFFFFFF), // Контур плашек
    inset = Color(0xFF05080D), // Утопленные блоки (громкость, табы, футер)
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
    look = PhotoLook(0.8f, 0.82f, 1.08f),
)

/** Silver (owner's request, 2.0.3 candidate): light grey cards on a mid-grey ground, deeper accents for contrast. */
val GrSilver = GrPalette(
    bg = Color(0xFF2B2D31), // Фон экрана
    bgGlow = Color(0xFF303236), // Центральное свечение фона (radial 1600×900, центр 50%/40%)
    cardTop = Color(0xFF46494E), // Карточка — верх градиента
    cardBottom = Color(0xFF3D4044), // Карточка — низ градиента
    cardEdge = Color(0x10FFFFFF), // Контур карточки 1 px
    cardEdgeTop = Color(0x22FFFFFF), // Блик верхней кромки 1 px
    cardOuterGlow = Color(0x8C000000), // Внешняя тень/свечение
    divider = Color(0x1CFFFFFF), // Разделители, сетка графика
    track = Color(0x24FFFFFF), // Пустая часть шкал/слайдеров
    chip = Color(0xFF404348), // Фон плашек верхней строки
    chipEdge = Color(0x18FFFFFF), // Контур плашек
    inset = Color(0xFF383B3F), // Утопленные блоки (громкость, табы, футер)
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
    look = PhotoLook(0.9f, 1.0f, 1.03f),
)
