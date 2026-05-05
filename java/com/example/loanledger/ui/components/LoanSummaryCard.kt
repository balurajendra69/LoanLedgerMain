package com.example.loanledger.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loanledger.ui.theme.BorrowedRed
import com.example.loanledger.ui.theme.LentGreen
import com.example.loanledger.util.formatCurrencyCompact

@Composable
fun LoanSummaryCard(
    totalLent: Double,
    totalBorrowed: Double,
    netBalance: Double,
    modifier: Modifier = Modifier
) {
    // NEW: Animated progress
    val lentProgress = remember { Animatable(0f) }

    LaunchedEffect(totalLent, totalBorrowed) {
        val target = if (totalLent + totalBorrowed > 0) {
            (totalLent / (totalLent + totalBorrowed)).toFloat()
        } else 0f
        lentProgress.animateTo(
            targetValue = target.coerceIn(0f, 1f),
            animationSpec = tween(1000, easing = FastOutSlowInEasing)
        )
    }

    // NEW: Gradient based on balance
    val gradientColors = when {
        netBalance > 0 -> listOf(
            LentGreen.copy(alpha = 0.15f),
            MaterialTheme.colorScheme.surface
        )
        netBalance < 0 -> listOf(
            BorrowedRed.copy(alpha = 0.15f),
            MaterialTheme.colorScheme.surface
        )
        else -> listOf(
            MaterialTheme.colorScheme.surfaceContainerLow,
            MaterialTheme.colorScheme.surface
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .animateContentSize(animationSpec = tween(300))
                .background(
                    brush = Brush.verticalGradient(gradientColors),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(20.dp)
        ) {
            // NEW: Clean header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Financial Overview",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // NEW: Large animated balance
            AnimatedContent(
                targetState = netBalance,
                transitionSpec = {
                    slideInVertically { it / 2 } + fadeIn(tween(300)) togetherWith
                            slideOutVertically { -it / 2 } + fadeOut(tween(200))
                },
                label = "net_balance"
            ) { balance ->
                val color = when {
                    balance > 0 -> LentGreen
                    balance < 0 -> BorrowedRed
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val label = when {
                    balance > 0 -> "You'll Receive"
                    balance < 0 -> "You Owe"
                    else -> "All Settled"
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrencyCompact(kotlin.math.abs(balance)),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp),
                        color = color,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // NEW: Clean single progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(lentProgress.value.coerceIn(0.001f, 1f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(LentGreen)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BorrowedRed)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // NEW: Side-by-side labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LoanLabel(
                    icon = Icons.Rounded.TrendingUp,
                    label = "Total Lent",
                    amount = totalLent,
                    color = LentGreen
                )
                LoanLabel(
                    icon = Icons.Rounded.TrendingDown,
                    label = "Total Borrowed",
                    amount = totalBorrowed,
                    color = BorrowedRed
                )
            }
        }
    }
}

@Composable
private fun LoanLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    amount: Double,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = color
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatCurrencyCompact(amount),
                style = MaterialTheme.typography.labelLarge,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}