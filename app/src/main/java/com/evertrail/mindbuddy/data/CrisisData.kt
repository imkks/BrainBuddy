package com.evertrail.mindbuddy.data

import java.util.Locale

/**
 * Crisis / emergency contacts, locale-picked, tap-to-call.
 *
 * Provenance: the original app's embedded table (22 countries +
 * International) recovered from the user's own Hermes bundle, re-checked
 * for plausibility, then extended to 24 countries (IE, NZ added) and
 * corrected where the source was stale or duplicated:
 *  - TR: source listed 182 twice under two names; kept once, 112 first.
 *  - KR: source 1393 superseded by the unified 109 line (2024); 109 leads.
 *  - ES: added the national 024 suicide-prevention line (source had none).
 *  - IN: added Tele-MANAS 14416 (already in Logic.Crisis.RESPONSE).
 *  - AE: "800HOPE" written as its dialable form 800 4673.
 *  - JP: garbled source name restored (Yorisoi Hotline).
 * Numbers still need a per-country re-verification pass before release;
 * availability strings are the source's claims, not independently audited.
 * Doubtful entries are flagged in the lane report (SA, PK, RU, AZ, IT).
 *
 * This file is data + pure lookup only. The supportive wording lives in
 * [crisisSupportText]; detection stays in domain.Logic.Crisis (Lane A).
 * NOTE for coordinator: Repository.ScriptedMindyService still returns the
 * fixed Logic.Crisis.RESPONSE (5 locales, plain text). The Mindy UI renders
 * this locale table as tap-to-call rows under that bubble, so safety does
 * not depend on the swap — but RESPONSE should eventually be replaced by
 * [crisisSupportText] so the stored chat text itself is locale-correct.
 */

enum class CrisisContactKind { CALL, SMS, WEB }

data class CrisisContact(
    val name: String,
    /** Human-readable number as shown on screen. */
    val display: String,
    /** Digits (and leading +) actually dialled / texted; empty for WEB. */
    val dial: String,
    val available: String,
    val kind: CrisisContactKind = CrisisContactKind.CALL,
    /** Prefilled SMS body for text lines (e.g. "HOME"), if any. */
    val smsBody: String? = null,
    /** URL for WEB contacts. */
    val url: String? = null,
)

data class CrisisCountry(
    /** ISO 3166-1 alpha-2, or "INTL" for the fallback entry. */
    val code: String,
    val name: String,
    val contacts: List<CrisisContact>,
)

private fun call(name: String, display: String, available: String = "24/7") =
    CrisisContact(name, display, display.filter { it.isDigit() || it == '+' }, available)

private fun sms(name: String, display: String, body: String, available: String) =
    CrisisContact(
        name = name,
        display = display,
        dial = display.filter { it.isDigit() || it == '+' },
        available = available,
        kind = CrisisContactKind.SMS,
        smsBody = body,
    )

object CrisisData {

    val INTERNATIONAL = CrisisCountry(
        code = "INTL",
        name = "International",
        contacts = listOf(
            call("Emergency services", "112"),
            CrisisContact(
                name = "Find a helpline (by country)",
                display = "findahelpline.org",
                dial = "",
                available = "Directory",
                kind = CrisisContactKind.WEB,
                url = "https://findahelpline.org",
            ),
        ),
    )

