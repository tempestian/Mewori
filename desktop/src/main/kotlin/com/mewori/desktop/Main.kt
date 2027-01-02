package com.mewori.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mewori.app.core.util.CycleCalculator
import dev.nucleusframework.application.DecoratedWindow
import dev.nucleusframework.application.NucleusBackend
import dev.nucleusframework.application.nucleusApplication
import java.time.LocalDate

fun main() = nucleusApplication(backend = NucleusBackend.Tao) {
    DecoratedWindow(onCloseRequest = ::exitApplication, title = "Mewori") {
        ProofScreen()
    }
}

/** Proof of concept: a Compose window fed by logic shared with the Android app. */
@Composable
private fun ProofScreen() {
    val today = LocalDate.now()
    val status = CycleCalculator.currentStatus(
        lastStartEpochDay = today.toEpochDay() - 9,
        cycleLengthDays = 28,
        periodDurationDays = 5,
        today = today,
    )
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF8F0)).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText("Mewori desktop", style = TextStyle(fontSize = 28.sp, color = Color(0xFFD67A95)))
        BasicText("Shared logic (sample data): day ${status?.cycleDay}, ${status?.phase}")
    }
}
