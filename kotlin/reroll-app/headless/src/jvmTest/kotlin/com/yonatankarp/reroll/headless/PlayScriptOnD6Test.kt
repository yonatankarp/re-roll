package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.blackbox.PlayCommandLine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// Every d6 case, played as a script from the input over the d6 packs, writes each screen and each listing of the saves
// as the case recorded it: the script's lines speak the black-box contract.
class PlayScriptOnD6Test {
    @Test
    fun `every d6 case played as a script writes the screens and listings it recorded`() {
        // Given
        val cases = corpus.filter { it.pack == "d6" }.map { listed ->
            listed.name to Json.parseToJsonElement(repository.resolve("kotlin/testing/blackbox/cases/d6/${listed.adventure}/${listed.name}.json").readText()).jsonObject
        }
        val expected = cases.map { (name, case) -> name to case.steps.map { it.recordedScreen to it["saves"] } }

        // When
        val actual = cases.map { (name, case) ->
            name to case.playedOnD6().lines.zip(case.steps) { line, step -> line.screen to line["result"]?.takeIf { step["saves"] != null } }
        }

        // Then
        assertEquals(expected, actual)
    }

    /** This case's commands after its start played as a script from the input over the d6 packs, started as it starts. */
    private fun JsonObject.playedOnD6(): Written {
        val start = steps.first().getValue("command").jsonObject.getValue("start").jsonObject
        val difficulty = (start["settings"] as? JsonObject)?.get("difficulty")?.jsonPrimitive?.content
        val args = listOfNotNull(start.getValue("adventure").jsonPrimitive.content, "--seed=${start.getValue("seed").jsonPrimitive.content}", difficulty?.let { "--difficulty=$it" }, "--script=-")
        val content = theD6Packs()
        val saves = Files.createTempDirectory("saves")
        val out = StringBuilder()
        val code = PlayCommandLine(ListAdventuresService(content), { blackBox(content, saves) }, { error("No case restarts without a seed") }, { error("No file is read") })
            .run(args, scriptLines.asSequence(), { out.append(it) }, { out.append("error: $it\n") })
        return Written(out.toString(), code)
    }
}
