package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.L10n
import com.example.ui.theme.BlueBright
import com.example.ui.theme.CrystalGreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GreenBright

@Composable
fun CheatConsoleDialog(
    lang: AppLanguage,
    isSpeedActive: Boolean,
    onExecuteCommand: (String) -> String,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val logs = remember {
        mutableStateListOf(
            "> FIBER-OS TERMINAL v2.6 READY",
            "> ${L10n.t(lang, "Доступны коды: MONEY (+1M € и ◆), SPEED (x5 эликсир), HELP", "Codici: MONEY (+1M € e ◆), SPEED (x5 elisir), HELP")}"
        )
    }

    fun submit(raw: String) {
        val clean = raw.trim()
        if (clean.isEmpty()) return
        val result = onExecuteCommand(clean)
        logs.add("> $clean")
        logs.add(result)
        input = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC030712))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .background(Color(0xFF0A0F1D), RoundedCornerShape(18.dp))
                .border(2.5.dp, GreenBright, RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = "Console",
                        tint = GreenBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    CartoonText(
                        text = L10n.t(lang, "КОНСОЛЬ ЧИТ-КОДОВ", "CONSOLE TRUCCHI"),
                        fontSize = 15.sp,
                        color = GreenBright,
                        strokeWidthPx = 4f
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            // Speed indicator pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111827), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SPEED (dBm x5):",
                    color = Color(0xFF94A3B8),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
                Text(
                    text = if (isSpeedActive) "ACTIVE (5x)" else "OFF (1x)",
                    color = if (isSpeedActive) GoldBright else Color(0xFF64748B),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Terminal output window
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp, max = 160.dp)
                    .background(Color(0xFF04070E), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                logs.forEach { line ->
                    Text(
                        text = line,
                        color = if (line.startsWith(">")) CrystalGreen else Color(0xFFE2E8F0),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
            }

            // Quick Command Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("MONEY", "SPEED", "HELP").forEach { preset ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E293B))
                            .border(1.5.dp, if (preset == "SPEED" && isSpeedActive) GoldBright else BlueBright, RoundedCornerShape(10.dp))
                            .testTag("cheat_chip_${preset.lowercase()}")
                            .clickable { submit(preset) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset,
                            color = GoldBright,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Command Input + Execute Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.uppercase().take(32) },
                    placeholder = {
                        Text(
                            "MONEY / SPEED / HELP",
                            color = Color(0xFF64748B),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CrystalGreen,
                        unfocusedTextColor = CrystalGreen,
                        focusedContainerColor = Color(0xFF04070E),
                        unfocusedContainerColor = Color(0xFF04070E),
                        focusedBorderColor = GreenBright,
                        unfocusedBorderColor = Color(0xFF334155)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cheat_console_input")
                )
                GlossyButton(
                    text = "RUN",
                    onClick = { submit(input) },
                    style = GlossyStyle.GREEN,
                    height = 48.dp,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .width(82.dp)
                        .testTag("cheat_console_submit")
                )
            }
        }
    }
}
