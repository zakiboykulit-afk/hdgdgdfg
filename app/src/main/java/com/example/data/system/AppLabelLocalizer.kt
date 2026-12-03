package com.example.data.system

import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.LocaleList
import com.example.ui.customization.AppLanguage
import java.text.Normalizer
import java.util.Locale

/**
 * Resolves app icon labels respecting the user's selected in-app [AppLanguage].
 *
 * Strategy:
 * 1. When [AppLanguage.SYSTEM], keep the OS-provided [LauncherActivityInfo.getLabel].
 * 2. Otherwise, query the target app's own APK resources using a localized [Configuration]
 *    (with smart LocaleList fallbacks for Cantonese, Traditional Chinese, and Filipino).
 * 3. If the target app's APK lacks a translation for that locale (returns the same English/default
 *    string or has no string resource ID), apply a curated multilingual dictionary for standard
 *    Android, Google, and AOSP system apps so icon labels reflect the selected language even on
 *    single-locale system images.
 */
object AppLabelLocalizer {

    fun resolveLabel(
        appContext: Context,
        packageManager: PackageManager,
        info: LauncherActivityInfo,
        appLanguage: AppLanguage
    ): String {
        val osLabel = info.label?.toString()?.trim().orEmpty()
        val pkg = info.componentName.packageName
        val fallbackLabel = osLabel.ifEmpty { pkg }

        if (appLanguage == AppLanguage.SYSTEM) {
            return fallbackLabel
        }

        val targetLocales = localeListFor(appLanguage)
        val resId = resolveLabelResId(packageManager, info)

        val apkLocalizedLabel = if (resId != 0) {
            readLabelFromPackage(appContext, pkg, resId, targetLocales)
        } else {
            null
        }

        val apkEnglishLabel = if (resId != 0 && appLanguage != AppLanguage.ENGLISH) {
            readLabelFromPackage(appContext, pkg, resId, LocaleList(Locale.ENGLISH))
        } else {
            null
        }

        if (!apkLocalizedLabel.isNullOrBlank()) {
            if (appLanguage == AppLanguage.ENGLISH) {
                return apkLocalizedLabel
            }
            val matchesUntranslatedEnglish = !apkEnglishLabel.isNullOrBlank() &&
                apkLocalizedLabel.equals(apkEnglishLabel, ignoreCase = true)
            if (!matchesUntranslatedEnglish) {
                return apkLocalizedLabel
            }
        }

        val baseForFallback = apkEnglishLabel?.takeIf { it.isNotBlank() }
            ?: apkLocalizedLabel?.takeIf { it.isNotBlank() }
            ?: fallbackLabel

        return translateCommonAppName(
            baseName = baseForFallback,
            packageName = pkg,
            targetLanguage = appLanguage
        ) ?: apkLocalizedLabel?.takeIf { it.isNotBlank() } ?: fallbackLabel
    }

