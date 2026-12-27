package com.layeredjigsaw.app.presentation.puzzle

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.BuildConfig
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ads.AdPlacement
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.policy.AssistQuotaPolicy
import com.layeredjigsaw.app.domain.policy.AssistType

@Composable
fun PuzzleTopHud(
    levelTitle: String,
    activeLayerIndex: Int,
    hudLocked: Boolean,
    isMuted: Boolean,
    onBack: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLock: () -> Unit,
    onRequestRetry: () -> Unit,
    onDebugComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = extendedColors.paperCard.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_hud_close),
                    contentDescription = stringResource(id = R.string.action_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = levelTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(id = R.string.puzzle_layer_indicator, activeLayerIndex + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PuzzleTopHudActions(
                isMuted = isMuted,
                hudLocked = hudLocked,
                onToggleMute = onToggleMute,
                onToggleLock = onToggleLock,
                onRequestRetry = onRequestRetry,
                onDebugComplete = onDebugComplete
            )
        }
    }
}

@Composable
private fun PuzzleTopHudActions(
    isMuted: Boolean,
    hudLocked: Boolean,
    onToggleMute: () -> Unit,
    onToggleLock: () -> Unit,
    onRequestRetry: () -> Unit,
    onDebugComplete: () -> Unit
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (BuildConfig.ENABLE_DIAGNOSTICS) {
            TextButton(onClick = onDebugComplete) {
                Text(
                    text = stringResource(id = R.string.puzzle_debug_complete),
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.rankGold
                )
            }
        }
        IconButton(onClick = onToggleMute) {
            Icon(
                painter = painterResource(
                    id = if (isMuted) R.drawable.ic_hud_volume_off else R.drawable.ic_hud_volume_on
                ),
                contentDescription = stringResource(
                    id = if (isMuted) R.string.puzzle_audio_unmute else R.string.puzzle_audio_mute
                ),
                tint = if (isMuted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
        IconButton(onClick = onToggleLock) {
            Icon(
                painter = painterResource(id = R.drawable.ic_hud_lock),
                contentDescription = stringResource(
                    id = if (hudLocked) R.string.puzzle_hud_unlock else R.string.puzzle_hud_lock
                ),
                tint = if (hudLocked) {
                    extendedColors.rankGold
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        IconButton(onClick = onRequestRetry) {
            Icon(
                painter = painterResource(id = R.drawable.ic_hud_retry),
                contentDescription = stringResource(id = R.string.action_retry),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun PuzzleAssistBar(
    state: PuzzleState,
    onTriggerGhost: () -> Unit,
    onTriggerAim: () -> Unit,
    onResetView: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = extendedColors.paperCard.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChargeChip(
                iconRes = R.drawable.ic_hud_ghost,
                defaultLabelRes = R.string.puzzle_assist_ghost,
                charges = state.ghostCharges,
                isActive = state.ghostActive,
                canRecharge = state.canRechargeGhost,
                isLoadingAd = state.isLoadingRewardedAd,
                onClick = onTriggerGhost
            )
            AssistChargeChip(
                iconRes = R.drawable.ic_hud_aim,
                defaultLabelRes = R.string.puzzle_assist_aim,
                charges = state.aimCharges,
                isActive = state.aimActive,
                canRecharge = state.canRechargeAim,
                isLoadingAd = state.isLoadingRewardedAd,
                onClick = onTriggerAim
            )
            AssistActionChip(
                iconRes = R.drawable.ic_hud_zoom,
                contentDescription = stringResource(id = R.string.puzzle_assist_reset_view),
                badgeText = null,
                isActive = false,
                enabled = true,
                onClick = onResetView
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun AssistChargeChip(
    @DrawableRes iconRes: Int,
    defaultLabelRes: Int,
    charges: Int,
    isActive: Boolean,
    canRecharge: Boolean,
    isLoadingAd: Boolean,
    onClick: () -> Unit
) {
    val showRecharge = canRecharge && !isActive
    val enabled = !isActive && !isLoadingAd && (charges > 0 || canRecharge)
    val labelRes = when {
        showRecharge -> R.string.puzzle_assist_recharge
        charges <= 0 -> R.string.puzzle_assist_exhausted
        else -> defaultLabelRes
    }
    AssistActionChip(
        iconRes = iconRes,
        contentDescription = stringResource(id = labelRes),
        badgeText = if (showRecharge) "+" else charges.toString(),
        isActive = isActive,
        enabled = enabled,
        onClick = onClick
    )
}

@Composable
private fun AssistActionChip(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    badgeText: String?,
    isActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (isActive) extendedColors.rankGoldContainer else extendedColors.paperIvory,
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) extendedColors.rankGold else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                tint = if (enabled || isActive) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
                modifier = Modifier.size(20.dp)
            )
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled || isActive) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                )
            }
        }
    }
}

@Composable
fun PuzzleHudRevealPill(onShowHud: () -> Unit, modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        modifier = modifier
            .padding(top = 8.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClick = onShowHud),
        shape = MaterialTheme.shapes.extraLarge,
        color = extendedColors.paperCard.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(3.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
            )
            Text(
                text = stringResource(id = R.string.puzzle_hud_show),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PuzzleRetryDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.puzzle_retry_confirm_title)) },
        text = { Text(text = stringResource(id = R.string.puzzle_retry_confirm_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(id = R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        }
    )
}

@Composable
fun PuzzleRechargeAssistDialog(
    placement: AdPlacement,
    rank: DifficultyRank,
    rechargesUsed: Int,
    onDismiss: () -> Unit,
    onConfirmWatch: () -> Unit
) {
    val assistType = if (placement == AdPlacement.RECHARGE_GHOST) AssistType.GHOST else AssistType.AIM
    val assistLabel = stringResource(
        id = if (assistType == AssistType.GHOST) R.string.puzzle_assist_ghost else R.string.puzzle_assist_aim
    )
    val bonusCharges = AssistQuotaPolicy.rechargeAmount(assistType, rank)
    val remainingRecharges = (AssistQuotaPolicy.maxRecharges(assistType) - rechargesUsed).coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.puzzle_recharge_title, assistLabel)) },
        text = {
            Text(
                text = stringResource(
                    id = R.string.puzzle_recharge_message,
                    bonusCharges,
                    remainingRecharges
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmWatch) {
                Text(text = stringResource(id = R.string.puzzle_recharge_watch))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.puzzle_recharge_later))
            }
        }
    )
}