    /** 24 countries, alphabetical by English name for the picker. */
    val COUNTRIES: List<CrisisCountry> = listOf(
        CrisisCountry("AU", "Australia", listOf(
            call("Lifeline", "13 11 14"),
            call("Beyond Blue", "1300 22 4636"),
            call("Emergency services", "000"),
        )),
        CrisisCountry("AZ", "Azerbaijan", listOf(
            call("Emergency (Təcili Yardım)", "103"),
            call("General emergency", "112"),
        )),
        CrisisCountry("BR", "Brasil", listOf(
            call("CVV — Centro de Valorização da Vida", "188"),
            call("SAMU (emergency)", "192"),
        )),
        CrisisCountry("CA", "Canada", listOf(
            call("Suicide Crisis Helpline", "988"),
            call("Crisis Services Canada", "1 833 456 4566"),
            call("Emergency services", "911"),
        )),
        CrisisCountry("FR", "France", listOf(
            call("Numéro National de Prévention du Suicide", "3114"),
            call("SOS Amitié", "09 72 39 40 50"),
            call("SAMU (urgences)", "15"),
        )),
        CrisisCountry("DE", "Deutschland", listOf(
            call("Telefonseelsorge", "0800 111 0 111"),
            call("Telefonseelsorge (2)", "0800 111 0 222"),
            call("Notruf (emergency)", "112"),
        )),
        CrisisCountry("IN", "India", listOf(
            call("Tele-MANAS", "14416"),
            call("Vandrevala Foundation", "1860 266 2345"),
            call("iCall", "91529 87821", "Mon–Sat 8am–10pm"),
            call("Emergency services", "112"),
        )),
        CrisisCountry("IE", "Ireland", listOf(
            call("Samaritans", "116 123"),
            sms("Text About It", "50808", "HELLO", "24/7 (text HELLO)"),
            call("Emergency services", "112"),
        )),
        CrisisCountry("IT", "Italia", listOf(
            call("Telefono Amico", "02 2327 2327"),
            call("Emergenze (emergency)", "112"),
        )),
        CrisisCountry("JP", "Japan", listOf(
            call("いのちの電話 (Inochi no Denwa)", "0570 783 556"),
            call("よりそいホットライン (Yorisoi Hotline)", "0120 279 338"),
            call("救急 (emergency)", "119"),
        )),
        CrisisCountry("MX", "México", listOf(
            call("Línea de la Vida", "800 911 2000"),
            call("SAPTEL", "55 5259 8121"),
            call("Emergencias (emergency)", "911"),
        )),
        CrisisCountry("NL", "Nederland", listOf(
            call("113 Zelfmoordpreventie", "113"),
            call("Alarmnummer (emergency)", "112"),
        )),
        CrisisCountry("NZ", "New Zealand", listOf(
            call("Lifeline Aotearoa", "0800 543 354"),
            sms("Need to Talk?", "1737", "", "24/7 (call or text)"),
            call("Emergency services", "111"),
        )),
        CrisisCountry("PK", "Pakistan", listOf(
            call("Umang Helpline", "0311 1786264"),
            call("Emergency", "115"),
        )),
        CrisisCountry("PL", "Polska", listOf(
            call("Telefon Zaufania", "116 123"),
            call("Numer alarmowy (emergency)", "112"),
        )),
        CrisisCountry("RU", "Россия", listOf(
            call("Телефон доверия", "8 800 2000 122"),
            call("Скорая помощь (emergency)", "112"),
        )),
        CrisisCountry("SA", "Saudi Arabia", listOf(
            call("Mental health support line", "9200 33360"),
            call("Emergency", "911"),
        )),
        CrisisCountry("KR", "South Korea", listOf(
            call("자살예방상담전화 (suicide prevention)", "109"),
            call("정신건강위기상담전화 (mental health crisis)", "1577-0199"),
            call("응급 (emergency)", "119"),
        )),
        CrisisCountry("ES", "España", listOf(
            call("Línea de atención a la conducta suicida", "024"),
            call("Teléfono de la Esperanza", "717 003 717"),
            call("Emergencias (emergency)", "112"),
        )),
        CrisisCountry("SE", "Sverige", listOf(
            call("Mind Självmordslinjen", "90101"),
            call("SOS Alarm (emergency)", "112"),
        )),
        CrisisCountry("TR", "Türkiye", listOf(
            call("Acil Sağlık Hizmetleri (emergency)", "112"),
            call("Psikolojik Destek Hattı", "182"),
        )),
        CrisisCountry("AE", "United Arab Emirates", listOf(
            call("Mental Health Helpline (800-HOPE)", "800 4673"),
            call("Emergency", "999"),
        )),
        CrisisCountry("GB", "United Kingdom", listOf(
            call("Samaritans", "116 123"),
            sms("Shout 85258", "85258", "SHOUT", "24/7 (text SHOUT)"),
            call("Emergency services", "999"),
        )),
        CrisisCountry("US", "United States", listOf(
            call("Suicide & Crisis Lifeline", "988"),
            sms("Crisis Text Line", "741741", "HOME", "24/7 (text HOME)"),
            call("Emergency services", "911"),
        )),
    )

