package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BlockedNumberEntity
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidIcons
import com.example.ui.theme.LocalLiquidColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpamShieldSheet(
    blockedNumbers: List<BlockedNumberEntity>,
    autoBlockSpam: Boolean,
    onToggleAutoBlock: (Boolean) -> Unit,
    onBlockNumber: (phoneNumber: String, label: String, reason: String) -> Unit,
    onUnblockNumber: (Long) -> Unit,
    onTestSpamIncoming: () -> Unit,
    onDismiss: () -> Unit
) {
    val liquid = LocalLiquidColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var newNumber by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    var selectedReason by remember { mutableStateOf("Robocall") }
    val reasons = listOf("Robocall", "Telemarketer", "Scam", "Unwanted")

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = liquid.missedRed,
        unfocusedBorderColor = liquid.glassBorderBottom.copy(alpha = 0.55f),
        focusedTextColor = liquid.textPrimary,
        unfocusedTextColor = liquid.textPrimary,
        focusedLabelColor = liquid.missedRed,
        unfocusedLabelColor = liquid.textSecondary,
        cursorColor = liquid.missedRed
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (liquid.isDark) Color(0xFF0C1826) else Color(0xFFFDFEFF),
        contentColor = liquid.textPrimary,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(liquid.missedRed.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LiquidIcons.SpamShield,
                            contentDescription = "Spam Shield",
                            tint = liquid.missedRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Spam Call Shield",
                            style = MaterialTheme.typography.headlineMedium,
                            color = liquid.textPrimary
                        )
                        Text(
                            text = "${blockedNumbers.size} blocked • ${blockedNumbers.sumOf { it.blockedCount }} calls stopped",
                            style = MaterialTheme.typography.bodySmall,
                            color = liquid.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Auto-Block Spam Master Switch
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevated = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Block Spam Calls",
                            style = MaterialTheme.typography.titleMedium,
                            color = liquid.textPrimary
                        )
                        Text(
                            text = "Silence and log calls from blocked or high-risk numbers",
                            style = MaterialTheme.typography.bodySmall,
                            color = liquid.textSecondary
                        )
                    }
                    Switch(
                        checked = autoBlockSpam,
                        onCheckedChange = onToggleAutoBlock,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = liquid.missedRed
                        ),
                        modifier = Modifier.testTag("spam_auto_block_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Add Number to Blocklist Card
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "BLOCK A NUMBER",
                        style = MaterialTheme.typography.labelSmall,
                        color = liquid.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newNumber,
                        onValueChange = { newNumber = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spam_number_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newLabel,
                        onValueChange = { newLabel = it },
                        label = { Text("Caller Name / Note (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        reasons.forEach { r ->
                            val selected = selectedReason == r
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(
                                        if (selected) liquid.missedRed.copy(alpha = 0.20f)
                                        else liquid.glassFill
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) liquid.missedRed else liquid.divider,
                                        shape = RoundedCornerShape(17.dp)
                                    )
                                    .clickable { selectedReason = r },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = r,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) liquid.missedRed else liquid.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (newNumber.isNotBlank()) {
                                    onBlockNumber(newNumber.trim(), newLabel.trim(), selectedReason)
                                    newNumber = ""
                                    newLabel = ""
                                }
                            },
                            enabled = newNumber.any { it.isDigit() },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = liquid.missedRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("spam_block_submit_btn")
                        ) {
                            Text("Block Number", fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = onTestSpamIncoming,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("spam_test_incoming_btn")
                        ) {
                            Text("Test Alert", color = liquid.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "BLOCKED LIST (${blockedNumbers.size})",
                style = MaterialTheme.typography.labelSmall,
                color = liquid.textSecondary,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            if (blockedNumbers.isEmpty()) {
                Text(
                    text = "No blocked numbers yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = liquid.textTertiary,
                    modifier = Modifier.padding(12.dp)
                )
            } else {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column {
                        blockedNumbers.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.phoneNumber,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = liquid.textPrimary
                                    )
                                    Text(
                                        text = "${item.label} • ${item.reason} • ${item.blockedCount}x blocked",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = liquid.textSecondary
                                    )
                                }
                                TextButton(
                                    onClick = { onUnblockNumber(item.id) },
                                    modifier = Modifier.testTag("unblock_btn_${item.id}")
                                ) {
                                    Text("Unblock", color = liquid.accent, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (idx < blockedNumbers.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    color = liquid.divider,
                                    thickness = 0.7.dp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
