package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.VaultUtils
import com.example.ui.EditorDraft
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val presetEmojis =
  listOf("🧩", "⏱️", "📒", "🧮", "📝", "🎨", "🎵", "📊", "⚡", "🎮", "🌐", "🔖")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
  draft: EditorDraft,
  onUpdateDraft: ((EditorDraft) -> EditorDraft) -> Unit,
  onClose: () -> Unit,
  onSave: (runAfterSave: Boolean) -> Unit,
  onMessage: (String) -> Unit,
) {
  BackHandler { onClose() }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val filePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri == null) return@rememberLauncherForActivityResult
      scope.launch {
        val loaded =
          withContext(Dispatchers.IO) {
            runCatching {
              val content =
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                  ?: throw IllegalStateException("Empty stream")
              val fileName =
                context.contentResolver
                  .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                  ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                      val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                      if (idx >= 0) cursor.getString(idx) else null
                    } else null
                  }
                  ?.substringBeforeLast('.')
                  .orEmpty()
              fileName to content
            }
          }
        loaded
          .onSuccess { (fileName, html) ->
            onUpdateDraft { current ->
              val guessedTitle =
                current.title.ifBlank {
                  VaultUtils.guessTitleFromHtml(html).ifBlank { fileName }
                }
              current.copy(title = guessedTitle, code = html)
            }
            onMessage("HTML ফাইল লোড হয়েছে")
          }
          .onFailure {
            onMessage("ফাইল পড়া যায়নি")
          }
      }
    }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text =
              stringResource(
                if (draft.editingAppId == null) R.string.editor_title_new
                else R.string.editor_title_edit
              ),
            style = MaterialTheme.typography.titleLarge,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("editor_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.btn_cancel),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
      )
    },
    bottomBar = {
      Surface(
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp)
              .imePadding(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = { onSave(false) },
            modifier = Modifier.weight(1f).testTag("editor_save_button"),
          ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_save))
          }
          Button(
            onClick = { onSave(true) },
            modifier = Modifier.weight(1.3f).testTag("editor_save_run_button"),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_save_run))
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.label_icon),
            style = MaterialTheme.typography.labelLarge,
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
          ) {
            items(presetEmojis) { emoji ->
              val selected = draft.icon == emoji
              Surface(
                shape = RoundedCornerShape(12.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surface,
                border =
                  BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline,
                  ),
                modifier =
                  Modifier.size(48.dp)
                    .clickable { onUpdateDraft { it.copy(icon = emoji) } }
                    .testTag("emoji_choice_$emoji"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(text = emoji, fontSize = 22.sp)
                }
              }
            }
          }
        }

        OutlinedTextField(
          value = draft.title,
          onValueChange = { value -> onUpdateDraft { it.copy(title = value) } },
          label = { Text(stringResource(R.string.label_name)) },
          placeholder = { Text(stringResource(R.string.hint_name)) },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("editor_title_input"),
        )

        OutlinedTextField(
          value = draft.description,
          onValueChange = { value -> onUpdateDraft { it.copy(description = value) } },
          label = { Text(stringResource(R.string.label_desc)) },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("editor_desc_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.label_code),
            style = MaterialTheme.typography.labelLarge,
          )
          FilledTonalButton(
            onClick = { filePicker.launch(arrayOf("text/html", "text/plain", "*/*")) },
            modifier = Modifier.testTag("pick_html_button"),
          ) {
            Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_pick_file))
          }
        }

        OutlinedTextField(
          value = draft.code,
          onValueChange = { code ->
            onUpdateDraft { current ->
              val updatedTitle =
                if (current.title.isBlank()) VaultUtils.guessTitleFromHtml(code) else current.title
              current.copy(code = code, title = updatedTitle)
            }
          },
          placeholder = { Text(stringResource(R.string.hint_code)) },
          supportingText = { Text(stringResource(R.string.hint_single_file)) },
          textStyle =
            TextStyle(
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 13.sp,
              lineHeight = 19.sp,
            ),
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 240.dp, max = 420.dp)
              .testTag("editor_code_input"),
        )

        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable { onUpdateDraft { it.copy(allowStorage = !it.allowStorage) } }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = stringResource(R.string.label_allow_storage),
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = stringResource(R.string.desc_allow_storage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = draft.allowStorage,
              onCheckedChange = { checked ->
                onUpdateDraft { it.copy(allowStorage = checked) }
              },
              modifier = Modifier.testTag("editor_storage_switch"),
            )
          }
        }
      }
    }
  }
}