    private val byCode: Map<String, CrisisCountry> =
        COUNTRIES.associateBy { it.code } + (INTERNATIONAL.code to INTERNATIONAL)

    /** Exact country lookup; unknown/blank codes fall back to International. */
    fun forCountry(code: String?): CrisisCountry =
        byCode[code?.trim()?.uppercase(Locale.ROOT)] ?: INTERNATIONAL

    /**
     * Locale-picked country: device locale country first (e.g. en_IN → IN),
     * then a language-only hint for locales without a region (tr → TR,
     * pt → BR, ja → JP, ko → KR, ur → PK, ar → SA), else International.
     * Never defaults to a specific country's numbers silently — the
     * International entry says so and links the directory.
     */
    fun forLocale(locale: Locale = Locale.getDefault()): CrisisCountry {
        val rawCountry = locale.country.uppercase(Locale.ROOT)
        val country = if (rawCountry == "UK") "GB" else rawCountry
        if (country.isNotEmpty()) {
            // Present-but-unknown country -> International. Falling through
            // to a language hint would hand an Argentine user Spain's 024.
            return byCode[country] ?: INTERNATIONAL
        }
        val byLanguage = when (locale.language.lowercase(Locale.ROOT)) {
            "tr" -> "TR"; "de" -> "DE"; "fr" -> "FR"; "es" -> "ES"
            "it" -> "IT"; "nl" -> "NL"; "pt" -> "BR"; "ja" -> "JP"
            "ko" -> "KR"; "ur" -> "PK"; "ru" -> "RU"; "pl" -> "PL"
            "sv" -> "SE"; "az" -> "AZ"; "ar" -> "SA"; "hi" -> "IN"
            else -> null
        }
        return byLanguage?.let { byCode[it] } ?: INTERNATIONAL
    }

    /** Picker list: the 24 countries plus International at the end. */
    val ALL: List<CrisisCountry> get() = COUNTRIES + INTERNATIONAL
}

/**
 * Supportive crisis copy with the locale's numbers as plain text.
 * Empathy first, numbers, professional help, stay-with-you close —
 * the proven protocol structure, in our own words. This is the text
 * that should replace Logic.Crisis.RESPONSE in the chat service.
 */
fun crisisSupportText(country: CrisisCountry): String {
    val lines = country.contacts.joinToString("\n") { contact ->
        val note = when (contact.kind) {
            CrisisContactKind.SMS ->
                if (contact.smsBody.isNullOrBlank()) "text or call"
                else "text ${contact.smsBody}"
            CrisisContactKind.WEB -> "online directory"
            CrisisContactKind.CALL -> contact.available
        }
        "• ${contact.name}: ${contact.display} ($note)"
    }
    return "I'm really glad you told me, and I'm sorry you're in this much pain. " +
        "You deserve support from a person right now, not just an app.\n\n" +
        "If you might act on these thoughts, please call your local emergency number now, " +
        "or one of these lines in ${country.name} — tap a number below to call:\n" +
        "$lines\n\n" +
        "I'm not a therapist and I can't keep you safe from here, but I can stay with you " +
        "in this chat while you reach out. Is there someone nearby — a friend, family " +
        "member, or professional — you could tell how you're feeling right now?"
}
