package dev.patrickgold.florisboard.ime.keyboard3

import dev.patrickgold.florisboard.ime.keyboard3.touch.TouchModel
import dev.patrickgold.florisboard.ime.keyboard3.touch.TouchModelOptions
import dev.patrickgold.florisboard.ime.keyboard3.touch.computeTouchModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.maps.shouldContainKeys
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.k3lp.lib.meta.source.SourceFileRef
import org.k3lp.lib.meta.source.TextSourceFile
import org.k3lp.lib.text.WillRequireMigrationToRichErrors
import org.k3lp.lib.text.asK3String
import org.k3lp.model.K3CompileResult
import org.k3lp.model.K3ImpliedImports
import org.k3lp.model.K3ImportResolver
import org.k3lp.model.compileToModel
import org.k3lp.model.flick.K3FlickDirection
import org.k3lp.model.layer.K3LayerId
import java.io.File

@OptIn(WillRequireMigrationToRichErrors::class)
class RefractBoardXmlTest : FunSpec({
    test("refractboard.xml compiles cleanly, stretches full width, and resolves flicks") {
        val baseDir = File("src/main/assets/extensions/org.florisboard.k3.foundation")
        fun loadFile(relPath: String): TextSourceFile {
            val f = File(baseDir, relPath)
            return TextSourceFile(object : SourceFileRef {
                override fun toString() = relPath
            }, f.readText())
        }
        val importResolver = K3ImportResolver { path, _ ->
            val rel = "import/" + path.substringAfter("org.florisboard.k3.foundation/").removePrefix("/")
            loadFile(rel)
        }
        val impliedImports = K3ImpliedImports(
            displays = listOf("flex://org.florisboard.k3.foundation/displays-implied.xml"),
            keys = listOf("flex://org.florisboard.k3.foundation/keys-implied.xml"),
        )
        val result = loadFile("keyboard/refractboard.xml").compileToModel(importResolver, impliedImports)
        if (result !is K3CompileResult.Success) {
            val errors = result.reports.joinToString("\n") { "${it.message}: ${it.cause?.message}" }
            error("refractboard.xml failed to compile:\n$errors")
        }
        result.shouldBeInstanceOf<K3CompileResult.Success>()

        val touchModel = computeTouchModel(result.model, TouchModelOptions.Default)
        touchModel.shouldBeInstanceOf<TouchModel.Single>()
        val keyboard = touchModel.keyboard

        // Verify base, refr, refr-shift rows span full width [0f, 1f] with no side margins
        for (layerName in listOf("base", "refr", "refr-shift")) {
            val layer = keyboard.layers[K3LayerId(layerName)] ?: error("Missing layer $layerName")
            val byRow = layer.keys.groupBy { it.bounds.top }
            for ((_, rowKeys) in byRow) {
                val minX = rowKeys.minOf { it.bounds.left }
                val maxX = rowKeys.maxOf { it.bounds.right }
                minX shouldBe (0f plusOrMinus 0.001f)
                maxX shouldBe (1f plusOrMinus 0.001f)
            }
        }

        // Verify Dingul key flicks are resolved per cardinal direction
        val baseLayer = keyboard.layers[K3LayerId("base")]!!
        val giyeok = baseLayer.keys.first { it.attrs.id.value == "kr-r1c1" }
        giyeok.flickKeys.shouldContainKeys(
            K3FlickDirection.NORTH,
            K3FlickDirection.SOUTH,
            K3FlickDirection.WEST,
            K3FlickDirection.EAST,
        )
        giyeok.flickKeys[K3FlickDirection.NORTH]!!.data.output shouldBe "ㄲ".asK3String()
        giyeok.flickKeys[K3FlickDirection.SOUTH]!!.data.output shouldBe "#".asK3String()
        giyeok.flickKeys[K3FlickDirection.WEST]!!.data.output shouldBe "ㅋ".asK3String()
        giyeok.flickKeys[K3FlickDirection.EAST]!!.data.output shouldBe "ㅋ".asK3String()
        giyeok.flickHints.size shouldBe 4

        val nieun = baseLayer.keys.first { it.attrs.id.value == "kr-r1c2" }
        nieun.flickKeys[K3FlickDirection.NORTH]!!.data.output shouldBe "ㄸ".asK3String()
        nieun.flickKeys[K3FlickDirection.SOUTH]!!.data.output shouldBe "ㄷ".asK3String()
        nieun.flickKeys[K3FlickDirection.WEST]!!.data.output shouldBe "ㅌ".asK3String()
        nieun.flickKeys[K3FlickDirection.EAST]!!.data.output shouldBe "ㅌ".asK3String()

        val mieum = baseLayer.keys.first { it.attrs.id.value == "kr-r2c2" }
        mieum.flickKeys[K3FlickDirection.SOUTH]!!.data.output shouldBe "ㅂ".asK3String()
        mieum.flickKeys[K3FlickDirection.WEST]!!.data.output shouldBe "ㅍ".asK3String()
        mieum.flickKeys[K3FlickDirection.EAST]!!.data.output shouldBe "ㅍ".asK3String()
    }
})
