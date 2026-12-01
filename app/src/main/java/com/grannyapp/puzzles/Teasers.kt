package com.grannyapp.puzzles

import java.time.LocalDate
import kotlin.random.Random

/** One gentle puzzle a day: a quiz question, a word to unscramble, or a crossword clue. */
sealed class Teaser {
    abstract val kind: String

    data class Quiz(val question: String, val options: List<String>, val answer: Int, val fact: String) : Teaser() {
        override val kind = "Quiz question"
    }

    data class Anagram(val word: String, val hint: String) : Teaser() {
        override val kind = "Unscramble the word"
    }

    data class Clue(val clue: String, val word: String) : Teaser() {
        override val kind = "Crossword clue"
    }
}

val QUIZ = listOf(
    Teaser.Quiz("What is a baby hedgehog called?", listOf("A hoglet", "A kitten", "A pup"), 0, "Hoglets are born in summer, and they're blind at first."),
    Teaser.Quiz("Which tree do conkers come from?", listOf("Oak", "Horse chestnut", "Sycamore"), 1, "Conkers are the seeds of the horse chestnut."),
    Teaser.Quiz("Which tree do acorns come from?", listOf("Ash", "Beech", "Oak"), 2, "A big oak can drop thousands of acorns in a good year."),
    Teaser.Quiz("Which is the smallest bird in Britain?", listOf("Wren", "Goldcrest", "Blue tit"), 1, "A goldcrest weighs about the same as a 20p coin."),
    Teaser.Quiz("Which river flows through Preston?", listOf("The Ribble", "The Lune", "The Wyre"), 0, "The Ribble runs from the Yorkshire Dales to the sea near Lytham."),
    Teaser.Quiz("Pendle Hill is famous for which trials of 1612?", listOf("The Pendle witches", "The Luddites", "The Chartists"), 0, "The trials were held at Lancaster Castle."),
    Teaser.Quiz("Which flower's name comes from \"day's eye\"?", listOf("Daisy", "Daffodil", "Dahlia"), 0, "Daisies open in the morning and close at night."),
    Teaser.Quiz("Which month has the shortest day of the year?", listOf("November", "December", "January"), 1, "It's around 21 December."),
    Teaser.Quiz("What do Eccles cakes have inside?", listOf("Raisins and nuts", "Currants", "Apple"), 1, "Eccles is near Manchester, and the cakes have been made there for over 200 years."),
    Teaser.Quiz("How many legs does a spider have?", listOf("Six", "Eight", "Ten"), 1, "Insects have six legs; spiders aren't insects."),
    Teaser.Quiz("Which bird lays its eggs in other birds' nests?", listOf("Cuckoo", "Magpie", "Swallow"), 0, "Meadow pipits often raise young cuckoos on the moors."),
    Teaser.Quiz("Longridge Fell is part of which beautiful area?", listOf("The Lake District", "The Forest of Bowland", "The Peak District"), 1, "The Forest of Bowland has very few trees: \"forest\" meant a royal hunting ground."),
    Teaser.Quiz("What colour are the berries on holly?", listOf("Red", "Black", "White"), 0, "Only female holly trees grow berries."),
    Teaser.Quiz("Which of these is a root vegetable?", listOf("Courgette", "Parsnip", "Runner bean"), 1, "Parsnips taste sweeter after a frost."),
    Teaser.Quiz("Which bonfire-night cake is made with oatmeal and treacle?", listOf("Parkin", "Simnel cake", "Battenberg"), 0, "Parkin is eaten all over Lancashire and Yorkshire around 5 November."),
    Teaser.Quiz("What is a group of crows called?", listOf("A parliament", "A murder", "A charm"), 1, "A parliament is owls, and a charm is goldfinches."),
    Teaser.Quiz("What do caterpillars turn into?", listOf("Beetles", "Butterflies and moths", "Bees"), 1, "Most caterpillars in British gardens are moths, not butterflies."),
    Teaser.Quiz("Which gas do plants take in from the air?", listOf("Oxygen", "Carbon dioxide", "Nitrogen"), 1, "And they give out oxygen for us."),
    Teaser.Quiz("Which seaside town has a tower built in 1894?", listOf("Morecambe", "Blackpool", "Southport"), 1, "Blackpool Tower is 158 metres tall."),
    Teaser.Quiz("Which county is the red rose the emblem of?", listOf("Yorkshire", "Lancashire", "Cumbria"), 1, "Yorkshire's is the white rose."),
    Teaser.Quiz("Which garden bird has a black cap and a pinky chest?", listOf("Bullfinch", "Robin", "Chaffinch"), 0, "The male bullfinch is the pink one; the female is more brown."),
    Teaser.Quiz("Which of these flowers comes up from a bulb?", listOf("Tulip", "Sweet pea", "Sunflower"), 0, "Plant tulip bulbs in November to stop tulip fire disease."),
    Teaser.Quiz("Which herb is used to make mint sauce?", listOf("Mint", "Parsley", "Sage"), 0, "A trick question to keep you on your toes!"),
    Teaser.Quiz("How many stitches in a row is a \"tension square\" usually measured over?", listOf("10cm", "1 inch", "1 metre"), 0, "Patterns give the number of stitches and rows to 10cm."),
)

