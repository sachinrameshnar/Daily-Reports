@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.data

import java.util.Locale

object EmployeeNameMapper {

    private data class NameMapping(
        val marathi: String,
        val english: String,
        val lookupKeys: Set<String>
    )

    private val knownMappings = listOf(
        NameMapping(
            marathi = "श्री. सचिन रमेश नर",
            english = "Mr. Sachin Ramesh Nar",
            lookupKeys = setOf(
                "श्री. सचिन रमेश नर",
                "श्री सचिन रमेश नर",
                "सचिन रमेश नर",
                "mr. sachin ramesh nar",
                "mr sachin ramesh nar",
                "sachin ramesh nar"
            )
        ),
        NameMapping(
            marathi = "श्री. राजेंद्र दत्ताराम बावकर",
            english = "Mr. Rajendra Dattaram Bavkar",
            lookupKeys = setOf(
                "श्री. राजेंद्र दत्ताराम बावकर",
                "श्री राजेंद्र दत्ताराम बावकर",
                "राजेंद्र दत्ताराम बावकर",
                "mr. rajendra dattaram bavkar",
                "mr rajendra dattaram bavkar",
                "rajendra dattaram bavkar"
            )
        ),
        NameMapping(
            marathi = "श्री. समीर अनाजी घाडी",
            english = "Mr. Sameer Anaji Ghadi",
            lookupKeys = setOf(
                "श्री. समीर अनाजी घाडी",
                "श्री समीर अनाजी घाडी",
                "समीर अनाजी घाडी",
                "mr. sameer anaji ghadi",
                "mr sameer anaji ghadi",
                "sameer anaji ghadi"
            )
        )
    )

    private fun splitBaseAndSuffix(raw: String): Pair<String, String> {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) return "" to ""
        if (cleaned.endsWith(" Weekly OFF", ignoreCase = true)) {
            val base = cleaned.dropLast(" Weekly OFF".length).trim()
            return base to " Weekly OFF"
        }
        val parenIdx = cleaned.indexOf(" (")
        if (parenIdx >= 0) {
            val base = cleaned.substring(0, parenIdx).trim()
            val suffix = cleaned.substring(parenIdx)
            return base to suffix
        }
        return cleaned to ""
    }

    private fun findMapping(baseName: String): NameMapping? {
        val normalized = baseName.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
        return knownMappings.firstOrNull { normalized in it.lookupKeys }
    }

    fun toEnglishDisplayName(rawName: String): String {
        val (base, suffix) = splitBaseAndSuffix(rawName)
        if (base.isBlank()) return rawName.trim()
        val mapped = findMapping(base)?.english ?: base
        return mapped + suffix
    }

    fun toMarathiPdfName(rawName: String): String {
        val (base, suffix) = splitBaseAndSuffix(rawName)
        if (base.isBlank()) return rawName.trim()
        val mapped = findMapping(base)?.marathi ?: when {
            base.startsWith("Mr. ", ignoreCase = true) -> "श्री. " + base.substring(4).trim()
            base.startsWith("Mr ", ignoreCase = true) -> "श्री. " + base.substring(3).trim()
            base.startsWith("Mrs. ", ignoreCase = true) -> "श्रीमती. " + base.substring(5).trim()
            base.startsWith("Mrs ", ignoreCase = true) -> "श्रीमती. " + base.substring(4).trim()
            base.startsWith("Ms. ", ignoreCase = true) -> "कु. " + base.substring(4).trim()
            base.startsWith("Ms ", ignoreCase = true) -> "कु. " + base.substring(3).trim()
            else -> base
        }
        return mapped + suffix
    }

    fun replaceNamesToMarathiInText(text: String): String {
        if (text.isBlank()) return text
        var result = text
        knownMappings.forEach { mapping ->
            mapping.lookupKeys
                .filter { it.any { ch -> ch in 'a'..'z' } }
                .sortedByDescending { it.length }
                .forEach { engVariant ->
                    result = result.replace(Regex(Regex.escape(engVariant), RegexOption.IGNORE_CASE), mapping.marathi)
                }
        }
        return result
    }

    fun matchesSamePerson(nameA: String?, nameB: String?): Boolean {
        val baseA = splitBaseAndSuffix(nameA.orEmpty()).first
        val baseB = splitBaseAndSuffix(nameB.orEmpty()).first
        if (baseA.isBlank() || baseB.isBlank()) return false

        val mapA = findMapping(baseA)
        val mapB = findMapping(baseB)
        if (mapA != null && mapB != null) {
            return mapA == mapB
        }
        if (mapA != null) {
            return mapA.marathi.contains(baseB, ignoreCase = true) ||
                mapA.english.contains(baseB, ignoreCase = true)
        }
        if (mapB != null) {
            return mapB.marathi.contains(baseA, ignoreCase = true) ||
                mapB.english.contains(baseA, ignoreCase = true)
        }
        return baseA.equals(baseB, ignoreCase = true) ||
            baseA.contains(baseB, ignoreCase = true) ||
            baseB.contains(baseA, ignoreCase = true)
    }

    fun matchesRawEntry(rawEntry: String, employeeName: String): Boolean {
        val base = rawEntry.substringBefore(" (").trim()
        return base.isNotBlank() && matchesSamePerson(base, employeeName)
    }
}
