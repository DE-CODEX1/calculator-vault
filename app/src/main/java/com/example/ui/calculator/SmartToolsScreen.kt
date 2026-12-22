package com.example.ui.calculator

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultSuccess
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import com.example.ui.theme.VaultTextTertiary
import com.example.ui.theme.VaultWarning
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

enum class ToolTab(val title: String) {
    UNIT("Unit"),
    GST("GST"),
    DISCOUNT("Discount"),
    EMI("EMI"),
    SPLIT("Split Bill"),
    AGE("Age"),
    BMI("BMI"),
    DATE_DIFF("Dates"),
    CURRENCY("Currency")
}

@Composable
fun SmartToolsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableStateOf(ToolTab.UNIT) }
    val fmt = remember { DecimalFormat("#,##,##0.##", DecimalFormatSymbols(Locale.US)) }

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
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("smart_tools_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to calculator",
                        tint = VaultTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart Tools",
                        style = MaterialTheme.typography.titleLarge,
                        color = VaultTextPrimary
                    )
                }
            }

            // Signature cyan divider rule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                VaultCyan.copy(alpha = 0.2f),
                                VaultCyanBright,
                                VaultCyan.copy(alpha = 0.2f)
                            )
                        )
                    )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Scrollable Tool Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VaultCyan,
                            selectedLabelColor = ObsidianBackground,
                            containerColor = CharcoalSurface,
                            labelColor = VaultTextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = HairlineOutline,
                            selectedBorderColor = VaultCyanBright
                        ),
                        modifier = Modifier.testTag("tool_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tool Content Area
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                label = "smart_tool_content"
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    when (tab) {
                        ToolTab.UNIT -> UnitConverterTool(fmt)
                        ToolTab.GST -> GstTool(fmt)
                        ToolTab.DISCOUNT -> DiscountTool(fmt)
                        ToolTab.EMI -> EmiTool(fmt)
                        ToolTab.SPLIT -> SplitBillTool(fmt)
                        ToolTab.AGE -> AgeTool()
                        ToolTab.BMI -> BmiTool(fmt)
                        ToolTab.DATE_DIFF -> DateDiffTool()
                        ToolTab.CURRENCY -> CurrencyTool(fmt)
                    }
                }
            }
        }
    }
}

// 1. UNIT CONVERTER (Length, Weight, Temperature)
@Composable
private fun UnitConverterTool(fmt: DecimalFormat) {
    val options = listOf(
        "km → Miles", "m → ft", "cm → in",
        "kg → lb", "g → oz",
        "°C → °F", "°F → °C"
    )
    var selectedIdx by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    val v = input.toDoubleOrNull()
    val result = if (v == null) "—" else when (selectedIdx) {
        0 -> "${fmt.format(v * 0.621371)} Miles"
        1 -> "${fmt.format(v * 3.28084)} ft"
        2 -> "${fmt.format(v * 0.393701)} in"
        3 -> "${fmt.format(v * 2.20462)} lb"
        4 -> "${fmt.format(v * 0.035274)} oz"
        5 -> "${fmt.format((v * 9.0 / 5.0) + 32.0)} °F"
        6 -> "${fmt.format((v - 32.0) * 5.0 / 9.0)} °C"
        else -> "—"
    }

    Text("Select Conversion", style = MaterialTheme.typography.labelLarge, color = VaultTextSecondary)
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { i, label ->
            ToolChip(selected = selectedIdx == i, label = label) { selectedIdx = i }
        }
    }
    Spacer(Modifier.height(14.dp))
    NumField("Enter value", input) { input = it }
    Spacer(Modifier.height(16.dp))
    ResultCard(title = "Converted Result", primaryValue = result)
}

