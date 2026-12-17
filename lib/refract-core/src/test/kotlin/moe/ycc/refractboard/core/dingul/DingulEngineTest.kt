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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import moe.ycc.refractboard.core.hangul.HangulAutomata

class DingulEngineTest : FunSpec({
    test("Dingul consonant flicks resolve tense and aspirated consonants") {
        DingulLayout.resolveFlick('ㄱ', FlickDirection.TAP) shouldBe 'ㄱ'
        DingulLayout.resolveFlick('ㄱ', FlickDirection.UP) shouldBe 'ㄲ'
        DingulLayout.resolveFlick('ㄱ', FlickDirection.LEFT) shouldBe 'ㅋ'

        DingulLayout.resolveFlick('ㅂ', FlickDirection.UP) shouldBe 'ㅃ'
        DingulLayout.resolveFlick('ㅂ', FlickDirection.LEFT) shouldBe 'ㅍ'

        DingulLayout.resolveFlick('ㄷ', FlickDirection.UP) shouldBe 'ㄸ'
        DingulLayout.resolveFlick('ㄷ', FlickDirection.LEFT) shouldBe 'ㅌ'

        DingulLayout.resolveFlick('ㅈ', FlickDirection.UP) shouldBe 'ㅉ'
        DingulLayout.resolveFlick('ㅈ', FlickDirection.LEFT) shouldBe 'ㅊ'

        DingulLayout.resolveFlick('ㅅ', FlickDirection.UP) shouldBe 'ㅆ'
    }

    test("Dingul vowel flicks resolve diphthongs and y-vowels") {
        DingulLayout.resolveFlick('ㅏ', FlickDirection.RIGHT) shouldBe 'ㅑ'
        DingulLayout.resolveFlick('ㅏ', FlickDirection.LEFT) shouldBe 'ㅐ'
        DingulLayout.resolveFlick('ㅓ', FlickDirection.LEFT) shouldBe 'ㅕ'
        DingulLayout.resolveFlick('ㅓ', FlickDirection.RIGHT) shouldBe 'ㅔ'
        DingulLayout.resolveFlick('ㅗ', FlickDirection.UP) shouldBe 'ㅛ'
        DingulLayout.resolveFlick('ㅗ', FlickDirection.RIGHT) shouldBe 'ㅘ'
        DingulLayout.resolveFlick('ㅜ', FlickDirection.DOWN) shouldBe 'ㅠ'
        DingulLayout.resolveFlick('ㅜ', FlickDirection.LEFT) shouldBe 'ㅝ'
        DingulLayout.resolveFlick('ㅡ', FlickDirection.RIGHT) shouldBe 'ㅢ'
    }

    test("HangulAutomata composes Dingul flick sequence into '굴절' and '딩굴'") {
        val guljeol = listOf('ㄱ', 'ㅜ', 'ㄹ', 'ㅈ', 'ㅓ', 'ㄹ')
            .fold("") { acc, ch -> HangulAutomata.append(acc, ch) }
        guljeol shouldBe "굴절"

        val dingul = listOf('ㄷ', 'ㅣ', 'ㅇ', 'ㄱ', 'ㅜ', 'ㄹ')
            .fold("") { acc, ch -> HangulAutomata.append(acc, ch) }
        dingul shouldBe "딩굴"
    }

    test("HangulAutomata handles compound finals, splitting, and jamo backspace") {
        val gabs = listOf('ㄱ', 'ㅏ', 'ㅂ', 'ㅅ')
            .fold("") { acc, ch -> HangulAutomata.append(acc, ch) }
        gabs shouldBe "값"

        HangulAutomata.append(gabs, 'ㅣ') shouldBe "갑시"
        HangulAutomata.backspace("값") shouldBe "갑"
        HangulAutomata.backspace("갑") shouldBe "가"
        HangulAutomata.backspace("가") shouldBe "ㄱ"
        HangulAutomata.backspace("ㄱ") shouldBe ""
    }
})
