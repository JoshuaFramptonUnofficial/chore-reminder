package com.chorereminder.ui.complete

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chorereminder.domain.DueState
import com.chorereminder.ui.DelaySheet
import com.chorereminder.ui.EarlyCompletionDialog
import com.chorereminder.ui.SkipConfirmDialog
import com.chorereminder.ui.TaskIconBadge
import com.chorereminder.ui.formatDate
import com.chorereminder.ui.formatDelayedUntil
import com.chorereminder.ui.formatDueLabel
import java.time.Instant
import com.chorereminder.ui.theme.LiquidPillButton
import com.chorereminder.ui.theme.glassPanel
import com.chorereminder.ui.theme.glassSource
import com.chorereminder.ui.theme.glassTint
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.rememberHazeState
import java.time.LocalDate

/**
 * FR-10: the minimal confirmation view a notification tap lands on. One prominent
 * confirm button, plus a way to leave without changing anything.
 *
 * This is the screen the PRD explicitly calls out for glass treatment (FR-19), so
 * the card is a real Haze backdrop blur over a tinted background.
 */
@Composable
fun CompleteScreen(
    viewModel: CompleteViewModel,
    onFinished: () -> Unit,
    onDismiss: () -> Unit,
    /** True when the notification's Delay... action (not just a tap) opened this screen. */
    openDelayImmediately: Boolean = false,
    /** Called once [openDelayImmediately] has been acted on, so it isn't replayed on a later visit. */
    onDelayFlagConsumed: () -> Unit = {},
    /** True when the notification's Skip... action (not just a tap) opened this screen. */
    openSkipImmediately: Boolean = false,
    /** Called once [openSkipImmediately] has been acted on, so it isn't replayed on a later visit. */
    onSkipFlagConsumed: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val hazeState = rememberHazeState()
    val today by viewModel.today.collectAsStateWithLifecycle()
    // What the glow behind the card refracts through for the action buttons below --
    // a sibling of those buttons, not a parent, so the capture isn't circular.
    val backdrop = rememberLayerBackdrop()
    val statusTint = when (val s = state) {
        is CompleteUiState.Ready -> {
            val delayed = s.task.delayedUntil?.isAfter(Instant.now()) == true
            when {
                delayed -> MaterialTheme.colorScheme.tertiary
                s.task.dueState == DueState.OVERDUE -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.primary
            }
        }
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Background is the blur source for the card floating over it.
            .glassSource(hazeState),
        contentAlignment = Alignment.Center,
    ) {
        BackdropWash(tint = statusTint, modifier = Modifier.layerBackdrop(backdrop))

        when (val s = state) {
            is CompleteUiState.Loading -> CircularProgressIndicator()

            is CompleteUiState.Missing -> {
                ConfirmCard(hazeState) {
                    Text(
                        "That chore no longer exists.",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("Close")
                    }
                }
            }

            is CompleteUiState.Ready -> {
                val view = s.task
                var confirmEarly by remember(view.task.id) { mutableStateOf(false) }
                var showDelaySheet by remember(view.task.id) { mutableStateOf(false) }
                var confirmSkip by remember(view.task.id) { mutableStateOf(false) }
                LaunchedEffect(openDelayImmediately) {
                    if (openDelayImmediately) {
                        showDelaySheet = true
                        onDelayFlagConsumed()
                    }
                }
                LaunchedEffect(openSkipImmediately) {
                    if (openSkipImmediately) {
                        confirmSkip = true
                        onSkipFlagConsumed()
                    }
                }
                ConfirmCard(hazeState) {
                    TaskIconBadge(
                        iconType = view.task.iconType,
                        iconValue = view.task.iconValue,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        diameter = 64.dp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = view.task.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    val delayed = view.delayedUntil?.takeIf { it.isAfter(Instant.now()) }
                    Text(
                        text = delayed?.let { formatDelayedUntil(it, today) }
                            ?: formatDueLabel(view.nextDue, view.dueState, today),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    view.lastCompletedOn?.let {
                        Text(
                            text = "Last done: ${formatDate(it)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    Text(
                        "Did you complete this task?",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))

                    LiquidPillButton(
                        onClick = {
                            if (view.dueState == DueState.UPCOMING) {
                                confirmEarly = true
                            } else {
                                viewModel.confirm(onFinished)
                            }
                        },
                        backdrop = backdrop,
                        enabled = !s.saving,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Text("Mark Complete", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LiquidPillButton(
                            onClick = { showDelaySheet = true },
                            backdrop = backdrop,
                            enabled = !s.saving,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Delay…")
                        }
                        LiquidPillButton(
                            onClick = { confirmSkip = true },
                            backdrop = backdrop,
                            enabled = !s.saving,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Skip…")
                        }
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("Not yet")
                    }

                    if (showDelaySheet) {
                        DelaySheet(
                            dueDate = view.nextDue,
                            today = today,
                            onSelect = { option ->
                                showDelaySheet = false
                                viewModel.delay(option, onFinished)
                            },
                            onDismiss = { showDelaySheet = false },
                        )
                    }

                    if (confirmEarly) {
                        EarlyCompletionDialog(
                            task = view,
                            today = today,
                            onConfirm = {
                                confirmEarly = false
                                viewModel.confirm(onFinished)
                            },
                            onDismiss = { confirmEarly = false },
                        )
                    }

                    if (confirmSkip) {
                        SkipConfirmDialog(
                            task = view,
                            today = today,
                            onConfirmSkip = {
                                confirmSkip = false
                                viewModel.skip(onFinished)
                            },
                            onDelayInstead = {
                                confirmSkip = false
                                showDelaySheet = true
                            },
                            onCancel = { confirmSkip = false },
                        )
                    }
                }
            }
        }
    }
}

/**
 * A single soft glow behind the card, tinted by the chore's own status colour
 * (tertiary when delayed, error when overdue, primary otherwise) -- the "pop of
 * colour" the glass card and buttons refract, replacing two flat colour blocks.
 */
@Composable
private fun BackdropWash(tint: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(360.dp)
                .background(
                    Brush.radialGradient(listOf(tint.copy(alpha = 0.5f), tint.copy(alpha = 0f))),
                    shape = CircleShape,
                ),
        )
    }
}

@Composable
private fun ConfirmCard(
    hazeState: dev.chrisbanes.haze.HazeState,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .padding(24.dp)
            .fillMaxWidth()
            .clip(shape)
            .glassPanel(hazeState, glassTint, blurRadius = 28.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}