// 2. GST CALCULATOR (+5%, +12%, +18%, +28% & Remove GST)
@Composable
private fun GstTool(fmt: DecimalFormat) {
    var amount by remember { mutableStateOf("") }
    var rate by remember { mutableDoubleStateOf(18.0) }
    var isAddGst by remember { mutableStateOf(true) }
    val amt = amount.toDoubleOrNull() ?: 0.0
    val gstAmt = if (isAddGst) amt * rate / 100.0 else amt - (amt * 100.0 / (100.0 + rate))
    val finalAmt = if (isAddGst) amt + gstAmt else amt - gstAmt

    NumField("Amount (₹)", amount) { amount = it }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(5.0, 12.0, 18.0, 28.0).forEach { r ->
            ToolChip(selected = rate == r, label = "${r.toInt()}%") { rate = r }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolChip(selected = isAddGst, label = "+ Add GST") { isAddGst = true }
        ToolChip(selected = !isAddGst, label = "− Remove GST") { isAddGst = false }
    }
    Spacer(Modifier.height(16.dp))
    ResultCard(
        title = if (isAddGst) "Final Price (with GST)" else "Net Price (without GST)",
        primaryValue = "₹${fmt.format(finalAmt)}",
        details = listOf("GST Amount (${rate.toInt()}%)" to "₹${fmt.format(gstAmt)}")
    )
}

// 3. DISCOUNT CALCULATOR
@Composable
private fun DiscountTool(fmt: DecimalFormat) {
    var price by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("") }
    val p = price.toDoubleOrNull() ?: 0.0
    val d = (discount.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val saved = p * d / 100.0
    val finalPrice = p - saved

    NumField("Original Price (₹)", price) { price = it }
    Spacer(Modifier.height(12.dp))
    NumField("Discount (%)", discount) { discount = it }
    Spacer(Modifier.height(16.dp))
    ResultCard(
        title = "You Pay",
        primaryValue = "₹${fmt.format(finalPrice)}",
        details = listOf("You Save" to "₹${fmt.format(saved)}")
    )
}

// 4. EMI / LOAN CALCULATOR
@Composable
private fun EmiTool(fmt: DecimalFormat) {
    var principal by remember { mutableStateOf("") }
    var rateYear by remember { mutableStateOf("") }
    var months by remember { mutableStateOf("") }
    val p = principal.toDoubleOrNull() ?: 0.0
    val r = (rateYear.toDoubleOrNull() ?: 0.0) / 12.0 / 100.0
    val n = months.toDoubleOrNull() ?: 0.0
    val emi = if (p > 0 && r > 0 && n > 0) {
        (p * r * (1 + r).pow(n)) / ((1 + r).pow(n) - 1)
    } else if (p > 0 && n > 0) {
        p / n
    } else {
        0.0
    }
    val totalPay = emi * n
    val totalInterest = if (totalPay > p) totalPay - p else 0.0

    NumField("Loan Amount (₹)", principal) { principal = it }
    Spacer(Modifier.height(12.dp))
    NumField("Interest Rate (% per year)", rateYear) { rateYear = it }
    Spacer(Modifier.height(12.dp))
    NumField("Tenure (Months)", months) { months = it }
    Spacer(Modifier.height(16.dp))
    ResultCard(
        title = "Monthly EMI",
        primaryValue = "₹${fmt.format(emi)}",
        details = listOf(
            "Total Interest" to "₹${fmt.format(totalInterest)}",
            "Total Payment" to "₹${fmt.format(totalPay)}"
        )
    )
}

// 5. SPLIT BILL CALCULATOR
@Composable
private fun SplitBillTool(fmt: DecimalFormat) {
    var bill by remember { mutableStateOf("") }
    var tip by remember { mutableStateOf("0") }
    var people by remember { mutableStateOf("2") }
    val b = bill.toDoubleOrNull() ?: 0.0
    val t = tip.toDoubleOrNull() ?: 0.0
    val count = (people.toIntOrNull() ?: 1).coerceAtLeast(1)
    val tipAmt = b * t / 100.0
    val total = b + tipAmt
    val perPerson = total / count

    NumField("Total Bill (₹)", bill) { bill = it }
    Spacer(Modifier.height(12.dp))
    NumField("Tip (%)", tip) { tip = it }
    Spacer(Modifier.height(12.dp))
    NumField("Number of People", people, integerOnly = true) { people = it }
    Spacer(Modifier.height(16.dp))
    ResultCard(
        title = "Each Person Pays",
        primaryValue = "₹${fmt.format(perPerson)}",
        details = listOf(
            "Tip Amount" to "₹${fmt.format(tipAmt)}",
            "Total with Tip" to "₹${fmt.format(total)}"
        )
    )
}

