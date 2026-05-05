package com.example.loanledger.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loanledger.model.ContactUi
import com.example.loanledger.ui.theme.BorrowedRed
import com.example.loanledger.ui.theme.LentGreen
import com.example.loanledger.ui.theme.NeutralGray
import com.example.loanledger.util.formatCurrency
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val AvatarColors = listOf(
    Color(0xFF5B2E91), Color(0xFF1565C0), Color(0xFF2E7D32),
    Color(0xFFC62828), Color(0xFFEF6C00), Color(0xFF00695C),
    Color(0xFFAD1457), Color(0xFF4527A0), Color(0xFF0277BD)
)

@Composable
fun ContactCard(
    contact: ContactUi,
    onClick: () -> Unit,
    // NEW: Swipe delete
    onDelete: (ContactUi) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { androidx.compose.animation.core.Animatable(0f) }
    var isThresholdReached by remember { mutableStateOf(false) }

    val DELETE_THRESHOLD = 180f
    val SWIPE_THRESHOLD = 120f

    // NEW: Press animation
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "card_scale"
    )

    val bgColor by animateColorAsState(
        targetValue = if (offsetX.value < -SWIPE_THRESHOLD)
            BorrowedRed.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.surface,
        label = "contact_swipe_bg"
    )

    val balanceColor by animateColorAsState(
        targetValue = when {
            contact.balance > 0 -> LentGreen
            contact.balance < 0 -> BorrowedRed
            else -> NeutralGray
        },
        label = "balance_color"
    )

    val balanceLabel = when {
        contact.balance > 0 -> "They owe you"
        contact.balance < 0 -> "You owe them"
        else -> "Settled"
    }

    LaunchedEffect(offsetX.value) {
        val crossed = offsetX.value < -SWIPE_THRESHOLD
        if (crossed && !isThresholdReached) isThresholdReached = true
        else if (!crossed && isThresholdReached) isThresholdReached = false
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val newValue = (offsetX.value + dragAmount).coerceIn(-300f, 0f)
                        scope.launch { offsetX.snapTo(newValue) }
                    },
                    onDragEnd = {
                        if (offsetX.value < -DELETE_THRESHOLD) {
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = -400f,
                                    animationSpec = spring(
                                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                    )
                                )
                                onDelete(contact)
                                offsetX.snapTo(0f)
                            }
                        } else {
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                        stiffness = androidx.compose.animation.core.Spring.StiffnessLow
                                    )
                                )
                            }
                        }
                    }
                )
            }
    ) {
        if (offsetX.value < -40f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = BorrowedRed
                )
            }
        }

        Card(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .scale(scale),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (offsetX.value != 0f) 4.dp else 1.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // NEW: Initials avatar
                InitialsAvatar(
                    name = contact.name,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (contact.phone.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = contact.phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = balanceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = formatCurrency(kotlin.math.abs(contact.balance)),
                        style = MaterialTheme.typography.titleLarge,
                        color = balanceColor,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "View details",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier
) {
    val avatarColor = remember(name) {
        val hash = name.hashCode()
        AvatarColors[kotlin.math.abs(hash) % AvatarColors.size]
    }

    val initials = remember(name) {
        if (name.isBlank()) return@remember "?"
        val parts = name.trim().split(Regex("\\s+"))
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            else -> parts.first().first().uppercaseChar().toString()
        }
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = avatarColor
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(4.dp)
            )
        }
    }
}