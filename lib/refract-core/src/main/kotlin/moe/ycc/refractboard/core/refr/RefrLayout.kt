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

package moe.ycc.refractboard.core.refr

import moe.ycc.refractboard.core.dingul.FlickDirection

/**
 * Data-driven flick mapping for the English "refr" (WERTY-based 3x4) keyboard layout.
 *
 * Each key maps (LEFT, TAP, RIGHT, DOWN):
 * - Row 1: [~ ^ \ 1]  [< % > 2]  [_ - = 3]
 * - Row 2: [w e r 4]  [y t u 5]  [i o p 6]
 * - Row 3: [a s d 7]  [f g h 8]  [j k l 9]
 * - Row 4: [q z x {]  [v c b 0]  [# n m }]
 */
object RefrLayout {
    const val LAYOUT_ID = "english_refr"
    const val LAYOUT_NAME = "refr"

    data class KeySpec(
        val left: Char,
        val center: Char,
        val right: Char,
        val down: Char,
    )

    val grid: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec(left = '~', center = '^', right = '\\', down = '1'),
            KeySpec(left = '<', center = '%', right = '>', down = '2'),
            KeySpec(left = '_', center = '-', right = '=', down = '3'),
        ),
        listOf(
            KeySpec(left = 'w', center = 'e', right = 'r', down = '4'),
            KeySpec(left = 'y', center = 't', right = 'u', down = '5'),
            KeySpec(left = 'i', center = 'o', right = 'p', down = '6'),
        ),
        listOf(
            KeySpec(left = 'a', center = 's', right = 'd', down = '7'),
            KeySpec(left = 'f', center = 'g', right = 'h', down = '8'),
            KeySpec(left = 'j', center = 'k', right = 'l', down = '9'),
        ),
        listOf(
            KeySpec(left = 'q', center = 'z', right = 'x', down = '{'),
            KeySpec(left = 'v', center = 'c', right = 'b', down = '0'),
            KeySpec(left = '#', center = 'n', right = 'm', down = '}'),
        ),
    )

    private val flickTable: Map<Char, Map<FlickDirection, Char>> = grid.flatten().associate { spec ->
        spec.center to mapOf(
            FlickDirection.LEFT to spec.left,
            FlickDirection.TAP to spec.center,
            FlickDirection.RIGHT to spec.right,
            FlickDirection.DOWN to spec.down,
        )
    }

    /**
     * Resolves a base refr key ([baseChar], case-insensitive) + [FlickDirection] to the output character.
     * If [shifted] is true, letters are returned in uppercase.
     */
    fun resolveFlick(baseChar: Char, direction: FlickDirection, shifted: Boolean = false): Char? {
        val resolved = flickTable[baseChar.lowercaseChar()]?.get(direction) ?: return null
        return if (shifted && resolved.isLetter()) resolved.uppercaseChar() else resolved
    }

    fun isRefrKey(baseChar: Char): Boolean {
        return flickTable.containsKey(baseChar.lowercaseChar())
    }
}
