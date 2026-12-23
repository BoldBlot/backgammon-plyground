package com.boldblot.backgammonplyground.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A view model's `init` starts coroutines on the main thread, and one that never has to wait runs right there, before
 * the properties declared further down exist. So `init`
 * comes after every property that is given a value.
 */
class ViewModelInitOrderTest {
    private val property = Regex("""^    (?:(?:private|internal|protected|override|lateinit) )*va[lr] \w+[^=]*(?:=|by ).*""")

    @Test
    fun initComesAfterTheProperties() {
        val late = mutableListOf<String>()
        var seen = 0
        for (file in File("src/main/java").walk().filter { it.extension == "kt" }) {
            val lines = file.readLines()
            for (start in lines.indices.filter { Regex("""^(?:class .*|\)) : ViewModel\(\) \{""").containsMatchIn(lines[it]) }) {
                seen++
                val end = (start + 1 until lines.size).first { lines[it] == "}" }
                val init = (start until end).firstOrNull { lines[it] == "    init {" } ?: continue
                (init until end).filter { property.matches(lines[it]) && " get() =" !in lines[it] }
                    .forEach { late += "${file.name}:${it + 1} ${lines[it].trim()}" }
            }
        }
        assertTrue("found only $seen view models", seen >= 7)
        assertTrue("declared after init:\n" + late.joinToString("\n"), late.isEmpty())
    }
}
