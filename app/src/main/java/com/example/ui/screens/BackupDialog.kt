package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupDialog(
  initialJson: String,
  onImportJson: (String) -> Unit,
  onDismiss: () -> Unit,
  onMessage: (String) -> Unit,
) {
  BackHandler { onDismiss() }

  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  var jsonText by remember(initialJson) { mutableStateOf(initialJson) }

  val openJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri == null) return@rememberLauncherForActivityResult
      scope.launch {
        val loaded =
          withContext(Dispatchers.IO) {
            runCatching {
              context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("Empty file")
            }
          }
        loaded
          .onSuccess { text ->
            jsonText = text
            onMessage("JSON ফাইল লোড হয়েছে")
          }
          .onFailure {
            onMessage("ফাইল পড়া যায়নি")
          }
      }
    }

  val saveJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
      uri: Uri? ->
      if (uri == null) return@rememberLauncherForActivityResult
      scope.launch {
        val saved =
          withContext(Dispatchers.IO) {
            runCatching {
              context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write(jsonText)
              } ?: throw IllegalStateException("Unable to open output stream")
            }
          }
        saved
          .onSuccess { onMessage("ব্যাকআপ ফাইল সংরক্ষিত হয়েছে") }
          .onFailure { onMessage("ফাইল সংরক্ষণ করা যায়নি") }
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier = Modifier.fillMaxWidth().padding(16.dp).widthIn(max = 560.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.backup_title),
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = stringResource(R.string.backup_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = jsonText,
          onValueChange = { jsonText = it },
          textStyle =
            TextStyle(
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              lineHeight = 17.sp,
            ),
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 180.dp, max = 300.dp)
              .testTag("backup_json_input"),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            modifier = Modifier.testTag("backup_open_json_button"),
          ) {
            Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_open_json))
          }

          OutlinedButton(
            onClick = { saveJsonLauncher.launch("html-vault-backup.json") },
            modifier = Modifier.testTag("backup_save_json_button"),
          ) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_save_json))
          }

          FilledTonalButton(
            onClick = {
              clipboard.setText(AnnotatedString(jsonText))
              onMessage("JSON ক্লিপবোর্ডে কপি হয়েছে")
            },
            modifier = Modifier.testTag("backup_copy_button"),
          ) {
            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_copy))
          }
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("backup_cancel_button"),
          ) {
            Text(stringResource(R.string.btn_cancel))
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onImportJson(jsonText) },
            modifier = Modifier.testTag("backup_import_button"),
          ) {
            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.btn_import))
          }
        }
      }
    }
  }
}
