package com.yonatankarp.reroll.tools.architecture

import com.yonatankarp.reroll.tools.architecture.tavern.Ale
import com.yonatankarp.reroll.tools.architecture.tavern.Bench
import com.yonatankarp.reroll.tools.architecture.tavern.Exchange
import com.yonatankarp.reroll.tools.architecture.tavern.GoldExchange
import com.yonatankarp.reroll.tools.architecture.tavern.Menu
import com.yonatankarp.reroll.tools.architecture.tavern.Patron
import com.yonatankarp.reroll.tools.architecture.tavern.Recipe
import com.yonatankarp.reroll.tools.architecture.tavern.Tavern
import com.yonatankarp.reroll.tools.architecture.tavern.Tray
import com.yonatankarp.reroll.tools.architecture.tavern.Weather
import kotlin.reflect.KVisibility
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import com.yonatankarp.reroll.tools.architecture.tavern.cellar.Barrel as CellarBarrel
import com.yonatankarp.reroll.tools.architecture.tavern.yard.Barrel as YardBarrel

class ClassDiagramTest {
    @Test
    fun `a sealed interface is drawn with each of its variants implementing it`() {
        // Given
        val classes = listOf(Weather::class, Weather.Clear::class, Weather.Rain::class)
        val expected = """
            classDiagram
                class `Weather` {
                    <<sealed interface>>
                }
                class `Weather.Clear` {
                    <<object>>
                }
                class `Weather.Rain` {
                    +inches: Int
                }
                `Weather` <|.. `Weather.Clear`
                `Weather` <|.. `Weather.Rain`
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a generic interface keeps the variance and bound of each parameter`() {
        // Given
        val classes = listOf(Exchange::class)
        val expected = """
            classDiagram
                class `Exchange`~in Paid : Comparable#lt;Paid#gt;, out Change : Coin~ {
                    <<interface>>
                    +trade(paid: Paid)* List#lt;Change#gt;
                }
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a type parameter with no bound is drawn without one`() {
        // Given
        val classes = listOf(Tray::class)
        val expected = """
            classDiagram
                class `Tray`~Dish~ {
                    +dishes: List#lt;Dish#gt;
                }
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a star projection is drawn as a star`() {
        // Given
        val classes = listOf(Bench::class)
        val expected = """
            classDiagram
                class `Bench` {
                    +tray: Tray#lt;*#gt;
                }
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an implementation is labelled with the type arguments it binds`() {
        // Given
        val classes = listOf(Exchange::class, GoldExchange::class)
        val expected = """
            classDiagram
                class `Exchange`~in Paid : Comparable#lt;Paid#gt;, out Change : Coin~ {
                    <<interface>>
                    +trade(paid: Paid)* List#lt;Change#gt;
                }
                class `GoldExchange` {
                    +trade(paid: Gold) List#lt;Gold#gt;
                }
                `Exchange` <|.. `GoldExchange` : Exchange#lt;Gold, Gold#gt;
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a nested value class is folded into its owners box`() {
        // Given
        val classes = listOf(Tavern::class, Tavern.Id::class, Tavern.Room::class)
        val folding = Settings(foldValueClasses = true)
        val expected = """
            classDiagram
                class `Tavern` {
                    value Id(number: Int)
                    +id: Tavern.Id
                    +rooms: List#lt;Tavern.Room#gt;
                }
                class `Tavern.Room` {
                    +beds: Int
                }
                `Tavern` *-- `Tavern.Room` : rooms
        """.trimIndent()

        // When
        val actual = classDiagram(classes, folding)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a property holding a folded id refers by id to the ids owner`() {
        // Given
        val classes = listOf(Patron::class, Tavern::class, Tavern.Id::class, Tavern.Room::class)
        val folding = Settings(foldValueClasses = true)
        val expected = """
            classDiagram
                class `Patron` {
                    +favourite: Tavern.Id
                }
                class `Tavern` {
                    value Id(number: Int)
                    +id: Tavern.Id
                    +rooms: List#lt;Tavern.Room#gt;
                }
                class `Tavern.Room` {
                    +beds: Int
                }
                `Patron` ..> `Tavern` : favourite
                `Tavern` *-- `Tavern.Room` : rooms
        """.trimIndent()

        // When
        val actual = classDiagram(classes, folding)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without folding a nested value class is a box of its own that its owner owns`() {
        // Given
        val classes = listOf(Tavern::class, Tavern.Id::class, Tavern.Room::class)
        val expected = """
            classDiagram
                class `Tavern` {
                    +id: Tavern.Id
                    +rooms: List#lt;Tavern.Room#gt;
                }
                class `Tavern.Id` {
                    <<value>>
                    +equals(other: Any?) Boolean
                    +hashCode() Int
                    -number: Int
                    +toString() String
                }
                class `Tavern.Room` {
                    +beds: Int
                }
                `Tavern` *-- `Tavern.Id` : id
                `Tavern` *-- `Tavern.Room` : rooms
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hidden members are left out`() {
        // Given
        val classes = listOf(Recipe::class)
        val compilerWritten =
            listOf("copy\\(.*", "component\\d+\\(\\): .*", "equals\\(.*", "hashCode\\(.*", "toString\\(.*")
        val settings = Settings(
            hiddenMembers = compilerWritten.map(::Regex),
            hiddenVisibilities = setOf(KVisibility.PRIVATE),
        )
        val expected = """
            classDiagram
                class `Recipe` {
                    <<data>>
                    +dish: String
                    +of(dish: String)$ Recipe
                }
        """.trimIndent()

        // When
        val actual = classDiagram(classes, settings)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companions members are drawn as static members of its owner`() {
        // Given
        val classes = listOf(Menu::class)
        val expected = """
            classDiagram
                class `Menu` {
                    +ofTheDay()$ Menu
                }
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every member is drawn when nothing is hidden`() {
        // Given
        val classes = listOf(Recipe::class)
        val expected = """
            classDiagram
                class `Recipe` {
                    <<data>>
                    +component1() String
                    +copy(dish: String) Recipe
                    +dish: String
                    +equals(other: Any?) Boolean
                    +hashCode() Int
                    +of(dish: String)$ Recipe
                    -secret() String
                    +toString() String
                }
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enum lists its entries in the order they are declared`() {
        // Given
        val classes = listOf(Ale::class)
        val expected = """
            classDiagram
                class `Ale` {
                    <<enum>>
                    Pale
                    Stout
                    +entries: EnumEntries#lt;Ale#gt;
                    +valueOf(value: String) Ale
                    +values() Array#lt;Ale#gt;
                }
        """.trimIndent()

        // When
        val actual = classDiagram(classes, Settings())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two classes that would be drawn as one box are refused`() {
        // Given
        val classes = listOf(CellarBarrel::class, YardBarrel::class)
        val barrels = "${CellarBarrel::class.qualifiedName}, ${YardBarrel::class.qualifiedName}"
        val expected = "These would share a box: [[$barrels]]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { classDiagram(classes, Settings()) }.message

        // Then
        assertEquals(expected, actual)
    }
}
