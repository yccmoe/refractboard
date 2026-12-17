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

package moe.ycc.refractboard.core.dingul

/**
 * Data-driven flick mapping for the Korean Dingul (딩굴) keyboard layout.
 *
 * Design:
 * - Consonants (Row 1):
 *   - Tap: base consonant (ㅂ, ㅈ, ㄷ, ㄱ, ㅅ)
 *   - Up / Down: tense consonant (ㅃ, ㅉ, ㄸ, ㄲ, ㅆ)
 *   - Left / Right: aspirated consonant (ㅍ, ㅊ, ㅌ, ㅋ)
 * - Consonants (Row 2): ㅁ, ㄴ, ㅇ, ㄹ, ㅎ
 * - Vowels (Row 3):
 *   - ㅗ: Up=ㅛ, Right=ㅘ, Down=ㅚ, UpRight=ㅙ
 *   - ㅓ: Left=ㅕ, Right=ㅔ, Up=ㅖ
 *   - ㅏ: Right=ㅑ, Left=ㅐ, Up=ㅒ
 *   - ㅜ: Down=ㅠ, Left=ㅝ, Up=ㅟ, DownLeft=ㅞ
 *   - ㅡ: Right=ㅢ, Down=ㅣ
 *   - ㅣ: Tap=ㅣ
 */
object DingulLayout {
    const val LAYOUT_ID = "korean_dingul"
    const val LAYOUT_NAME = "굴절"

    private val flickTable: Map<Char, Map<FlickDirection, Char>> = mapOf(
        // Row 1: Consonants with tense (↑/↓) and aspirated (←/→) flicks
        'ㅂ' to mapOf(
            FlickDirection.TAP to 'ㅂ',
            FlickDirection.UP to 'ㅃ',
            FlickDirection.DOWN to 'ㅃ',
            FlickDirection.LEFT to 'ㅍ',
            FlickDirection.RIGHT to 'ㅍ',
        ),
        'ㅈ' to mapOf(
            FlickDirection.TAP to 'ㅈ',
            FlickDirection.UP to 'ㅉ',
            FlickDirection.DOWN to 'ㅉ',
            FlickDirection.LEFT to 'ㅊ',
            FlickDirection.RIGHT to 'ㅊ',
        ),
        'ㄷ' to mapOf(
            FlickDirection.TAP to 'ㄷ',
            FlickDirection.UP to 'ㄸ',
            FlickDirection.DOWN to 'ㄸ',
            FlickDirection.LEFT to 'ㅌ',
            FlickDirection.RIGHT to 'ㅌ',
        ),
        'ㄱ' to mapOf(
            FlickDirection.TAP to 'ㄱ',
            FlickDirection.UP to 'ㄲ',
            FlickDirection.DOWN to 'ㄲ',
            FlickDirection.LEFT to 'ㅋ',
            FlickDirection.RIGHT to 'ㅋ',
        ),
        'ㅅ' to mapOf(
            FlickDirection.TAP to 'ㅅ',
            FlickDirection.UP to 'ㅆ',
            FlickDirection.DOWN to 'ㅆ',
        ),

        // Row 2: Base consonants
        'ㅁ' to mapOf(FlickDirection.TAP to 'ㅁ'),
        'ㄴ' to mapOf(FlickDirection.TAP to 'ㄴ'),
        'ㅇ' to mapOf(
            FlickDirection.TAP to 'ㅇ',
            FlickDirection.UP to 'ㅎ',
        ),
        'ㄹ' to mapOf(FlickDirection.TAP to 'ㄹ'),
        'ㅎ' to mapOf(FlickDirection.TAP to 'ㅎ'),

        // Row 3: Vowels with directional flicks
        'ㅗ' to mapOf(
            FlickDirection.TAP to 'ㅗ',
            FlickDirection.UP to 'ㅛ',
            FlickDirection.RIGHT to 'ㅘ',
            FlickDirection.DOWN to 'ㅚ',
            FlickDirection.UP_RIGHT to 'ㅙ',
        ),
        'ㅓ' to mapOf(
            FlickDirection.TAP to 'ㅓ',
            FlickDirection.LEFT to 'ㅕ',
            FlickDirection.RIGHT to 'ㅔ',
            FlickDirection.UP to 'ㅖ',
        ),
        'ㅏ' to mapOf(
            FlickDirection.TAP to 'ㅏ',
            FlickDirection.RIGHT to 'ㅑ',
            FlickDirection.LEFT to 'ㅐ',
            FlickDirection.UP to 'ㅒ',
        ),
        'ㅜ' to mapOf(
            FlickDirection.TAP to 'ㅜ',
            FlickDirection.DOWN to 'ㅠ',
            FlickDirection.LEFT to 'ㅝ',
            FlickDirection.UP to 'ㅟ',
            FlickDirection.DOWN_LEFT to 'ㅞ',
        ),
        'ㅡ' to mapOf(
            FlickDirection.TAP to 'ㅡ',
            FlickDirection.RIGHT to 'ㅢ',
            FlickDirection.DOWN to 'ㅣ',
        ),
        'ㅣ' to mapOf(
            FlickDirection.TAP to 'ㅣ',
        ),
    )

    /**
     * Resolves a base Dingul key + [FlickDirection] to the output Hangul Jamo character.
     * Returns null if [baseChar] is not a Dingul key or has no mapping for [direction].
     */
    fun resolveFlick(baseChar: Char, direction: FlickDirection): Char? {
        return flickTable[baseChar]?.get(direction)
    }

    /**
     * Returns true if [baseChar] is a registered Dingul key with at least one flick mapping.
     */
    fun isDingulKey(baseChar: Char): Boolean {
        return flickTable.containsKey(baseChar)
    }
}
