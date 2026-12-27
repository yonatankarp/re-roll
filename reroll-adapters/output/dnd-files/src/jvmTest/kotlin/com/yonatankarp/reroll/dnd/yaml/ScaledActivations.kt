package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml

/** An activation as the content holds it, a step, how many times it is taken, and the activation it grows into. */
class ScalingCase(val activation: Yaml.Mapping, val step: Yaml.Mapping, val times: Double, val grown: Yaml)

// The recorded cases, by what each scales.
private val CASES: Yaml.Mapping by lazy {
    val text = requireNotNull(object {}.javaClass.getResource("/scaled-activations.json")) { "No scaled activations" }.readText()
    requireNotNull(readYaml(text) as? Yaml.Mapping) { "Scaled activations are not a map" }
}

/** The recorded case of [name], as "fireball two levels up". */
fun aScalingCase(name: String): ScalingCase {
    val case = requireNotNull(CASES[name] as? Yaml.Mapping) { "No scaling case $name" }
    return ScalingCase(
        requireNotNull(case["activation"] as? Yaml.Mapping),
        requireNotNull(case["step"] as? Yaml.Mapping),
        requireNotNull((case["times"] as? Yaml.Number)?.value),
        requireNotNull(case["out"]),
    )
}

/** The [case]'s activation scaled by its step. */
fun scaled(case: ScalingCase): String = shown(scaleActivation(case.activation, case.step, case.times))

/** A content tree written out with its keys in order, so two trees compare by what they hold and where. */
fun shown(yaml: Yaml?): String = when (yaml) {
    is Yaml.Mapping -> yaml.entries.joinToString(", ", "{", "}") { (key, value) -> "$key: ${shown(value)}" }
    is Yaml.Sequence -> yaml.items.joinToString(", ", "[", "]") { shown(it) }
    is Yaml.Text -> "\"${yaml.text}\""
    is Yaml.Number -> yaml.value.toString()
    is Yaml.TrueOrFalse -> yaml.value.toString()
    Yaml.Nothing, null -> "null"
}
