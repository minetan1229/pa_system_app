package com.patoolbox.feature.schedule

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patoolbox.core.designsystem.component.BigReadout
import com.patoolbox.core.designsystem.component.PaNotice
import com.patoolbox.core.designsystem.component.PaPanel
import com.patoolbox.core.designsystem.component.PaPill
import com.patoolbox.core.designsystem.component.PaTone
import com.patoolbox.core.designsystem.component.content
import com.patoolbox.core.designsystem.theme.LocalPaDimens
import com.patoolbox.core.model.TimelineEntry
import com.patoolbox.core.model.ToolId
import com.patoolbox.core.ui.DateTimeText
import com.patoolbox.core.ui.component.PaToolScaffold
import com.patoolbox.core.ui.R as CoreUiR

/**
 * 進行表。
 *
 * デザインシステム（[PaPanel]/[PaNotice]/[PaPill]/[BigReadout]）に揃えてある。
 * 本番中に同じ進行表を見せる [com.patoolbox.feature.showrunner.ShowRunnerScreen] の
 * 進行表節と見た目を合わせているので、案件管理でここを組んでも本番画面でも
 * 「同じもの」に見える。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dimens = LocalPaDimens.current
    val context = LocalContext.current
    var showAdd by rememberSaveable { mutableStateOf(false) }

    val createPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(PDF_MIME_TYPE),
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.let { stream ->
                viewModel.exportPdf(stream, DateTimeText::formatTime)
            }
        }
    }

    PaToolScaffold(
        tool = ToolId.RUN_SHEET,
        onBack = onBack,
        modifier = modifier,
        title = uiState.job?.name ?: stringResource(R.string.schedule_title),
        actions = {
            // PDF は Pro 専用。押せない理由が分かるよう、隠さず無効で出す
            TextButton(
                onClick = { createPdfLauncher.launch(viewModel.suggestedFileName()) },
                enabled = uiState.canExport,
            ) {
                Text(stringResource(R.string.schedule_export_pdf))
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = dimens.gutter),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceSm),
            contentPadding = PaddingValues(
                top = dimens.gutterSmall,
                bottom = dimens.gutter,
            ),
        ) {
            item(key = "summary") {
                BigReadout(
                    value = "%d:%02d".format(uiState.totalMinutes / 60, uiState.totalMinutes % 60),
                    label = stringResource(R.string.schedule_total_label),
                    caption = if (uiState.hasAnchor) {
                        stringResource(
                            R.string.schedule_anchor_start,
                            DateTimeText.formatTime(uiState.anchorEpochMs),
                        )
                    } else {
                        stringResource(R.string.schedule_no_anchor)
                    },
                    modifier = Modifier.padding(vertical = dimens.spaceSm),
                )
            }

            if (uiState.overrunning.isNotEmpty()) {
                item(key = "overrun") {
                    PaNotice(
                        title = stringResource(R.string.schedule_overrun_title),
                        body = uiState.overrunning.joinToString("\n") { it.item.title },
                        tone = PaTone.DANGER,
                    )
                }
            }

            if (uiState.entries.isEmpty()) {
                item(key = "empty") {
                    PaNotice(
                        title = stringResource(R.string.schedule_empty),
                        tone = PaTone.INFO,
                    )
                }
            } else {
                items(uiState.entries, key = { it.item.id }) { entry ->
                    ScheduleRow(
                        entry = entry,
                        onUp = { viewModel.move(entry.item, -1) },
                        onDown = { viewModel.move(entry.item, 1) },
                        onDelete = { viewModel.delete(entry.item) },
                    )
                }
            }

            item(key = "add") {
                OutlinedButton(
                    onClick = { showAdd = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = dimens.spaceXs),
                ) { Text(stringResource(R.string.schedule_add)) }
            }

            item(key = "note") {
                PaNotice(
                    title = stringResource(R.string.schedule_note_title),
                    body = stringResource(R.string.schedule_note),
                    tone = PaTone.INFO,
                )
            }
        }
    }

    if (showAdd) {
        AddItemDialog(
            eventDateEpochMs = uiState.job?.eventDateEpochMs,
            onDismiss = { showAdd = false },
            onAdd = { title, minutes, owner, fixedStart ->
                showAdd = false
                viewModel.add(title, minutes, owner, fixedStart)
            },
        )
    }
}

@Composable
private fun ScheduleRow(
    entry: TimelineEntry,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onDelete: () -> Unit,
) {
    val dimens = LocalPaDimens.current
    val tone = if (entry.isAnchor) PaTone.BRAND else PaTone.NEUTRAL

    PaPanel(
        title = entry.item.title,
        subtitle = if (entry.item.owner.isNotBlank()) entry.item.owner else null,
        rail = tone.content(),
        trailing = {
            PaPill(
                text = stringResource(
                    R.string.schedule_range,
                    DateTimeText.formatTime(entry.startAtEpochMs),
                    DateTimeText.formatTime(entry.endAtEpochMs),
                ),
                tone = tone,
            )
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceSm),
        ) {
            if (entry.isAnchor) {
                PaPill(text = stringResource(R.string.schedule_anchor_label), tone = PaTone.BRAND)
            }
            Spacer(modifier = Modifier.weight(1f))
            TextButton(onClick = onUp) { Text(stringResource(R.string.schedule_up)) }
            TextButton(onClick = onDown) { Text(stringResource(R.string.schedule_down)) }
            TextButton(onClick = onDelete) {
                Text(
                    text = stringResource(R.string.schedule_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun AddItemDialog(
    eventDateEpochMs: Long?,
    onDismiss: () -> Unit,
    onAdd: (String, Int, String, Long?) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf("30") }
    var owner by rememberSaveable { mutableStateOf("") }
    var fixedTime by rememberSaveable { mutableStateOf("") }

    val minutesValue = minutes.toIntOrNull()
    val minutesValid = minutesValue != null && minutesValue in 1..ScheduleViewModel.MAX_MINUTES
    val fixedTimeValid = fixedTime.isBlank() || DateTimeText.parseTime(fixedTime) != null
    val canConfirm = title.isNotBlank() && minutesValid && fixedTimeValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.schedule_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.schedule_item_title)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { minutes = it },
                    label = { Text(stringResource(R.string.schedule_duration)) },
                    singleLine = true,
                    isError = minutes.isNotBlank() && !minutesValid,
                    supportingText = if (minutes.isNotBlank() && !minutesValid) {
                        { Text(stringResource(R.string.schedule_duration_invalid)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    label = { Text(stringResource(R.string.schedule_owner)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = fixedTime,
                    onValueChange = { fixedTime = it },
                    label = { Text(stringResource(R.string.schedule_fixed_time)) },
                    singleLine = true,
                    isError = !fixedTimeValid,
                    supportingText = if (!fixedTimeValid) {
                        { Text(stringResource(R.string.schedule_fixed_time_invalid)) }
                    } else null,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canConfirm,
                onClick = {
                    val date = eventDateEpochMs?.let {
                        DateTimeText.parseDate(DateTimeText.formatDate(it))
                    }
                    val fixedStart = DateTimeText.parseTime(fixedTime)
                        ?.let { DateTimeText.toEpochMs(date, it) }
                    onAdd(title.trim(), minutesValue ?: 0, owner, fixedStart)
                },
            ) { Text(stringResource(R.string.schedule_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreUiR.string.back))
            }
        },
    )
}

private const val PDF_MIME_TYPE = "application/pdf"
