package com.subautopsy.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subautopsy.data.SampleData
import com.subautopsy.engine.AutopsyReport
import com.subautopsy.engine.CsvParser
import com.subautopsy.engine.Detector
import com.subautopsy.engine.Subscription
import com.subautopsy.ui.theme.Amber
import com.subautopsy.ui.theme.Bg
import com.subautopsy.ui.theme.BorderC
import com.subautopsy.ui.theme.Coral
import com.subautopsy.ui.theme.Mint
import com.subautopsy.ui.theme.Sky
import com.subautopsy.ui.theme.Surface1
import com.subautopsy.ui.theme.Surface2
import com.subautopsy.ui.theme.TextHi
import com.subautopsy.ui.theme.TextLo
import com.subautopsy.ui.theme.TextMid
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

private val inr: NumberFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
    maximumFractionDigits = 0
}
private fun money(v: Double) = "\u20B9" + inr.format(v)
private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    var report by remember { mutableStateOf(Detector.analyze(SampleData.transactions())) }
    var sourceLabel by remember { mutableStateOf("sample data") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: ""
                val txns = CsvParser.parse(text)
                if (txns.isEmpty()) {
                    errorMsg = "No valid rows found. Expected columns: date, description, amount."
                } else {
                    report = Detector.analyze(txns)
                    sourceLabel = "your statement (${txns.size} transactions)"
                    errorMsg = null
                }
            } catch (e: Exception) {
                errorMsg = "Couldn't read that file: ${e.message}"
            }
        }
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text("Subscription Autopsy", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Bg,
                    titleContentColor = TextHi
                ),
                actions = {
                    TextButton(onClick = {
                        picker.launch(
                            arrayOf(
                                "text/csv", "text/comma-separated-values",
                                "text/plain", "application/csv", "application/vnd.ms-excel", "*/*"
                            )
                        )
                    }) { Text("Import", color = Mint) }
                    TextButton(onClick = {
                        report = Detector.analyze(SampleData.transactions())
                        sourceLabel = "sample data"
                        errorMsg = null
                    }) { Text("Sample", color = Sky) }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
        ) {
            item { HeroCard(report, sourceLabel) }

            errorMsg?.let { msg -> item { NoticeCard(msg) } }

            if (report.trialsConverted.isNotEmpty()) {
                item { SectionLabel("Trials that became paid") }
                items(report.trialsConverted, key = { "trial-" + it.merchant }) { sub ->
                    AlertRow(
                        title = sub.merchant,
                        detail = "Free trial now ${money(sub.typicalAmount)} ${sub.cadence.label.lowercase()}" +
                            (sub.trialEndDate?.let { " since ${it.format(dateFmt)}" } ?: ""),
                        accent = Amber
                    )
                }
            }

            if (report.priceIncreases.isNotEmpty()) {
                item { SectionLabel("Price increases") }
                items(report.priceIncreases, key = { "price-" + it.merchant }) { sub ->
                    val pc = sub.priceChange!!
                    AlertRow(
                        title = sub.merchant,
                        detail = "${money(pc.fromAmount)} \u2192 ${money(pc.toAmount)} " +
                            "(+${pc.pctIncrease.toInt()}%) since ${pc.changedOn.format(dateFmt)}",
                        accent = Coral
                    )
                }
            }

            if (report.overlaps.isNotEmpty()) {
                item { SectionLabel("Overlapping services") }
                items(report.overlaps, key = { "ovl-" + it.category }) { ov ->
                    AlertRow(
                        title = ov.category,
                        detail = ov.merchants.joinToString(", ") + "  \u00B7  ${money(ov.annualCost)}/yr combined",
                        accent = Sky
                    )
                }
            }

            item { SectionLabel("Active subscriptions (${report.subscriptions.size})") }
            items(report.subscriptions, key = { it.merchant }) { sub -> SubscriptionCard(sub) }

            item {
                Text(
                    "Detected from recurring charges. Tap a subscription for its charge history. " +
                        "Import any CSV with columns: date, description, amount.",
                    color = TextLo,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroCard(report: AutopsyReport, sourceLabel: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Surface1)
            .border(1.dp, BorderC, RoundedCornerShape(18.dp))
            .padding(20.dp)
    ) {
        Text("YOU'RE SPENDING", color = TextMid, fontSize = 12.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(6.dp))
        Text(money(report.totalAnnual), color = Mint, fontSize = 40.sp, fontWeight = FontWeight.Bold)
        Text("per year on subscriptions", color = TextMid, fontSize = 14.sp)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth()) {
            StatPill("${money(report.totalMonthly)}/mo", "monthly equivalent", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatPill("${report.subscriptions.size}", "active subscriptions", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Text("Based on $sourceLabel", color = TextLo, fontSize = 12.sp)
    }
}

@Composable
private fun StatPill(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Surface2)
            .padding(14.dp)
    ) {
        Text(value, color = TextHi, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = TextMid, fontSize = 12.sp)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = TextMid,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun AlertRow(title: String, detail: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .border(1.dp, BorderC, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(accent)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = TextMid, fontSize = 13.sp)
        }
    }
}

@Composable
private fun NoticeCard(msg: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface1)
            .border(1.dp, Coral, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(msg, color = TextHi, fontSize = 13.sp)
    }
}

@Composable
private fun SubscriptionCard(sub: Subscription) {
    var expanded by remember { mutableStateOf(false) }
    val pc = sub.priceChange

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface1)
            .border(1.dp, BorderC, RoundedCornerShape(16.dp))
            .clickable { expanded = !expanded }
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            CategoryDot(sub.category)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(sub.merchant, color = TextHi, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("${sub.category}  \u00B7  ${sub.cadence.label}", color = TextMid, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(money(sub.annualCost) + "/yr", color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(money(sub.typicalAmount) + " each", color = TextMid, fontSize = 12.sp)
            }
        }

        if (sub.trialConverted || pc != null) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sub.trialConverted) Badge("Trial \u2192 paid", Amber)
                if (pc != null) Badge("Price \u2191 ${pc.pctIncrease.toInt()}%", Coral)
            }
        }

        if (expanded) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = BorderC, thickness = 1.dp)
            Spacer(Modifier.height(12.dp))
            Text("CHARGE HISTORY", color = TextMid, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            sub.charges.forEach { c ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(c.date.format(dateFmt), color = TextMid, fontSize = 13.sp)
                    Text(money(c.amount), color = TextHi, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            ConfidenceBar(sub.confidence)
        }
    }
}

@Composable
private fun Badge(text: String, accent: Color) {
    Text(
        text,
        color = accent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun CategoryDot(category: String) {
    val c = categoryColor(category)
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Text(category.take(1).uppercase(), color = c, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun ConfidenceBar(confidence: Double) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Match confidence", color = TextLo, fontSize = 11.sp)
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Surface2)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(confidence.toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Mint)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text("${(confidence * 100).toInt()}%", color = TextMid, fontSize = 11.sp)
    }
}

private fun categoryColor(category: String): Color = when (category) {
    "Video streaming" -> Coral
    "Music" -> Mint
    "Cloud storage" -> Sky
    "AI tools" -> Amber
    "Fitness" -> Color(0xFF8B5CF6)
    "Creative software" -> Color(0xFFF472B6)
    "Productivity" -> Color(0xFF34D399)
    "Food delivery" -> Color(0xFFFB923C)
    "Audiobooks" -> Color(0xFF22D3EE)
    else -> Color(0xFF94A3B8)
}
