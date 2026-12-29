package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PaymentVariance
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SfsAmber
import com.example.ui.theme.SfsAmberBg
import com.example.ui.theme.SfsEmerald
import com.example.ui.theme.SfsEmeraldBg
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsRed
import com.example.ui.theme.SfsRedBg
import com.example.ui.theme.SfsRoyalBlue
import com.example.ui.theme.SfsSky
import com.example.ui.theme.SfsSkyBg
import com.example.ui.theme.SfsSlate200
import com.example.ui.theme.SfsSlate300
import com.example.ui.theme.SfsSlate700

@Composable
fun MetallicSfsBadge(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val brush = Brush.linearGradient(
        colors = listOf(SfsNavy, SfsRoyalBlue, Color(0xFFE2E8F0), SfsRoyalBlue, SfsNavy)
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(brush)
            .border(1.5.dp, SfsSlate300, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "SFS",
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.34f).sp,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
fun SfsBarsEmblem(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFD4D8DC), Color(0xFF7C8084), Color(0xFF565A5E)))
                )
                .border(0.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
        )
        Box(
            modifier = Modifier
                .padding(start = 28.dp)
                .width(96.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF3B82D6), SfsNavy, Color(0xFF041B31)))
                )
                .border(0.8.dp, Color(0xFF93C5FD), RoundedCornerShape(3.dp))
        )
        Box(
            modifier = Modifier
                .padding(start = 10.dp)
                .width(96.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF8E9296), Color(0xFF4E5255), Color(0xFF2C2F31)))
                )
                .border(0.8.dp, SfsSlate300, RoundedCornerShape(3.dp))
        )
    }
}

@Composable
fun KpiSummaryCard(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VarianceBadge(variance: PaymentVariance, modifier: Modifier = Modifier) {
    val (bg, fg) = when (variance) {
        PaymentVariance.PAID -> SfsEmeraldBg to SfsEmerald
        PaymentVariance.MORE -> SfsSkyBg to SfsSky
        PaymentVariance.LESS -> SfsAmberBg to SfsAmber
        PaymentVariance.FAILED -> SfsRedBg to SfsRed
        PaymentVariance.SUSPENDED -> SfsSlate200 to SfsSlate700
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = variance.label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SfsSectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}