// 6. AGE CALCULATOR (API-24 safe using Calendar)
@Composable
private fun AgeTool() {
    var dobText by remember { mutableStateOf("2000-01-01") }
    val ageInfo = remember(dobText) { calculateAgeApi24Safe(dobText.trim()) }

    TextFieldBox(
        label = "Date of Birth (YYYY-MM-DD)",
        value = dobText,
        onValueChange = { dobText = it }
    )
    Spacer(Modifier.height(16.dp))
    ResultCard(
        title = "Your Exact Age",
        primaryValue = ageInfo ?: "Use format YYYY-MM-DD",
        accentColor = if (ageInfo != null) VaultCyanBright else VaultError
    )
}

// 7. BMI CALCULATOR
@Composable
private fun BmiTool(fmt: DecimalFormat) {
    var weightKg by remember { mutableStateOf("") }
    var heightCm by remember { mutableStateOf("") }
    val w = weightKg.toDoubleOrNull() ?: 0.0
    val h = (heightCm.toDoubleOrNull() ?: 0.0) / 100.0
    val bmi = if (w > 0 && h > 0) w / (h * h) else 0.0
    val (status, color) = when {
        bmi <= 0 -> "Enter weight & height" to VaultTextSecondary
        bmi < 18.5 -> "Underweight" to VaultWarning
        bmi < 25.0 -> "Normal" to VaultSuccess
        bmi < 30.0 -> "Overweight" to VaultWarning
        else -> "Obese" to VaultError
    }

    NumField("Weight (kg)", weightKg) { weightKg = it }
    Spacer(Modifier.height(12.dp))
    NumField("Height (cm)", heightCm) { heightCm = it }
    Spacer(Modifier.height(16.dp))
    ResultCard(
        title = "BMI Score",
        primaryValue = if (bmi > 0) fmt.format(bmi) else "—",
        details = listOf("Category" to status),
        accentColor = if (bmi > 0) color else VaultCyanBright
    )
}

// 8. DATE DIFFERENCE CALCULATOR (API-24 safe using Calendar)
@Composable
private fun DateDiffTool() {
    var startText by remember { mutableStateOf("2026-01-01") }
    var endText by remember { mutableStateOf("2026-12-31") }
    val diffDays = remember(startText, endText) { calculateDaysBetweenApi24Safe(startText.trim(), endText.trim()) }

    TextFieldBox(
        label = "Start Date (YYYY-MM-DD)",
        value = startText,
        onValueChange = { startText = it }
    )
    Spacer(Modifier.height(12.dp))
    TextFieldBox(
        label = "End Date (YYYY-MM-DD)",
        value = endText,
        onValueChange = { endText = it }
    )
    Spacer(Modifier.height(16.dp))
    ResultCard(
        title = "Date Difference",
        primaryValue = if (diffDays != null) "$diffDays Days" else "Use format YYYY-MM-DD",
        details = if (diffDays != null) {
            listOf(
                "Weeks" to "${diffDays / 7} wk, ${diffDays % 7} d",
                "Approx. Months" to String.format(Locale.US, "%.1f mo", diffDays / 30.4375)
            )
        } else {
            emptyList()
        },
        accentColor = if (diffDays != null) VaultCyanBright else VaultError
    )
}

