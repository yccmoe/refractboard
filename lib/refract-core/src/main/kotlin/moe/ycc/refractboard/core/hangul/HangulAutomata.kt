/*
 * Copyright (C) 2026 RefractBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package moe.ycc.refractboard.core.hangul

/**
 * Pure Kotlin Hangul syllable composition engine (초성/중성/종성 조합, 겹받침/이중모음, 자소 단위 백스페이스).
 * Designed to be KMP-compatible for future iOS/ESP32 ports.
 */
object HangulAutomata {
    private const val HANGUL_BASE = 0xAC00
    private const val HANGUL_END = 0xD7A3

    private const val INITIALS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private const val MEDIALS = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
    private const val FINALS = "_ㄱㄲㄳㄴㄵㄶㄷㄹㄺㄻㄼㄽㄾㄿㅀㅁㅂㅄㅅㅆㅇㅈㅊㅋㅌㅍㅎ"

    private val compoundMedials = mapOf(
        ('ㅗ' to 'ㅏ') to 'ㅘ',
        ('ㅗ' to 'ㅐ') to 'ㅙ',
        ('ㅗ' to 'ㅣ') to 'ㅚ',
        ('ㅜ' to 'ㅓ') to 'ㅝ',
        ('ㅜ' to 'ㅔ') to 'ㅞ',
        ('ㅜ' to 'ㅣ') to 'ㅟ',
        ('ㅡ' to 'ㅣ') to 'ㅢ',
    )

    private val compoundMedialsRev = compoundMedials.entries.associate { (k, v) -> v to k }

    private val compoundFinals = mapOf(
        ('ㄱ' to 'ㅅ') to 'ㄳ',
        ('ㄴ' to 'ㅈ') to 'ㄵ',
        ('ㄴ' to 'ㅎ') to 'ㄶ',
        ('ㄹ' to 'ㄱ') to 'ㄺ',
        ('ㄹ' to 'ㅁ') to 'ㄻ',
        ('ㄹ' to 'ㅂ') to 'ㄼ',
        ('ㄹ' to 'ㅅ') to 'ㄽ',
        ('ㄹ' to 'ㅌ') to 'ㄾ',
        ('ㄹ' to 'ㅍ') to 'ㄿ',
        ('ㄹ' to 'ㅎ') to 'ㅀ',
        ('ㅂ' to 'ㅅ') to 'ㅄ',
    )

    private val compoundFinalsRev = compoundFinals.entries.associate { (k, v) -> v to k }

    private fun composeSyllable(ini: Int, med: Int, fin: Int): Char {
        return (HANGUL_BASE + ini * 588 + med * 28 + fin).toChar()
    }

    /**
     * Appends a single Jamo character [jamo] to [text] and returns the updated string.
     */
    fun append(text: String, jamo: Char): String {
        if (text.isEmpty()) return jamo.toString()
        val last = text.last()
        val prefix = text.dropLast(1)

        // Case 1: Initial consonant + medial vowel -> syllable
        val lastIni = INITIALS.indexOf(last)
        val medIdx = MEDIALS.indexOf(jamo)
        if (lastIni >= 0 && medIdx >= 0) {
            return prefix + composeSyllable(lastIni, medIdx, 0)
        }

        // Case 2: Existing Hangul syllable
        if (last.code in HANGUL_BASE..HANGUL_END) {
            val offset = last.code - HANGUL_BASE
            val ini = offset / 588
            val med = (offset % 588) / 28
            val fin = offset % 28

            // 2a. No final consonant + new vowel -> try compound medial
            if (fin == 0 && medIdx >= 0) {
                val combinedMed = compoundMedials[MEDIALS[med] to jamo]
                if (combinedMed != null) {
                    return prefix + composeSyllable(ini, MEDIALS.indexOf(combinedMed), 0)
                }
            }

            // 2b. No final consonant + new final consonant -> attach final
            if (fin == 0 && jamo != '_') {
                val finIdx = FINALS.indexOf(jamo)
                if (finIdx > 0) {
                    return prefix + composeSyllable(ini, med, finIdx)
                }
            }

            // 2c. Existing final consonant + new consonant -> try compound final
            if (fin > 0 && jamo != '_') {
                val combinedFin = compoundFinals[FINALS[fin] to jamo]
                if (combinedFin != null) {
                    return prefix + composeSyllable(ini, med, FINALS.indexOf(combinedFin))
                }
            }

            // 2d. Existing final consonant + new vowel -> split final to next syllable's initial
            if (fin > 0 && medIdx >= 0) {
                val finChar = FINALS[fin]
                val split = compoundFinalsRev[finChar]
                return if (split != null) {
                    val (firstFin, secondIni) = split
                    val prevSyllable = composeSyllable(ini, med, FINALS.indexOf(firstFin))
                    val nextSyllable = composeSyllable(INITIALS.indexOf(secondIni), medIdx, 0)
                    "$prefix$prevSyllable$nextSyllable"
                } else {
                    val prevSyllable = composeSyllable(ini, med, 0)
                    val nextSyllable = composeSyllable(INITIALS.indexOf(finChar), medIdx, 0)
                    "$prefix$prevSyllable$nextSyllable"
                }
            }
        }

        // Case 3: Standalone compound medial or compound final
        val standaloneMed = compoundMedials[last to jamo]
        if (standaloneMed != null) return prefix + standaloneMed
        val standaloneFin = compoundFinals[last to jamo]
        if (standaloneFin != null) return prefix + standaloneFin

        return text + jamo
    }

    /**
     * Deletes one Jamo unit from the end of [text] (e.g., '값' -> '갑' -> '가' -> 'ㄱ' -> '').
     */
    fun backspace(text: String): String {
        if (text.isEmpty()) return text
        val last = text.last()
        val prefix = text.dropLast(1)

        if (last.code in HANGUL_BASE..HANGUL_END) {
            val offset = last.code - HANGUL_BASE
            val ini = offset / 588
            val med = (offset % 588) / 28
            val fin = offset % 28

            if (fin > 0) {
                val splitFin = compoundFinalsRev[FINALS[fin]]
                return if (splitFin != null) {
                    prefix + composeSyllable(ini, med, FINALS.indexOf(splitFin.first))
                } else {
                    prefix + composeSyllable(ini, med, 0)
                }
            }

            val splitMed = compoundMedialsRev[MEDIALS[med]]
            if (splitMed != null) {
                return prefix + composeSyllable(ini, MEDIALS.indexOf(splitMed.first), 0)
            }

            return prefix + INITIALS[ini]
        }

        return prefix
    }
}
