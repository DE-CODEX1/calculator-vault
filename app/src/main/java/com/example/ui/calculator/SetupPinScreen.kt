package com.example.ui.calculator

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SlateKeySurface
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultSuccess
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import kotlin.math.roundToInt

enum class PinSetupMode {
    INITIAL_SETUP,
    DIRECT_UNLOCK,
    CHANGE_PIN
}

private enum class PinStage {
    VERIFY_CURRENT,
    CREATE,
    CONFIRM,
    COMPLETE
}

@Composable
fun SetupPinScreen(
    mode: PinSetupMode,
    expectedPinLength: Int,
    lockoutSeconds: Long,
    errorText: String?,
    onClearError: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onSavePin: suspend (String) -> Unit,
    onOpenVault: () -> Unit,
    onSwitchToCalculator: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var stage by remember(mode) {
        mutableStateOf(
            when (mode) {
                PinSetupMode.INITIAL_SETUP -> PinStage.CREATE
                PinSetupMode.DIRECT_UNLOCK -> PinStage.VERIFY_CURRENT
                PinSetupMode.CHANGE_PIN -> PinStage.VERIFY_CURRENT
            }
        )
    }
    var targetLength by remember(mode, expectedPinLength) {
        mutableIntStateOf(if (mode == PinSetupMode.INITIAL_SETUP) 4 else expectedPinLength.coerceIn(4, 6))
    }
    var currentInput by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            listOf(-20f, 20f, -14f, 14f, -8f, 8f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    val activeError = localError ?: errorText
    var pendingActionPin by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingActionPin) {
        val pin = pendingActionPin ?: return@LaunchedEffect
        isProcessing = true
        when (stage) {
            PinStage.VERIFY_CURRENT -> {
                val ok = onVerifyPin(pin)
                if (ok) {
                    if (mode == PinSetupMode.DIRECT_UNLOCK) {
                        onOpenVault()
                    } else {
                        currentInput = ""
                        localError = null
                        onClearError()
                        stage = PinStage.CREATE
                    }
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentInput = ""
                    shakeTrigger++
                }
            }
            PinStage.CREATE -> {
                firstPin = pin
                currentInput = ""
                localError = null
                stage = PinStage.CONFIRM
            }
            PinStage.CONFIRM -> {
                if (pin == firstPin) {
                    onSavePin(pin)
                    currentInput = ""
                    localError = null
                    stage = PinStage.COMPLETE
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    localError = "PINs didn't match. Try again."
                    currentInput = ""
                    shakeTrigger++
                }
            }
            PinStage.COMPLETE -> Unit
        }
        isProcessing = false
        pendingActionPin = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E222A), ObsidianBackground, ObsidianBackground)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (onBack != null || stage == PinStage.CONFIRM) {
                    IconButton(
                        onClick = {
                            if (stage == PinStage.CONFIRM) {
                                stage = PinStage.CREATE
                                currentInput = ""
                                firstPin = ""
                                localError = null
                            } else {
                                onBack?.invoke()
                            }
                        },
                        modifier = Modifier.testTag("pin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = VaultTextPrimary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                if (mode == PinSetupMode.INITIAL_SETUP && stage != PinStage.COMPLETE) {
                    Surface(
                        color = VaultCyanContainer,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = if (stage == PinStage.CREATE) "Step 1 of 2" else "Step 2 of 2",
                            style = MaterialTheme.typography.labelMedium,
                            color = VaultCyanBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                Spacer(modifier = Modifier.width(48.dp))
            }

            if (stage == PinStage.COMPLETE) {
                SetupCompleteContent(
                    isChangePin = mode == PinSetupMode.CHANGE_PIN,
                    onOpenVault = onOpenVault,
                    onSwitchToCalculator = onSwitchToCalculator
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))

                // User's custom CalcVault logo
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CharcoalSurface)
                        .padding(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = stringResource(R.string.logo_content_description),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = stage,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "pin_stage_title"
                ) { activeStage ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val title = when (activeStage) {
                            PinStage.VERIFY_CURRENT -> if (mode == PinSetupMode.CHANGE_PIN) {
                                "Enter Current PIN"
                            } else {
                                "Unlock CalcVault"
                            }
                            PinStage.CREATE -> if (mode == PinSetupMode.CHANGE_PIN) {
                                "Set New PIN"
                            } else {
                                "Create Secret PIN"
                            }
                            PinStage.CONFIRM -> "Confirm Your PIN"
                            PinStage.COMPLETE -> "Vault Ready"
                        }
                        val subtitle = when (activeStage) {
                            PinStage.VERIFY_CURRENT -> "Enter your $targetLength-digit PIN to continue"
                            PinStage.CREATE -> "Use this code followed by = inside the calculator"
                            PinStage.CONFIRM -> "Re-enter your $targetLength-digit PIN to lock it in"
                            PinStage.COMPLETE -> ""
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = VaultTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VaultTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (stage == PinStage.CREATE) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(4, 5, 6).forEach { len ->
                            FilterChip(
                                selected = targetLength == len,
                                onClick = {
                                    targetLength = len
                                    currentInput = ""
                                    localError = null
                                },
                                label = { Text("$len digits") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VaultCyanContainer,
                                    selectedLabelColor = VaultCyanBright,
                                    containerColor = GraphiteSurfaceVariant,
                                    labelColor = VaultTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = targetLength == len,
                                    borderColor = HairlineOutline,
                                    selectedBorderColor = VaultCyan
                                ),
                                modifier = Modifier.testTag("pin_length_$len")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // PIN dot indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    repeat(targetLength) { index ->
                        val filled = index < currentInput.length
                        val scale by animateFloatAsState(
                            targetValue = if (filled) 1.18f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "dot_scale_$index"
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .scale(scale)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        activeError != null -> VaultError.copy(alpha = if (filled) 1f else 0.25f)
                                        filled -> VaultCyanBright
                                        else -> SlateKeySurface
                                    }
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val message = when {
                    lockoutSeconds > 0 -> "Too many tries. Wait ${lockoutSeconds}s."
                    activeError != null -> activeError
                    else -> ""
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (message.isNotEmpty()) VaultError else Color.Transparent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.height(20.dp)
                )

                Spacer(modifier = Modifier.weight(1f))

                // Signature glowing cyan divider matching the user's app icon
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    VaultCyan.copy(alpha = 0.25f),
                                    VaultCyanBright,
                                    VaultCyan.copy(alpha = 0.25f)
                                )
                            )
                        )
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Tactile numeric keypad
                PinNumericKeypad(
                    enabled = !isProcessing && lockoutSeconds <= 0,
                    onDigit = { digit ->
                        if (currentInput.length < targetLength) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            localError = null
                            onClearError()
                            val next = currentInput + digit
                            currentInput = next
                            if (next.length == targetLength) {
                                pendingActionPin = next
                            }
                        }
                    },
                    onBackspace = {
                        if (currentInput.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentInput = currentInput.dropLast(1)
                            localError = null
                        }
                    },
                    onClear = {
                        currentInput = ""
                        localError = null
                    }
                )

                Spacer(modifier = Modifier.height(12.dp).navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun SetupCompleteContent(
    isChangePin: Boolean,
    onOpenVault: () -> Unit,
    onSwitchToCalculator: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(104.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(CharcoalSurface)
                .padding(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = stringResource(R.string.logo_content_description),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Success",
                tint = VaultSuccess,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = if (isChangePin) "PIN Updated" else "Vault Locked & Ready",
                style = MaterialTheme.typography.headlineMedium,
                color = VaultTextPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            color = GraphiteSurfaceVariant,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "How to unlock later",
                    style = MaterialTheme.typography.titleSmall,
                    color = VaultCyanBright
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Next time you open CalcVault, it appears as a normal calculator. Type your secret PIN and tap = to unlock your private vault.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaultTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onOpenVault,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VaultCyan,
                contentColor = ObsidianBackground
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("open_vault_button")
        ) {
            Icon(
                imageVector = Icons.Filled.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isChangePin) "Back to Vault" else "Open My Vault",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (!isChangePin) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSwitchToCalculator,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("preview_calculator_button")
            ) {
                Text(
                    text = "Preview Calculator Disguise",
                    style = MaterialTheme.typography.labelLarge,
                    color = VaultTextPrimary
                )
            }
        }
    }
}

@Composable
private fun PinNumericKeypad(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("C", "0", "DEL")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                row.forEach { key ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessHigh),
                        label = "key_scale_$key"
                    )
                    Surface(
                        color = when (key) {
                            "C" -> GraphiteSurfaceVariant
                            "DEL" -> GraphiteSurfaceVariant
                            else -> CharcoalSurface
                        },
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (pressed) VaultCyan else HairlineOutline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .scale(scale)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                enabled = enabled,
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                when (key) {
                                    "C" -> onClear()
                                    "DEL" -> onBackspace()
                                    else -> onDigit(key)
                                }
                            }
                            .testTag("pin_key_$key")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (key) {
                                "DEL" -> Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Delete digit",
                                    tint = MetallicSilver,
                                    modifier = Modifier.size(24.dp)
                                )
                                "C" -> Text(
                                    text = "C",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 20.sp,
                                    color = VaultCyanBright
                                )
                                else -> Text(
                                    text = key,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 28.sp,
                                    color = VaultTextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