// 9. CURRENCY CONVERTER (Editable Offline Rates)
@Composable
private fun CurrencyTool(fmt: DecimalFormat) {
    var amount by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("84.0") }
    var mode by remember { mutableIntStateOf(0) } // 0: USD -> INR, 1: INR -> USD
    val amt = amount.toDoubleOrNull() ?: 0.0
    val r = rate.toDoubleOrNull() ?: 0.0
    val res = if (mode == 0) {
        "₹${fmt.format(amt * r)}"
    } else {
        "$${fmt.format(if (r > 0) amt / r else 0.0)}"
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolChip(selected = mode == 0, label = "USD → INR") { mode = 0 }
        ToolChip(selected = mode == 1, label = "INR → USD") { mode = 1 }
    }
    Spacer(Modifier.height(12.dp))
    NumField("Exchange Rate (1 USD in ₹)", rate) { rate = it }
    Spacer(Modifier.height(12.dp))
    NumField(if (mode == 0) "Amount ($)" else "Amount (₹)", amount) { amount = it }
    Spacer(Modifier.height(16.dp))
    ResultCard(
        title = "Converted Amount (Offline Rate)",
        primaryValue = res
    )
}

@Composable
private fun ToolChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = VaultCyanContainer,
            selectedLabelColor = VaultCyanBright,
            containerColor = GraphiteSurfaceVariant,
            labelColor = VaultTextSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = HairlineOutline,
            selectedBorderColor = VaultCyan
        )
    )
}

@Composable
private fun NumField(
    label: String,
    value: String,
    integerOnly: Boolean = false,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val clean = if (integerOnly) {
                raw.filter { it.isDigit() }
            } else {
                raw.filter { it.isDigit() || it == '.' || it == '-' }
            }
            onValueChange(clean)
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (integerOnly) KeyboardType.Number else KeyboardType.Decimal
        ),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CharcoalSurface,
            unfocusedContainerColor = CharcoalSurface,
            focusedBorderColor = VaultCyan,
            unfocusedBorderColor = HairlineOutline,
            focusedTextColor = VaultTextPrimary,
            unfocusedTextColor = VaultTextPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TextFieldBox(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CharcoalSurface,
            unfocusedContainerColor = CharcoalSurface,
            focusedBorderColor = VaultCyan,
            unfocusedBorderColor = HairlineOutline,
            focusedTextColor = VaultTextPrimary,
            unfocusedTextColor = VaultTextPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ResultCard(
    title: String,
    primaryValue: String,
    details: List<Pair<String, String>> = emptyList(),
    accentColor: Color = VaultCyanBright
) {
    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = VaultTextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = primaryValue,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            if (details.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HairlineOutline)
                )
                Spacer(modifier = Modifier.height(10.dp))
                details.forEach { (label, valText) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = VaultTextTertiary)
                        Text(
                            text = valText,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VaultTextPrimary
                        )
                    }
                }
            }
        }
    }
}

private fun parseIsoDate(text: String): Triple<Int, Int, Int>? {
    val parts = text.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    if (y !in 1900..2200 || m !in 1..12 || d !in 1..31) return null
    val cal = Calendar.getInstance().apply {
        isLenient = false
        set(y, m - 1, d, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return try {
        cal.timeInMillis
        Triple(y, m, d)
    } catch (_: Exception) {
        null
    }
}

private fun calculateAgeApi24Safe(dobText: String): String? {
    val (y, m, d) = parseIsoDate(dobText) ?: return null
    val today = Calendar.getInstance()
    val ty = today.get(Calendar.YEAR)
    val tm = today.get(Calendar.MONTH) + 1
    val td = today.get(Calendar.DAY_OF_MONTH)

    var years = ty - y
    var months = tm - m
    var days = td - d

    if (days < 0) {
        months -= 1
        val prevMonth = Calendar.getInstance().apply {
            set(ty, tm - 2, 1)
        }
        days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    if (months < 0) {
        years -= 1
        months += 12
    }
    if (years < 0) return "Date is in the future"
    return "$years Years, $months Months, $days Days"
}

private fun calculateDaysBetweenApi24Safe(startText: String, endText: String): Long? {
    val (y1, m1, d1) = parseIsoDate(startText) ?: return null
    val (y2, m2, d2) = parseIsoDate(endText) ?: return null
    val c1 = Calendar.getInstance().apply {
        set(y1, m1 - 1, d1, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val c2 = Calendar.getInstance().apply {
        set(y2, m2 - 1, d2, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffMs = abs(c2.timeInMillis - c1.timeInMillis)
    return diffMs / (1000L * 60L * 60L * 24L)
}
