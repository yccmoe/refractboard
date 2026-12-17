package dev.patrickgold.florisboard.ime.keyboard3

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.types.shouldBeInstanceOf
import org.k3lp.lib.meta.source.SourceFileRef
import org.k3lp.lib.meta.source.TextSourceFile
import org.k3lp.lib.text.WillRequireMigrationToRichErrors
import org.k3lp.model.K3CompileResult
import org.k3lp.model.K3ImpliedImports
import org.k3lp.model.K3ImportResolver
import org.k3lp.model.compileToModel
import java.io.File

@OptIn(WillRequireMigrationToRichErrors::class)
class RefractBoardXmlTest : FunSpec({
    test("refractboard.xml compiles cleanly with k3lp") {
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
    }
})
