package com.example.ui.calculator

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import com.example.ui.theme.VaultTextTertiary
import com.example.ui.theme.VaultWarning
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class SciKeySpec(
    val label: String,
    val textColor: Color = VaultTextPrimary,
    val containerColor: Color = GraphiteSurfaceVariant,
    val borderColor: Color = HairlineOutline,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorUnlockScreen(
    expectedPinLength: Int,
    decoyPinLength: Int,
    recoveryQuestion: String?,
    onTryUnlock: suspend (String) -> Boolean,
    onVerifyRecoveryAnswer: suspend (String) -> Boolean,
    onOpenTools: () -> Unit,
    onResetVault: suspend () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val displayScroll = rememberScrollState()

    var expression by remember { mutableStateOf("") }
    var lastEquation by remember { mutableStateOf("") }
    var showErrorState by remember { mutableStateOf(false) }
    var isSciVisible by remember { mutableStateOf(false) }
    var isDegree by remember { mutableStateOf(true) }
    var isSecondMode by remember { mutableStateOf(false) }
    var memoryValue by remember { mutableDoubleStateOf(0.0) }
    var showHistory by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var isChecking by remember { mutableStateOf(false) }

    val historyPrefs = remember {
        context.getSharedPreferences("calcvault_calc_history", Context.MODE_PRIVATE)
    }

    val livePreview by remember(expression, isDegree) {
        derivedStateOf {
            val hasOperatorOrFn = expression.any {
                it in charArrayOf('+', '−', '×', '÷', '%', '^', '!', '√', '(', 'π', 'e')
            } || listOf("sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh", "lg", "log", "ln")
                .any { expression.contains(it) }
            if (hasOperatorOrFn) {
                CalculatorEngine.evaluate(expression, isDegree) ?: ""
            } else {
                ""
            }
        }
    }

    LaunchedEffect(expression) {
        displayScroll.animateScrollTo(displayScroll.maxValue)
    }

    fun saveCalcHistory(entry: String) {
        val old = historyPrefs.getString("history", "") ?: ""
        val updated = if (old.isBlank()) entry else "$entry\n$old"
        historyPrefs.edit().putString("history", updated.lines().take(30).joinToString("\n")).apply()
    }

    fun appendToken(token: String) {
        if (showErrorState) {
            expression = ""
            showErrorState = false
        }
        val operators = setOf("+", "−", "×", "÷", "^")
        if (token in operators) {
            if (expression.isEmpty()) {
                if (token == "−") expression = "−"
                return
            }
            if (expression.last().toString() in operators) {
                expression = expression.dropLast(1) + token
                return
            }
        }
        if (token == ".") {
            val currentSegment = expression.takeLastWhile { it !in charArrayOf('+', '−', '×', '÷', '^', '(') }
            if (currentSegment.contains(".")) return
            expression += if (currentSegment.isEmpty()) "0." else "."
            return
        }
        if (expression.length < 64) {
            expression += token
        }
    }

    fun handleSmartParens() {
        if (showErrorState) {
            expression = ""
            showErrorState = false
        }
        val openCount = expression.count { it == '(' }
        val closeCount = expression.count { it == ')' }
        val last = expression.lastOrNull()
        expression += if (openCount > closeCount && last != null &&
            (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!')
        ) {
            ")"
        } else {
            "("
        }
    }

    fun handleToggleSign() {
        if (showErrorState) {
            expression = ""
            showErrorState = false
            return
        }
        expression = when {
            expression.startsWith("-") -> expression.removePrefix("-")
            expression.startsWith("−") -> expression.removePrefix("−")
            expression.isNotEmpty() -> "-($expression)"
            else -> "-"
        }
    }

    fun handleEquals() {
        if (expression.isEmpty() || isChecking) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        val candidate = CalculatorEngine.extractPinCandidate(expression)
        val isPotentialPin = candidate != null &&
            candidate.length in 4..6 &&
            candidate.all(Char::isDigit)
        if (isPotentialPin && candidate != null) {
            isChecking = true
            scope.launch {
                val unlocked = onTryUnlock(candidate)
                isChecking = false
                if (!unlocked) {
                    val result = CalculatorEngine.evaluate(expression, isDegree)
                    if (result != null) {
                        val prettyExpr = CalculatorEngine.formatWithCommas(expression)
                        lastEquation = "$prettyExpr ="
                        expression = result.replace(",", "")
                    } else {
                        lastEquation = ""
                        expression = candidate
                    }
                } else {
                    expression = ""
                    lastEquation = ""
                }
            }
            return
        }

        val result = CalculatorEngine.evaluate(expression, isDegree)
        if (result == null) {
            showErrorState = true
            lastEquation = CalculatorEngine.formatWithCommas(expression)
            expression = "Error"
        } else {
            val prettyExpr = CalculatorEngine.formatWithCommas(expression)
            lastEquation = "$prettyExpr ="
            saveCalcHistory("$prettyExpr = $result")
            expression = result.replace(",", "")
            showErrorState = false
        }
    }

    // Scientific + Memory rows matching user's exact specification
    val sciRow1 = listOf(
        SciKeySpec(
            label = "2nd",
            textColor = if (isSecondMode) VaultCyanBright else VaultTextPrimary,
            containerColor = if (isSecondMode) VaultCyanContainer else GraphiteSurfaceVariant,
            borderColor = if (isSecondMode) VaultCyan else HairlineOutline
        ) { isSecondMode = !isSecondMode },
        SciKeySpec("(") { appendToken("(") },
        SciKeySpec(")") { appendToken(")") },
        SciKeySpec("10ˣ") { appendToken("10^(") },
        SciKeySpec("mc", textColor = VaultWarning) { memoryValue = 0.0 },
        SciKeySpec("m+", textColor = VaultWarning) {
            CalculatorEngine.evaluateRaw(expression, isDegree)?.let { memoryValue += it }
        },
        SciKeySpec("m-", textColor = VaultWarning) {
            CalculatorEngine.evaluateRaw(expression, isDegree)?.let { memoryValue -= it }
        },
        SciKeySpec("mr", textColor = VaultWarning) {
            appendToken(CalculatorEngine.formatMemory(memoryValue))
        }
    )

    val sciRow2 = listOf(
        SciKeySpec("1/x") { appendToken("1/(") },
        SciKeySpec("x²") { appendToken("^2") },
        SciKeySpec("x³") { appendToken("^3") },
        SciKeySpec("yˣ") { appendToken("^") },
        SciKeySpec("x!") { appendToken("!") },
        SciKeySpec("√") { appendToken("√(") },
        SciKeySpec("ˣ√y") { appendToken("^(1/") },
        SciKeySpec("lg") { appendToken("lg(") }
    )

    val sciRow3 = listOf(
        SciKeySpec(
            label = if (isSecondMode) "sin⁻¹" else "sin",
            textColor = if (isSecondMode) VaultCyanBright else VaultTextPrimary
        ) { appendToken(if (isSecondMode) "asin(" else "sin(") },
        SciKeySpec(
            label = if (isSecondMode) "cos⁻¹" else "cos",
            textColor = if (isSecondMode) VaultCyanBright else VaultTextPrimary
        ) { appendToken(if (isSecondMode) "acos(" else "cos(") },
        SciKeySpec(
            label = if (isSecondMode) "tan⁻¹" else "tan",
            textColor = if (isSecondMode) VaultCyanBright else VaultTextPrimary
        ) { appendToken(if (isSecondMode) "atan(" else "tan(") },
        SciKeySpec("ln") { appendToken("ln(") },
        SciKeySpec("sinh") { appendToken("sinh(") },
        SciKeySpec("cosh") { appendToken("cosh(") },
        SciKeySpec("tanh") { appendToken("tanh(") },
        SciKeySpec("eˣ") { appendToken("e^(") }
    )

    val sciRow4 = listOf(
        SciKeySpec(
            label = if (isDegree) "Deg" else "Rad",
            textColor = VaultWarning,
            containerColor = CharcoalSurface,
            borderColor = VaultWarning.copy(alpha = 0.45f)
        ) { isDegree = !isDegree },
        SciKeySpec("π") { appendToken("π") },
        SciKeySpec("EE") { appendToken("×10^") },
        SciKeySpec("Rand") { appendToken(CalculatorEngine.formatRandom(Random.nextDouble())) },
        SciKeySpec("+/-") { handleToggleSign() }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CharcoalSurface, ObsidianBackground, ObsidianBackground)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            // Top bar with logo, SCI toggle, History, and Help
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = stringResource(R.string.logo_content_description),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "Calculator",
                        style = MaterialTheme.typography.titleMedium,
                        color = VaultTextSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { isSciVisible = !isSciVisible },
                        modifier = Modifier.testTag("toggle_sci_button")
                    ) {
                        Text(
                            text = if (isSciVisible) "BASIC" else "SCI",
                            color = VaultCyanBright,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = onOpenTools,
                        modifier = Modifier.testTag("calculator_tools_button")
                    ) {
                        Text(
                            text = "Tools",
                            color = Color(0xFF4CAF50),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    IconButton(
                        onClick = { showHistory = true },
                        modifier = Modifier.testTag("calculator_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Calculation history",
                            tint = VaultTextSecondary
                        )
                    }
                    IconButton(
                        onClick = { showHelpSheet = true },
                        modifier = Modifier.testTag("calculator_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HelpOutline,
                            contentDescription = "Unlock help",
                            tint = VaultTextTertiary
                        )
                    }
                }
            }

            // Rounded display area mirroring the user's app icon
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, SubtleBorder.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 4.dp, bottom = 10.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle mode indicators at top-left of display
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSciVisible) {
                            DisplayBadge(
                                text = if (isDegree) "DEG" else "RAD",
                                color = VaultCyanBright
                            )
                        }
                        if (memoryValue != 0.0) {
                            DisplayBadge(
                                text = "M ${CalculatorEngine.formatMemory(memoryValue)}",
                                color = VaultWarning
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomEnd)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        if (lastEquation.isNotEmpty()) {
                            Text(
                                text = lastEquation,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 14.sp,
                                color = VaultTextTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        val displayText = if (showErrorState) "Error" else {
                            CalculatorEngine.formatWithCommas(expression).ifEmpty { "0" }
                        }
                        val fontSize = when {
                            displayText.length > 16 -> 26.sp
                            displayText.length > 12 -> 34.sp
                            else -> 44.sp
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(displayScroll),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = displayText,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = fontSize,
                                color = when {
                                    showErrorState -> VaultError
                                    expression.isEmpty() -> VaultTextTertiary
                                    else -> VaultTextPrimary
                                },
                                maxLines = 1,
                                textAlign = TextAlign.End,
                                modifier = Modifier.testTag("calculator_display")
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = livePreview,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 19.sp,
                            color = VaultCyanBright.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.height(24.dp)
                        )
                    }
                }
            }

            // Signature bright cyan horizontal bar matching the user's app icon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                VaultCyan.copy(alpha = 0.35f),
                                VaultCyanBright,
                                VaultCyan,
                                VaultCyan.copy(alpha = 0.35f)
                            )
                        )
                    )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Expandable Full Scientific + Memory Panel (4 rows)
            AnimatedVisibility(
                visible = isSciVisible,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    SciKeyRow(keys = sciRow1, onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) })
                    SciKeyRow(keys = sciRow2, onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) })
                    SciKeyRow(keys = sciRow3, onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) })
                    SciKeyRow(keys = sciRow4, onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) })
                }
            }

            // 5x4 Basic Calculator Keypad
            val keypadRows = listOf(
                listOf("AC", "()", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "DEL", "=")
            )

            val basicKeyHeight = if (isSciVisible) 48.dp else 64.dp

            Column(
                verticalArrangement = Arrangement.spacedBy(if (isSciVisible) 7.dp else 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 6.dp)
            ) {
                keypadRows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        row.forEach { key ->
                            CalcKeyButton(
                                label = key,
                                isEquals = key == "=",
                                isOperator = key in setOf("÷", "×", "−", "+"),
                                isFunction = key in setOf("AC", "()", "%", "DEL"),
                                keyHeight = basicKeyHeight,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (key) {
                                        "AC" -> {
                                            expression = ""
                                            lastEquation = ""
                                            showErrorState = false
                                        }
                                        "DEL" -> {
                                            if (showErrorState) {
                                                expression = ""
                                                showErrorState = false
                                            } else if (expression.isNotEmpty()) {
                                                expression = expression.dropLast(1)
                                            }
                                        }
                                        "()" -> handleSmartParens()
                                        "=" -> handleEquals()
                                        else -> appendToken(key)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHistory) {
        val raw = historyPrefs.getString("history", "") ?: ""
        val historyItems = if (raw.isBlank()) emptyList() else raw.lines().filter { it.isNotBlank() }

        AlertDialog(
            onDismissRequest = { showHistory = false },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Calculation History") },
            text = {
                if (historyItems.isEmpty()) {
                    Text("No saved calculations yet.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        items(historyItems) { line ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expression = line.substringAfter("= ").replace(",", "").trim()
                                        showErrorState = false
                                        showHistory = false
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = line,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VaultTextPrimary
                                )
                            }
                            HorizontalDivider(color = HairlineOutline)
                        }
                    }
                }
            },
            dismissButton = {
                if (historyItems.isNotEmpty()) {
                    TextButton(onClick = {
                        historyPrefs.edit().remove("history").apply()
                        showHistory = false
                    }) {
                        Text("Clear", color = VaultError)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistory = false }) {
                    Text("Close", color = VaultCyanBright)
                }
            }
        )
    }

    if (showHelpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHelpSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CharcoalSurface,
            contentColor = VaultTextPrimary
        ) {
            var recoveryAnswer by remember { mutableStateOf("") }
            var recoveryError by remember { mutableStateOf<String?>(null) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Calculator Vault Help",
                    style = MaterialTheme.typography.titleLarge,
                    color = VaultTextPrimary
                )
                Text(
                    text = "To open your private vault, type your $expectedPinLength-digit PIN on the calculator and tap =.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaultTextSecondary
                )

                if (!recoveryQuestion.isNullOrBlank()) {
                    Surface(
                        color = GraphiteSurfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Forgot PIN? Answer Security Question",
                                style = MaterialTheme.typography.titleSmall,
                                color = VaultCyanBright
                            )
                            Text(
                                text = recoveryQuestion,
                                style = MaterialTheme.typography.bodyMedium,
                                color = VaultTextPrimary
                            )
                            androidx.compose.material3.OutlinedTextField(
                                value = recoveryAnswer,
                                onValueChange = {
                                    recoveryAnswer = it
                                    recoveryError = null
                                },
                                label = { Text("Your answer") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("recovery_answer_verify_input")
                            )
                            recoveryError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = VaultError)
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val ok = onVerifyRecoveryAnswer(recoveryAnswer)
                                        if (ok) {
                                            showHelpSheet = false
                                        } else {
                                            recoveryError = "Incorrect answer. Try again."
                                        }
                                    }
                                },
                                enabled = recoveryAnswer.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VaultCyan,
                                    contentColor = ObsidianBackground
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("verify_recovery_button")
                            ) {
                                Text("Recover & Set New PIN")
                            }
                        }
                    }
                }

                Surface(
                    color = GraphiteSurfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reset Vault",
                                style = MaterialTheme.typography.titleSmall,
                                color = VaultTextPrimary
                            )
                            Text(
                                text = "Clears the PIN and all local vault data so you can start fresh.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            tint = VaultError
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = { showHelpSheet = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close", color = VaultTextSecondary)
                    }
                    Button(
                        onClick = {
                            showHelpSheet = false
                            showResetConfirm = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VaultError,
                            contentColor = ObsidianBackground
                        ),
                        modifier = Modifier.weight(1f).testTag("reset_vault_trigger")
                    ) {
                        Text("Reset Vault")
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Reset CalcVault?") },
            text = {
                Text("This permanently removes your saved PIN, notes, media, contacts, and logins on this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        scope.launch { onResetVault() }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    ),
                    modifier = Modifier.testTag("confirm_reset_vault")
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = VaultTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DisplayBadge(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SciKeyRow(
    keys: List<SciKeySpec>,
    onHaptic: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = 4.dp
        val neededForFit = (48.dp * keys.size) + (gap * (keys.size - 1))
        val useScroll = maxWidth < neededForFit

        if (useScroll) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                keys.forEach { spec ->
                    SciKeyButton(
                        spec = spec,
                        modifier = Modifier.width(50.dp),
                        onClick = {
                            onHaptic()
                            spec.onClick()
                        }
                    )
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                modifier = Modifier.fillMaxWidth()
            ) {
                keys.forEach { spec ->
                    SciKeyButton(
                        spec = spec,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onHaptic()
                            spec.onClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SciKeyButton(
    spec: SciKeySpec,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = spec.containerColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, spec.borderColor),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("sci_key_${spec.label}")
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = spec.label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = spec.textColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    isEquals: Boolean,
    isOperator: Boolean,
    isFunction: Boolean,
    keyHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "calc_key_scale_$label"
    )

    val containerColor = when {
        isEquals -> VaultCyan
        isOperator -> VaultCyanContainer
        isFunction -> GraphiteSurfaceVariant
        else -> CharcoalSurface
    }
    val borderColor = when {
        pressed -> VaultCyanBright
        isEquals -> VaultCyanBright
        isOperator -> VaultCyan.copy(alpha = 0.45f)
        else -> SubtleBorder.copy(alpha = 0.65f)
    }
    val textColor = when {
        isEquals -> ObsidianBackground
        isOperator -> VaultCyanBright
        label == "AC" -> VaultError
        isFunction -> MetallicSilver
        else -> VaultTextPrimary
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isEquals) 1.5.dp else 1.2.dp, borderColor),
        modifier = modifier
            .height(keyHeight)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("calc_key_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (label == "DEL") {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = MetallicSilver,
                    modifier = Modifier.size(21.dp)
                )
            } else {
                Text(
                    text = label,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = if (isEquals || isOperator) FontWeight.Bold else FontWeight.Medium,
                    fontSize = if (isEquals || isOperator) 24.sp else 21.sp,
                    color = textColor
                )
            }
        }
    }
}
