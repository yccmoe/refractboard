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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import moe.ycc.refractboard.core.dingul.FlickDirection

class RefrLayoutTest : FunSpec({
    test("refr layout resolves all 12 keys (LEFT, TAP, RIGHT, DOWN)") {
        // Row 1: [~ ^ \ 1][< % > 2][_ - = 3]
        RefrLayout.resolveFlick('^', FlickDirection.LEFT) shouldBe '~'
        RefrLayout.resolveFlick('^', FlickDirection.TAP) shouldBe '^'
        RefrLayout.resolveFlick('^', FlickDirection.RIGHT) shouldBe '\\'
        RefrLayout.resolveFlick('^', FlickDirection.DOWN) shouldBe '1'

        RefrLayout.resolveFlick('%', FlickDirection.LEFT) shouldBe '<'
        RefrLayout.resolveFlick('%', FlickDirection.RIGHT) shouldBe '>'
        RefrLayout.resolveFlick('%', FlickDirection.DOWN) shouldBe '2'

        RefrLayout.resolveFlick('-', FlickDirection.LEFT) shouldBe '_'
        RefrLayout.resolveFlick('-', FlickDirection.RIGHT) shouldBe '='
        RefrLayout.resolveFlick('-', FlickDirection.DOWN) shouldBe '3'

        // Row 2: [w e r 4][y t u 5][i o p 6]
        RefrLayout.resolveFlick('e', FlickDirection.LEFT) shouldBe 'w'
        RefrLayout.resolveFlick('e', FlickDirection.TAP) shouldBe 'e'
        RefrLayout.resolveFlick('e', FlickDirection.RIGHT) shouldBe 'r'
        RefrLayout.resolveFlick('e', FlickDirection.DOWN) shouldBe '4'

        RefrLayout.resolveFlick('t', FlickDirection.LEFT) shouldBe 'y'
        RefrLayout.resolveFlick('t', FlickDirection.RIGHT) shouldBe 'u'
        RefrLayout.resolveFlick('t', FlickDirection.DOWN) shouldBe '5'

        RefrLayout.resolveFlick('o', FlickDirection.LEFT) shouldBe 'i'
        RefrLayout.resolveFlick('o', FlickDirection.RIGHT) shouldBe 'p'
        RefrLayout.resolveFlick('o', FlickDirection.DOWN) shouldBe '6'

        // Row 3: [a s d 7][f g h 8][j k l 9]
        RefrLayout.resolveFlick('s', FlickDirection.LEFT) shouldBe 'a'
        RefrLayout.resolveFlick('s', FlickDirection.RIGHT) shouldBe 'd'
        RefrLayout.resolveFlick('s', FlickDirection.DOWN) shouldBe '7'

        RefrLayout.resolveFlick('g', FlickDirection.LEFT) shouldBe 'f'
        RefrLayout.resolveFlick('g', FlickDirection.RIGHT) shouldBe 'h'
        RefrLayout.resolveFlick('g', FlickDirection.DOWN) shouldBe '8'

        RefrLayout.resolveFlick('k', FlickDirection.LEFT) shouldBe 'j'
        RefrLayout.resolveFlick('k', FlickDirection.RIGHT) shouldBe 'l'
        RefrLayout.resolveFlick('k', FlickDirection.DOWN) shouldBe '9'

        // Row 4: [q z x {][v c b 0][# n m }]
        RefrLayout.resolveFlick('z', FlickDirection.LEFT) shouldBe 'q'
        RefrLayout.resolveFlick('z', FlickDirection.RIGHT) shouldBe 'x'
        RefrLayout.resolveFlick('z', FlickDirection.DOWN) shouldBe '{'

        RefrLayout.resolveFlick('c', FlickDirection.LEFT) shouldBe 'v'
        RefrLayout.resolveFlick('c', FlickDirection.RIGHT) shouldBe 'b'
        RefrLayout.resolveFlick('c', FlickDirection.DOWN) shouldBe '0'

        RefrLayout.resolveFlick('n', FlickDirection.LEFT) shouldBe '#'
        RefrLayout.resolveFlick('n', FlickDirection.RIGHT) shouldBe 'm'
        RefrLayout.resolveFlick('n', FlickDirection.DOWN) shouldBe '}'
    }

    test("refr layout covers all 26 English letters and digits 0-9") {
        val allChars = RefrLayout.grid.flatten().flatMap { listOf(it.left, it.center, it.right, it.down) }.toSet()
        ('a'..'z').all { it in allChars } shouldBe true
        ('0'..'9').all { it in allChars } shouldBe true
    }

    test("refr layout supports shifted uppercase output") {
        RefrLayout.resolveFlick('e', FlickDirection.LEFT, shifted = true) shouldBe 'W'
        RefrLayout.resolveFlick('e', FlickDirection.TAP, shifted = true) shouldBe 'E'
        RefrLayout.resolveFlick('e', FlickDirection.RIGHT, shifted = true) shouldBe 'R'
        RefrLayout.resolveFlick('e', FlickDirection.DOWN, shifted = true) shouldBe '4'
    }
})
