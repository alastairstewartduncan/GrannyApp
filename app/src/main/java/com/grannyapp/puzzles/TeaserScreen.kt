package com.grannyapp.puzzles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grannyapp.Prefs
import com.grannyapp.rememberSpeaker
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import java.time.LocalDate

/** The daily brain teaser: today's puzzle, then extra ones just for fun. */
@Composable
fun TeaserScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val today = remember { LocalDate.now() }
    var extra by rememberSaveable { mutableStateOf(0) }
    var done by remember { mutableStateOf(prefs.teasersDone) }
    val teaser = Teasers.forDate(today, extra * 7)
    val speaker = rememberSpeaker()

    fun solved() {
        if (extra == 0 && today.toString() !in done) {
            done = (done + today.toString()).filter { it >= today.minusDays(400).toString() }.toSet()
            prefs.teasersDone = done
        }
    }

    ScreenFrame("Brain teaser", "🧩", onBack) {
        val streak = Teasers.streak(done, today)
        Text(
            if (extra == 0) "Today's puzzle: ${teaser.kind.lowercase()}" else "Extra puzzle: ${teaser.kind.lowercase()}",
            style = MaterialTheme.typography.titleLarge,
        )
        if (streak > 1) Text("🔥 $streak days in a row!", style = MaterialTheme.typography.titleMedium)

        // A fresh puzzle gets fresh state.
        androidx.compose.runtime.key(teaser) {
            when (teaser) {
                is Teaser.Quiz -> QuizCard(teaser, ::solved)
                is Teaser.Anagram -> WordCard(teaser.word, Teasers.scramble(teaser.word), teaser.hint, ::solved)
                is Teaser.Clue -> WordCard(teaser.word, null, teaser.clue, ::solved)
            }
        }
        BigButton(if (speaker.speaking) "⏹ Stop" else "🔊 Read it to me", color = Tiles.Blue) {
            if (speaker.speaking) speaker.stop() else speaker.speak(Teasers.speech(teaser))
        }
        if (today.toString() in done || extra > 0) {
            BigButton("🧩 Another one, just for fun", color = Tiles.WhatsOn) { extra += 1 }
        }
        val yesterday = Teasers.forDate(today.minusDays(1))
        InfoCard {
            Text("Yesterday's answer", style = MaterialTheme.typography.titleMedium)
            Text(
                when (yesterday) {
                    is Teaser.Quiz -> "${yesterday.question} ${Teasers.answerOf(yesterday)}."
                    is Teaser.Anagram -> "${Teasers.scramble(yesterday.word)} was ${yesterday.word}."
                    is Teaser.Clue -> "${yesterday.clue}: ${yesterday.word}."
                },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun QuizCard(q: Teaser.Quiz, onSolved: () -> Unit) {
    var picked by remember { mutableStateOf(setOf<Int>()) }
    val right = q.answer in picked
    InfoCard {
        Text(q.question, style = MaterialTheme.typography.headlineSmall)
        q.options.forEachIndexed { i, o ->
            val color = when {
                i !in picked -> Tiles.WhatsOn
                i == q.answer -> Tiles.Green
                else -> Tiles.Red
            }
            val mark = when { i !in picked -> ""; i == q.answer -> "✓ "; else -> "✗ " }
            BigButton(mark + o, color = color) {
                if (!right) {
                    picked = picked + i
                    if (i == q.answer) onSolved()
                }
            }
        }
        when {
            right -> {
                Text("🎉 Yes! ${q.options[q.answer]}.", style = MaterialTheme.typography.titleLarge)
                Text(q.fact, style = MaterialTheme.typography.bodyLarge)
            }
            picked.isNotEmpty() -> Text("Not quite. Have another go!", style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** An anagram (letters shown jumbled) or a crossword clue (letter boxes). */
@Composable
private fun WordCard(answer: String, jumbled: String?, clue: String, onSolved: () -> Unit) {
    var guess by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    val big = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = 4.sp)
    InfoCard {
        if (jumbled != null) {
            Text(jumbled.toList().joinToString(" "), style = big)
            Text("Clue: $clue", style = MaterialTheme.typography.titleMedium)
        } else {
            Text(clue, style = MaterialTheme.typography.headlineSmall)
            Text("(${answer.length} letters)", style = MaterialTheme.typography.titleMedium)
        }
        Text(if (solved) answer.toList().joinToString(" ") else Teasers.pattern(answer, shown), style = big)
        if (solved) {
            Text("🎉 Well done! It's $answer.", style = MaterialTheme.typography.titleLarge)
            return@InfoCard
        }
        OutlinedTextField(
            value = guess,
            onValueChange = { guess = it; wrong = false },
            label = { Text("Your answer") },
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth(),
        )
        if (wrong) Text("Not quite. Try again, or ask for a letter.", style = MaterialTheme.typography.titleMedium)
        BigButton("✔ Check my answer", color = Tiles.Green) {
            if (Teasers.matches(guess, answer)) { solved = true; onSolved() } else wrong = true
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { if (shown < answer.length - 1) shown += 1 }, modifier = Modifier.weight(1f)) {
                Text("Show a letter", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(onClick = { solved = true; onSolved() }, modifier = Modifier.weight(1f)) {
                Text("Tell me", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
