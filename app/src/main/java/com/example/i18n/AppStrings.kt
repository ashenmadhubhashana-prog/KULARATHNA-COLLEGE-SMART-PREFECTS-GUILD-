package com.example.i18n

import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val labelEn: String, val labelSi: String) {
    EN("en", "English", "ඉංග්‍රීසි"),
    SI("si", "Sinhala", "සිංහල")
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.EN }

fun tr(lang: AppLanguage, en: String, si: String): String =
    if (lang == AppLanguage.SI) si else en

data class PrefectPositionTemplate(
    val key: String,
    val positionEn: String,
    val positionSi: String
)

val DEFAULT_PREFECT_POSITIONS = listOf(
    PrefectPositionTemplate("HEAD", "Head Prefect", "ප්‍රධාන ශිෂ්‍ය නායක"),
    PrefectPositionTemplate("DEPUTY", "Deputy Head Prefect", "උප ප්‍රධාන ශිෂ්‍ය නායක"),
    PrefectPositionTemplate("SENIOR", "Senior Prefect", "ජ්‍යෙෂ්ඨ ශිෂ්‍ය නායක"),
    PrefectPositionTemplate("JUNIOR", "Junior Prefect", "කනිෂ්ඨ ශිෂ්‍ය නායක"),
    PrefectPositionTemplate("ASSISTANT", "Assistant Prefect", "සහය ශිෂ්‍ය නායක")
)

enum class LoginPortal(
    val id: String,
    val titleEn: String,
    val titleSi: String,
    val subtitleEn: String,
    val subtitleSi: String,
    val roleHintEn: String,
    val roleHintSi: String
) {
    ADMIN_PORTAL(
        id = "ADMIN_PORTAL",
        titleEn = "Admin Portal",
        titleSi = "පරිපාලන පිවිසුම",
        subtitleEn = "Super Admin & Authorized Administrators",
        subtitleSi = "ප්‍රධාන සහ බලයලත් පරිපාලකවරුන්",
        roleHintEn = "Explicit admin authorization required",
        roleHintSi = "වෙනම පරිපාලන අවසරය අවශ්‍යයි"
    ),
    PREFECT_PORTAL(
        id = "PREFECT_PORTAL",
        titleEn = "Prefect Board Portal",
        titleSi = "ශිෂ්‍ය නායක පිවිසුම",
        subtitleEn = "Head, Deputy, Senior, Junior & Assistant Prefects",
        subtitleSi = "ප්‍රධාන, උප, ජ්‍යෙෂ්ඨ, කනිෂ්ඨ හා සහය නායකයින්",
        roleHintEn = "Duty, NFC/QR attendance & reports",
        roleHintSi = "රාජකාරි, NFC/QR පැමිණීම සහ වාර්තා"
    ),
    TEACHER_PORTAL(
        id = "TEACHER_PORTAL",
        titleEn = "Teacher Portal",
        titleSi = "ගුරු පිවිසුම",
        subtitleEn = "Teachers-in-Charge & Class Teachers",
        subtitleSi = "භාර ගුරුවරුන් සහ පන්ති ගුරුවරුන්",
        roleHintEn = "Leave review, feedback & attendance",
        roleHintSi = "නිවාඩු සමාලෝචන සහ ප්‍රතිපෝෂණ"
    ),
    STUDENT_PORTAL(
        id = "STUDENT_PORTAL",
        titleEn = "Student Portal",
        titleSi = "ශිෂ්‍ය පිවිසුම",
        subtitleEn = "General Students & Candidates",
        subtitleSi = "සිසුන් සහ අපේක්ෂකයින්",
        roleHintEn = "QR/NFC badge, events & leave requests",
        roleHintSi = "QR/NFC හැඳුනුම්පත, වැඩසටහන් හා නිවාඩු"
    ),
    PARENT_PORTAL(
        id = "PARENT_PORTAL",
        titleEn = "Parent Portal",
        titleSi = "දෙමාපිය පිවිසුම",
        subtitleEn = "Verified Parents & Guardians",
        subtitleSi = "තහවුරු කළ දෙමාපියන් සහ භාරකරුවන්",
        roleHintEn = "Child attendance, notices & achievements",
        roleHintSi = "දරුවාගේ පැමිණීම, දැන්වීම් හා ජයග්‍රහණ"
    )
}

object AppCopy {
    const val SCHOOL_NAME_EN = "G/P.DE S. Kularathna College"
    const val SCHOOL_NAME_SI = "ගා/පී. ද. එස්. කුලරත්න විද්‍යාලය"
    const val SCHOOL_LOCATION_EN = "Ambalangoda, Sri Lanka"
    const val SCHOOL_LOCATION_SI = "අම්බලන්ගොඩ, ශ්‍රී ලංකාව"
    const val APP_BRAND = "KC SMART PREFECT BOARD"
    const val APP_BRAND_SI = "කුලරත්න විද්‍යාලීය ශිෂ්‍ය නායක මණ්ඩලය"
    const val APP_ACRONYM = "KCSPB"
    const val SCHOOL_SCOPE = "KCSPB_AMBALANGODA"
    const val WEB_COMPANION_URL = "https://ais-pre-4zkpiwcqkqioo5xraupt6f-1056812890610.asia-east1.run.app"
}

data class SchoolInfoCategory(
    val key: String,
    val labelEn: String,
    val labelSi: String
)

val SCHOOL_INFO_CATEGORIES = listOf(
    SchoolInfoCategory("History", "School History", "පාසල් ඉතිහාසය"),
    SchoolInfoCategory("Vision", "Vision & Mission", "දැක්ම සහ මෙහෙවර"),
    SchoolInfoCategory("Staff", "Principal & Teachers", "විදුහල්පති සහ ගුරු මණ්ඩලය"),
    SchoolInfoCategory("Regulations", "Rules & Regulations", "නීති රීති සහ විනය"),
    SchoolInfoCategory("Achievements", "Achievements", "ජයග්‍රහණ සහ සම්මාන"),
    SchoolInfoCategory("WebSource", "Web / Contact Reference", "වෙබ් අඩවි සහ සම්බන්ධතා")
)