val ANAGRAMS = listOf(
    Teaser.Anagram("ROBIN", "A garden bird with a red breast"),
    Teaser.Anagram("TULIP", "A spring flower from a bulb"),
    Teaser.Anagram("DAISY", "A little white flower on the lawn"),
    Teaser.Anagram("SCONE", "Eaten with jam and cream"),
    Teaser.Anagram("TEAPOT", "It has a spout and a lid"),
    Teaser.Anagram("GARDEN", "Where the lawn is"),
    Teaser.Anagram("RHUBARB", "Pink stalks for a crumble"),
    Teaser.Anagram("PARSNIP", "A creamy root vegetable"),
    Teaser.Anagram("HEDGEHOG", "A prickly night-time visitor"),
    Teaser.Anagram("SNOWDROP", "The first white flower of the year"),
    Teaser.Anagram("BLUEBELL", "Carpets the woods in May"),
    Teaser.Anagram("CROCHET", "Made with a hook and wool"),
    Teaser.Anagram("LAVENDER", "A purple, sweet-smelling herb"),
    Teaser.Anagram("PRIMROSE", "A pale yellow spring flower"),
    Teaser.Anagram("BLACKBIRD", "It sings from rooftops at dusk"),
    Teaser.Anagram("SPARROW", "A small brown chirpy bird"),
    Teaser.Anagram("BUTTERCUP", "Hold it under your chin"),
    Teaser.Anagram("WHEELBARROW", "One wheel, two handles"),
    Teaser.Anagram("KNITTING", "Two needles and a ball of wool"),
    Teaser.Anagram("CARDIGAN", "A woolly that buttons up"),
)

val CLUES = listOf(
    Teaser.Clue("Sweet spread made from fruit and sugar", "JAM"),
    Teaser.Clue("You cut it with a mower", "LAWN"),
    Teaser.Clue("Frozen rain that falls in little balls", "HAIL"),
    Teaser.Clue("A hot drink with milk, often at four o'clock", "TEA"),
    Teaser.Clue("A tall, thin, green vegetable that grows in spring", "ASPARAGUS"),
    Teaser.Clue("Opposite of sunrise", "SUNSET"),
    Teaser.Clue("Colourful arch in the sky after rain", "RAINBOW"),
    Teaser.Clue("A wiggly friend of the gardener, living in the soil", "WORM"),
    Teaser.Clue("A bird that says \"twit-twoo\"", "OWL"),
    Teaser.Clue("A bee makes it", "HONEY"),
    Teaser.Clue("Season when leaves fall", "AUTUMN"),
    Teaser.Clue("Dried grapes in a fruit cake", "RAISINS"),
    Teaser.Clue("Fruit for a crumble that grows on trees in an orchard", "APPLE"),
    Teaser.Clue("A thick, warm, woolly thing worn round your neck", "SCARF"),
    Teaser.Clue("A tool for digging, with a flat blade", "SPADE"),
    Teaser.Clue("A slimy garden pest with no shell", "SLUG"),
    Teaser.Clue("A big hill, like Longridge's", "FELL"),
    Teaser.Clue("Lancashire dish of lamb with sliced potatoes on top", "HOTPOT"),
    Teaser.Clue("A small round cake, often eaten toasted with butter", "CRUMPET"),
    Teaser.Clue("You cross it on the way over a river", "BRIDGE"),
)

object Teasers {
    /** The same puzzle all day; the type changes each day. */
    fun forDate(date: LocalDate, extra: Int = 0): Teaser {
        val n = date.toEpochDay() + extra
        val round = Math.floorDiv(n, 3L)
        return when (Math.floorMod(n, 3L).toInt()) {
            0 -> QUIZ[Math.floorMod(round, QUIZ.size.toLong()).toInt()]
            1 -> ANAGRAMS[Math.floorMod(round, ANAGRAMS.size.toLong()).toInt()]
            else -> CLUES[Math.floorMod(round, CLUES.size.toLong()).toInt()]
        }
    }

    /** Jumbles a word the same way every time, never leaving it as it was. */
    fun scramble(word: String): String {
        if (word.length < 2 || word.toSet().size == 1) return word
        var seed = word.hashCode()
        while (true) {
            val s = word.toList().shuffled(Random(seed)).joinToString("")
            if (s != word) return s
            seed++
        }
    }

    fun matches(guess: String, answer: String): Boolean =
        guess.uppercase().filter { it.isLetter() } == answer.uppercase().filter { it.isLetter() }

    /** The word with the first [revealed] letters showing, the rest as gaps: "RO _ _ _". */
    fun pattern(word: String, revealed: Int): String =
        word.mapIndexed { i, c -> if (i < revealed) c.toString() else "_" }.joinToString(" ")

    /** Days in a row she's solved one, counting back from today (or yesterday, if not done yet today). */
    fun streak(done: Set<String>, today: LocalDate): Int {
        var d = if (today.toString() in done) today else today.minusDays(1)
        var n = 0
        while (d.toString() in done) { n++; d = d.minusDays(1) }
        return n
    }

    fun answerOf(t: Teaser): String = when (t) {
        is Teaser.Quiz -> t.options[t.answer]
        is Teaser.Anagram -> t.word
        is Teaser.Clue -> t.word
    }

    /** Words for Read it to me. */
    fun speech(t: Teaser): String = when (t) {
        is Teaser.Quiz -> t.question + " Is it " + t.options.dropLast(1).joinToString(", ") + ", or " + t.options.last() + "?"
        is Teaser.Anagram -> "Unscramble these letters: " + scramble(t.word).toList().joinToString(", ") + ". The clue is: ${t.hint}."
        is Teaser.Clue -> "${t.clue}. ${t.word.length} letters."
    }
}
