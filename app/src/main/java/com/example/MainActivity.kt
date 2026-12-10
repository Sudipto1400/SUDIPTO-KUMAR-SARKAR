package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.ui.VaultViewModel
import com.example.ui.screens.BackupDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.RunnerScreen
import com.example.ui.theme.HtmlVaultTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
  private val viewModel: VaultViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val snackbarHostState = remember { SnackbarHostState() }

      LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
          snackbarHostState.showSnackbar(msg)
        }
      }

      HtmlVaultTheme(themeMode = uiState.themeMode) {
        val draft = uiState.editorDraft
        val runningApp = uiState.runningApp

        when {
          draft != null -> {
            EditorScreen(
              draft = draft,
              onUpdateDraft = viewModel::updateEditorDraft,
              onClose = viewModel::closeEditor,
              onSave = viewModel::saveEditor,
              onMessage = viewModel::notifyMessage,
            )
          }
          runningApp != null -> {
            RunnerScreen(
              app = runningApp,
              onBack = viewModel::closeRunner,
              onEdit = { viewModel.openEditEditor(runningApp) },
            )
          }
          else -> {
            LibraryScreen(
              uiState = uiState,
              snackbarHostState = snackbarHostState,
              onSelectTab = viewModel::selectTab,
              onSearchQueryChange = viewModel::updateSearchQuery,
              onCycleTheme = viewModel::cycleThemeMode,
              onOpenBackup = viewModel::openBackupDialog,
              onNewApp = { viewModel.openNewEditor() },
              onRunApp = viewModel::openApp,
              onOpenActionSheet = viewModel::openActionSheet,
              onCloseActionSheet = viewModel::closeActionSheet,
              onEditApp = viewModel::openEditEditor,
              onToggleFavorite = viewModel::toggleFavorite,
              onDuplicateApp = viewModel::duplicateApp,
              onRequestDelete = viewModel::requestDelete,
              onCancelDelete = viewModel::cancelDelete,
              onConfirmDelete = viewModel::confirmDelete,
            )
          }
        }

        if (uiState.showBackupDialog) {
          BackupDialog(
            initialJson = viewModel.exportBackupJson(),
            onImportJson = viewModel::importBackupJson,
            onDismiss = viewModel::closeBackupDialog,
            onMessage = viewModel::notifyMessage,
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent?.action != Intent.ACTION_VIEW) return
    val uri: Uri = intent.data ?: return
    lifecycleScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val html =
              contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("Empty HTML stream")
            val name =
              contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                  if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                  } else null
                }
                ?.substringBeforeLast('.')
                .orEmpty()
            name to html
          }
        }
      result
        .onSuccess { (name, html) ->
          viewModel.openNewEditor(initialTitle = name, initialCode = html)
        }
        .onFailure {
          viewModel.notifyMessage("HTML ফাইল খোলা যায়নি")
        }
    }
  }
}
