package com.yonatankarp.reroll.desktop

/**
 * What a form is filled with: each text field's words by the field's name ([text]), and the names of the check boxes
 * ticked ([ticked]). A field not named is left as the form has it.
 */
data class FormFields(val text: Map<String, String>, val ticked: Set<String>)
