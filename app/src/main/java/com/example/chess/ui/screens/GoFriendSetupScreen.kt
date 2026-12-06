package com.example.chess.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.chess.go.GoMode
import com.example.chess.go.GoSetup
import com.example.chess.theme.Kid
import com.example.chess.ui.components.KidButton
import com.example.chess.ui.components.KidScreen
import com.example.chess.ui.components.SectionLabel
import com.example.chess.ui.components.TopBar

/**
 * Two players sharing one Go board pick the board and the kind of game first, because there is no animal to decide for
 * them. [onStart] gets the choice, which the match screen plays.
 */
@Composable
fun GoFriendSetupScreen(onStart: (GoSetup) -> Unit, onBack: () -> Unit) {
    var size by rememberSaveable { mutableStateOf(7) }
    var capture by rememberSaveable { mutableStateOf(false) }

    KidScreen {
        Column(Modifier.fillMaxSize()) {
            TopBar("Go with a Friend", onBack)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.widthIn(max = 620.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        "Two players, one screen. Black goes first, then you take turns.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Kid.InkSoft,
                        textAlign = TextAlign.Center,
                    )
                    SectionLabel("Choose the board", Modifier.fillMaxWidth().padding(start = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for ((n, label) in listOf(5 to "Tiny 5×5", 7 to "Small 7×7", 9 to "Big 9×9")) {
                            SizeChip(label, selected = size == n, onClick = { size = n }, modifier = Modifier.weight(1f))
                        }
                    }
                    SectionLabel("How to play", Modifier.fillMaxWidth().padding(start = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SizeChip("Capture Go", selected = capture, onClick = { capture = true }, modifier = Modifier.weight(1f))
                        SizeChip("Full game", selected = !capture, onClick = { capture = false }, modifier = Modifier.weight(1f))
                    }
                    Text(
                        if (capture) "The first to capture 3 stones wins. Easy to learn!"
                        else "Surround space and capture stones. Pass when nothing is left, and the points are counted.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Kid.InkSoft,
                        textAlign = TextAlign.Center,
                    )
                    KidButton(
                        "Start playing!",
                        onClick = { onStart(GoSetup(size, if (capture) GoMode.CAPTURE else GoMode.FULL, 3)) },
                        emoji = "⚫",
                        color = Kid.Green,
                        shade = Kid.GreenDark,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