    fun sectionCharFor(label: String): Char {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return '#'
        val first = trimmed[0]
        if (first in 'A'..'Z') return first
        if (first in 'a'..'z') return first.uppercaseChar()
        val normalized = Normalizer.normalize(first.toString(), Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        val ascii = normalized.firstOrNull()?.uppercaseChar()
        return if (ascii != null && ascii in 'A'..'Z') ascii else '#'
    }

    private fun localeListFor(language: AppLanguage): LocaleList = when (language) {
        AppLanguage.SYSTEM -> LocaleList.getDefault()
        AppLanguage.ENGLISH -> LocaleList(Locale.ENGLISH)
        AppLanguage.CHINESE_MANDARIN -> LocaleList(Locale.SIMPLIFIED_CHINESE, Locale.forLanguageTag("zh-Hans-CN"))
        AppLanguage.CHINESE_TRADITIONAL -> LocaleList(Locale.TRADITIONAL_CHINESE, Locale.forLanguageTag("zh-Hant-TW"), Locale("zh", "HK"))
        AppLanguage.CANTONESE -> LocaleList(Locale("zh", "HK"), Locale.forLanguageTag("zh-Hant-HK"), Locale.TRADITIONAL_CHINESE)
        AppLanguage.JAPANESE -> LocaleList(Locale.JAPANESE, Locale.JAPAN)
        AppLanguage.KOREAN -> LocaleList(Locale.KOREAN, Locale.KOREA)
        AppLanguage.SPANISH -> LocaleList(Locale("es"), Locale("es", "ES"), Locale("es", "419"))
        AppLanguage.FRENCH -> LocaleList(Locale.FRENCH, Locale.FRANCE)
        AppLanguage.GERMAN -> LocaleList(Locale.GERMAN, Locale.GERMANY)
        AppLanguage.FILIPINO -> LocaleList(Locale("fil"), Locale("tl"))
    }

    private fun resolveLabelResId(
        packageManager: PackageManager,
        info: LauncherActivityInfo
    ): Int {
        val actLabelRes = try {
            packageManager.getActivityInfo(info.componentName, 0).labelRes
        } catch (_: Throwable) {
            0
        }
        return if (actLabelRes != 0) actLabelRes else info.applicationInfo.labelRes
    }

    private fun readLabelFromPackage(
        appContext: Context,
        packageName: String,
        resId: Int,
        locales: LocaleList
    ): String? {
        return try {
            val pkgContext = appContext.createPackageContext(packageName, 0)
            val baseConfig = Configuration(pkgContext.resources.configuration).apply {
                setLocales(locales)
                if (locales.size() > 0) {
                    setLocale(locales[0])
                }
            }
            val localizedContext = pkgContext.createConfigurationContext(baseConfig)
            localizedContext.resources.getText(resId).toString().trim().takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }
    }

    private enum class AppCategoryKey {
        PHONE,
        CONTACTS,
        MESSAGES,
        CAMERA,
        GALLERY,
        PHOTOS,
        SETTINGS,
        CLOCK,
        CALENDAR,
        CALCULATOR,
        CHROME,
        BROWSER,
        FILES,
        DOWNLOADS,
        MUSIC,
        YOUTUBE,
        YT_MUSIC,
        MAPS,
        PLAY_STORE,
        GMAIL,
        DRIVE,
        MEET,
        DOCS,
        SHEETS,
        SLIDES,
        NOTES,
        RECORDER,
        WEATHER,
        COMPASS,
        FLASHLIGHT,
        MAIL,
        NEWS,
        WALLET,
        TV,
        RADIO,
        PLAY_GAMES,
        PLAY_BOOKS,
        GOOGLE,
        ASSISTANT,
        TRANSLATE,
        TERMINAL,
        SIM_TOOLKIT,
        APP_INFO,
        STORE,
        HEALTH,
        FITNESS,
        SYSTEM_UI,
        LAUNCHER
    }

    private fun translateCommonAppName(
        baseName: String,
        packageName: String,
        targetLanguage: AppLanguage
    ): String? {
        val key = matchCategory(baseName.trim().lowercase(Locale.ROOT), packageName.lowercase(Locale.ROOT))
            ?: return null
        val row = translations[key] ?: return null
        return when (targetLanguage) {
            AppLanguage.SYSTEM, AppLanguage.ENGLISH -> row.en
            AppLanguage.CHINESE_MANDARIN -> row.zhCn
            AppLanguage.CHINESE_TRADITIONAL -> row.zhTw
            AppLanguage.CANTONESE -> row.zhHk
            AppLanguage.JAPANESE -> row.ja
            AppLanguage.KOREAN -> row.ko
            AppLanguage.SPANISH -> row.es
            AppLanguage.FRENCH -> row.fr
            AppLanguage.GERMAN -> row.de
            AppLanguage.FILIPINO -> row.fil
        }
    }

    private fun matchCategory(name: String, pkg: String): AppCategoryKey? {
        return when {
            pkg == "com.android.dialer" || pkg == "com.google.android.dialer" ||
                name == "phone" || name == "dialer" || name == "telephone" -> AppCategoryKey.PHONE
            pkg == "com.android.contacts" || pkg == "com.google.android.contacts" ||
                name == "contacts" -> AppCategoryKey.CONTACTS
            pkg == "com.android.messaging" || pkg == "com.google.android.apps.messaging" ||
                pkg == "com.android.mms" || name == "messages" || name == "messaging" -> AppCategoryKey.MESSAGES
            pkg == "com.android.camera" || pkg == "com.android.camera2" ||
                pkg == "com.google.android.googlecamera" || name == "camera" -> AppCategoryKey.CAMERA
            pkg == "com.google.android.apps.photos" || name == "photos" || name == "google photos" -> AppCategoryKey.PHOTOS
            pkg == "com.android.gallery" || pkg == "com.android.gallery3d" || name == "gallery" -> AppCategoryKey.GALLERY
            pkg == "com.android.settings" || name == "settings" -> AppCategoryKey.SETTINGS
            pkg == "com.android.deskclock" || pkg == "com.google.android.deskclock" || name == "clock" -> AppCategoryKey.CLOCK
            pkg == "com.android.calendar" || pkg == "com.google.android.calendar" || name == "calendar" -> AppCategoryKey.CALENDAR
            pkg == "com.android.calculator2" || pkg == "com.google.android.calculator" || name == "calculator" -> AppCategoryKey.CALCULATOR
            pkg == "com.android.chrome" || name == "chrome" -> AppCategoryKey.CHROME
            pkg == "com.android.browser" || pkg == "org.lineageos.jelly" || name == "browser" || name == "internet" -> AppCategoryKey.BROWSER
            pkg == "com.android.documentsui" || pkg == "com.google.android.documentsui" ||
                pkg == "com.google.android.apps.nbu.files" || name == "files" || name == "file manager" -> AppCategoryKey.FILES
            pkg == "com.android.providers.downloads.ui" || name == "downloads" -> AppCategoryKey.DOWNLOADS
            pkg == "com.android.music" || name == "music" -> AppCategoryKey.MUSIC
            pkg == "com.google.android.youtube" || name == "youtube" -> AppCategoryKey.YOUTUBE
            pkg == "com.google.android.apps.youtube.music" || name == "yt music" || name == "youtube music" -> AppCategoryKey.YT_MUSIC
            pkg == "com.google.android.apps.maps" || name == "maps" || name == "google maps" -> AppCategoryKey.MAPS
            pkg == "com.android.vending" || name == "play store" || name == "google play store" -> AppCategoryKey.PLAY_STORE
            pkg == "com.google.android.gm" || name == "gmail" -> AppCategoryKey.GMAIL
            pkg == "com.android.email" || name == "email" || name == "mail" -> AppCategoryKey.MAIL
            pkg == "com.google.android.apps.docs" || name == "drive" || name == "google drive" -> AppCategoryKey.DRIVE
            pkg == "com.google.android.apps.tachyon" || pkg == "com.google.android.apps.meetings" || name == "meet" -> AppCategoryKey.MEET
            pkg == "com.google.android.apps.docs.editors.docs" || name == "docs" -> AppCategoryKey.DOCS
            pkg == "com.google.android.apps.docs.editors.sheets" || name == "sheets" -> AppCategoryKey.SHEETS
            pkg == "com.google.android.apps.docs.editors.slides" || name == "slides" -> AppCategoryKey.SLIDES
            pkg == "com.google.android.keep" || name == "keep notes" || name == "notes" -> AppCategoryKey.NOTES
            pkg == "com.android.soundrecorder" || pkg == "com.google.android.apps.recorder" ||
                name == "recorder" || name == "sound recorder" -> AppCategoryKey.RECORDER
            pkg.contains("weather") || name == "weather" -> AppCategoryKey.WEATHER
            name == "compass" -> AppCategoryKey.COMPASS
            name == "flashlight" -> AppCategoryKey.FLASHLIGHT
            pkg == "com.google.android.apps.magazines" || name == "news" || name == "google news" -> AppCategoryKey.NEWS
            pkg == "com.google.android.apps.walletnfcrel" || name == "wallet" || name == "google wallet" -> AppCategoryKey.WALLET
            pkg == "com.google.android.videos" || name == "google tv" || name == "tv" -> AppCategoryKey.TV
            name == "radio" || name == "fm radio" -> AppCategoryKey.RADIO
            pkg == "com.google.android.play.games" || name == "play games" -> AppCategoryKey.PLAY_GAMES
            pkg == "com.google.android.apps.books" || name == "play books" -> AppCategoryKey.PLAY_BOOKS
            pkg == "com.google.android.googlequicksearchbox" || name == "google" -> AppCategoryKey.GOOGLE
            pkg == "com.google.android.apps.googleassistant" || name == "assistant" -> AppCategoryKey.ASSISTANT
            pkg == "com.google.android.apps.translate" || name == "translate" -> AppCategoryKey.TRANSLATE
            pkg == "com.android.terminal" || name == "terminal" -> AppCategoryKey.TERMINAL
            pkg == "com.android.stk" || name == "sim toolkit" -> AppCategoryKey.SIM_TOOLKIT
            pkg.contains("appstore") || name == "app store" || name == "store" -> AppCategoryKey.STORE
            pkg == "com.google.android.apps.fitness" || name == "fit" || name == "fitness" -> AppCategoryKey.FITNESS
            name == "health" || name == "health connect" -> AppCategoryKey.HEALTH
            pkg.contains("launcher") && name.contains("crystal") -> AppCategoryKey.LAUNCHER
            else -> null
        }
    }

    private data class LocalizedRow(
        val en: String,
        val zhCn: String,
        val zhTw: String,
        val zhHk: String,
        val ja: String,
        val ko: String,
        val es: String,
        val fr: String,
        val de: String,
        val fil: String
    )

    private val translations: Map<AppCategoryKey, LocalizedRow> = mapOf(
        AppCategoryKey.PHONE to LocalizedRow("Phone", "电话", "電話", "電話", "電話", "전화", "Teléfono", "Téléphone", "Telefon", "Telepono"),
        AppCategoryKey.CONTACTS to LocalizedRow("Contacts", "通讯录", "聯絡人", "聯絡人", "連絡先", "연락처", "Contactos", "Contacts", "Kontakte", "Mga Contact"),
        AppCategoryKey.MESSAGES to LocalizedRow("Messages", "信息", "訊息", "訊息", "メッセージ", "메시지", "Mensajes", "Messages", "Nachrichten", "Mga Mensahe"),
        AppCategoryKey.CAMERA to LocalizedRow("Camera", "相机", "相機", "相機", "カメラ", "카메라", "Cámara", "Appareil photo", "Kamera", "Kamera"),
        AppCategoryKey.GALLERY to LocalizedRow("Gallery", "图库", "圖庫", "相簿", "ギャラリー", "갤러리", "Galería", "Galerie", "Galerie", "Gallery"),
        AppCategoryKey.PHOTOS to LocalizedRow("Photos", "相册", "相簿", "Google 相簿", "フォト", "포토", "Fotos", "Photos", "Fotos", "Mga Larawan"),
        AppCategoryKey.SETTINGS to LocalizedRow("Settings", "设置", "設定", "設定", "設定", "설정", "Ajustes", "Paramètres", "Einstellungen", "Mga Setting"),
        AppCategoryKey.CLOCK to LocalizedRow("Clock", "时钟", "時鐘", "時鐘", "時計", "시계", "Reloj", "Horloge", "Uhr", "Orasan"),
        AppCategoryKey.CALENDAR to LocalizedRow("Calendar", "日历", "日曆", "日曆", "カレンダー", "캘린더", "Calendario", "Agenda", "Kalender", "Kalendaryo"),
        AppCategoryKey.CALCULATOR to LocalizedRow("Calculator", "计算器", "計算機", "計數機", "電卓", "계산기", "Calculadora", "Calculatrice", "Rechner", "Kalkulator"),
        AppCategoryKey.CHROME to LocalizedRow("Chrome", "Chrome 浏览器", "Chrome", "Chrome", "Chrome", "Chrome", "Chrome", "Chrome", "Chrome", "Chrome"),
        AppCategoryKey.BROWSER to LocalizedRow("Browser", "浏览器", "瀏覽器", "瀏覽器", "ブラウザ", "브라우저", "Navegador", "Navigateur", "Browser", "Browser"),
        AppCategoryKey.FILES to LocalizedRow("Files", "文件管理", "檔案", "檔案", "ファイル", "파일", "Archivos", "Fichiers", "Dateien", "Mga File"),
        AppCategoryKey.DOWNLOADS to LocalizedRow("Downloads", "下载", "下載", "下載", "ダウンロード", "다운로드", "Descargas", "Téléchargements", "Downloads", "Mga Download"),
        AppCategoryKey.MUSIC to LocalizedRow("Music", "音乐", "音樂", "音樂", "ミュージック", "음악", "Música", "Musique", "Musik", "Musika"),
        AppCategoryKey.YOUTUBE to LocalizedRow("YouTube", "YouTube", "YouTube", "YouTube", "YouTube", "YouTube", "YouTube", "YouTube", "YouTube", "YouTube"),
        AppCategoryKey.YT_MUSIC to LocalizedRow("YT Music", "YouTube 音乐", "YT Music", "YT Music", "YT Music", "YT Music", "YT Music", "YT Music", "YT Music", "YT Music"),
        AppCategoryKey.MAPS to LocalizedRow("Maps", "地图", "地圖", "地圖", "マップ", "지도", "Maps", "Maps", "Maps", "Mapa"),
        AppCategoryKey.PLAY_STORE to LocalizedRow("Play Store", "Play 商店", "Play 商店", "Play 商店", "Play ストア", "Play 스토어", "Play Store", "Play Store", "Play Store", "Play Store"),
        AppCategoryKey.GMAIL to LocalizedRow("Gmail", "Gmail 邮箱", "Gmail", "Gmail", "Gmail", "Gmail", "Gmail", "Gmail", "Gmail", "Gmail"),
        AppCategoryKey.MAIL to LocalizedRow("Email", "电子邮件", "電子郵件", "電郵", "メール", "이메일", "Correo", "E-mail", "E-Mail", "Email"),
        AppCategoryKey.DRIVE to LocalizedRow("Drive", "云端硬盘", "雲端硬碟", "雲端硬碟", "ドライブ", "드라이브", "Drive", "Drive", "Drive", "Drive"),
        AppCategoryKey.MEET to LocalizedRow("Meet", "Meet 视频", "Meet", "Meet", "Meet", "Meet", "Meet", "Meet", "Meet", "Meet"),
        AppCategoryKey.DOCS to LocalizedRow("Docs", "文档", "文件", "文件", "ドキュメント", "문서", "Documentos", "Docs", "Dokumente", "Docs"),
        AppCategoryKey.SHEETS to LocalizedRow("Sheets", "表格", "試算表", "試算表", "スプレッドシート", "스프레드시트", "Hojas de cálculo", "Sheets", "Tabellen", "Sheets"),
        AppCategoryKey.SLIDES to LocalizedRow("Slides", "幻灯片", "簡報", "簡報", "スライド", "프레젠테이션", "Presentaciones", "Slides", "Präsentationen", "Slides"),
        AppCategoryKey.NOTES to LocalizedRow("Notes", "便签", "記事", "備忘錄", "メモ", "메모", "Notas", "Notes", "Notizen", "Mga Tala"),
        AppCategoryKey.RECORDER to LocalizedRow("Recorder", "录音机", "錄音機", "錄音機", "レコーダー", "녹음기", "Grabadora", "Enregistreur", "Rekorder", "Recorder"),
        AppCategoryKey.WEATHER to LocalizedRow("Weather", "天气", "天氣", "天氣", "天気", "날씨", "Clima", "Météo", "Wetter", "Panahon"),
        AppCategoryKey.COMPASS to LocalizedRow("Compass", "指南针", "指南針", "指南針", "コンパス", "나침반", "Brújula", "Boussole", "Kompass", "Kompas"),
        AppCategoryKey.FLASHLIGHT to LocalizedRow("Flashlight", "手电筒", "手電筒", "電筒", "ライト", "손전등", "Linterna", "Lampe torche", "Taschenlampe", "Flashlight"),
        AppCategoryKey.NEWS to LocalizedRow("News", "新闻", "新聞", "新聞", "ニュース", "뉴스", "Noticias", "Actualités", "Nachrichten", "Balita"),
        AppCategoryKey.WALLET to LocalizedRow("Wallet", "钱包", "錢包", "銀包", "ウォレット", "월렛", "Billetera", "Portefeuille", "Wallet", "Wallet"),
        AppCategoryKey.TV to LocalizedRow("Google TV", "影视", "Google TV", "Google TV", "Google TV", "Google TV", "Google TV", "Google TV", "Google TV", "Google TV"),
        AppCategoryKey.RADIO to LocalizedRow("FM Radio", "收音机", "收音機", "收音機", "FMラジオ", "라디오", "Radio FM", "Radio FM", "UKW-Radio", "Radyo"),
        AppCategoryKey.PLAY_GAMES to LocalizedRow("Play Games", "Play 游戏", "Play 遊戲", "Play 遊戲", "Play ゲーム", "Play 게임", "Play Juegos", "Play Jeux", "Play Spiele", "Play Games"),
        AppCategoryKey.PLAY_BOOKS to LocalizedRow("Play Books", "Play 图书", "Play 圖書", "Play 圖書", "Play ブックス", "Play 북", "Play Libros", "Play Livres", "Play Bücher", "Play Books"),
        AppCategoryKey.GOOGLE to LocalizedRow("Google", "Google 搜索", "Google", "Google", "Google", "Google", "Google", "Google", "Google", "Google"),
        AppCategoryKey.ASSISTANT to LocalizedRow("Assistant", "语音助手", "Google 助理", "Google 助理", "アシスタント", "어시스턴트", "Asistente", "Assistant", "Assistant", "Assistant"),
        AppCategoryKey.TRANSLATE to LocalizedRow("Translate", "翻译", "翻譯", "翻譯", "翻訳", "번역", "Traductor", "Traduction", "Übersetzer", "Translate"),
        AppCategoryKey.TERMINAL to LocalizedRow("Terminal", "终端", "終端機", "終端機", "ターミナル", "터미널", "Terminal", "Terminal", "Terminal", "Terminal"),
        AppCategoryKey.SIM_TOOLKIT to LocalizedRow("SIM Toolkit", "SIM 卡应用", "SIM 卡工具", "SIM 卡工具", "SIM ツールキット", "SIM 툴킷", "Herramientas SIM", "Outils SIM", "SIM-Toolkit", "SIM Toolkit"),
        AppCategoryKey.STORE to LocalizedRow("Store", "应用商店", "商店", "商店", "ストア", "스토어", "Tienda", "Boutique", "Store", "Tindahan"),
        AppCategoryKey.FITNESS to LocalizedRow("Fit", "健身", "健身", "健身", "Fit", "피트니스", "Fit", "Fit", "Fit", "Fit"),
        AppCategoryKey.HEALTH to LocalizedRow("Health", "健康", "健康", "健康", "ヘルスケア", "건강", "Salud", "Santé", "Gesundheit", "Kalusugan"),
        AppCategoryKey.LAUNCHER to LocalizedRow("CrystalOS", "CrystalOS 桌面", "CrystalOS 桌面", "CrystalOS 桌面", "CrystalOS", "CrystalOS", "CrystalOS", "CrystalOS", "CrystalOS", "CrystalOS")
    )
}
