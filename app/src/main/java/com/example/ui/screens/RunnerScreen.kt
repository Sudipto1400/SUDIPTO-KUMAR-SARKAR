package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.view.ViewGroup
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.VaultAppEntity

private sealed interface JsDialogState {
  data class Alert(val message: String, val result: JsResult) : JsDialogState
  data class Confirm(val message: String, val result: JsResult) : JsDialogState
  data class Prompt(val message: String, val defaultValue: String, val result: JsPromptResult) :
    JsDialogState
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunnerScreen(
  app: VaultAppEntity,
  onBack: () -> Unit,
  onEdit: () -> Unit,
) {
  var isFullscreen by remember { mutableStateOf(false) }
  var reloadCounter by remember { mutableIntStateOf(0) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var jsDialog by remember { mutableStateOf<JsDialogState?>(null) }

  val view = LocalView.current
  DisposableEffect(isFullscreen) {
    val window = (view.context as? Activity)?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    if (isFullscreen && controller != null) {
      controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      controller?.show(WindowInsetsCompat.Type.systemBars())
    }
    onDispose {
      controller?.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  BackHandler {
    val wv = webViewRef
    when {
      isFullscreen -> isFullscreen = false
      wv != null && wv.canGoBack() -> wv.goBack()
      else -> onBack()
    }
  }

  val baseUrl = remember(app.id) { "https://app-${app.id}.htmlvault.local/" }

  Scaffold(
    contentWindowInsets = if (isFullscreen) WindowInsets(0) else WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      if (!isFullscreen) {
        TopAppBar(
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(text = app.icon)
              Text(
                text = app.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.testTag("runner_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.runner_back),
              )
            }
          },
          actions = {
            IconButton(
              onClick = { reloadCounter++ },
              modifier = Modifier.testTag("runner_reload_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.runner_reload),
              )
            }
            IconButton(
              onClick = onEdit,
              modifier = Modifier.testTag("runner_edit_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.runner_edit),
              )
            }
            IconButton(
              onClick = { isFullscreen = true },
              modifier = Modifier.testTag("runner_fullscreen_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Fullscreen,
                contentDescription = stringResource(R.string.runner_fullscreen),
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
    ) {
      AndroidView(
        modifier = Modifier.fillMaxSize().testTag("runner_webview"),
        factory = { ctx ->
          WebView(ctx).apply {
            layoutParams =
              ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = app.allowStorage
            settings.databaseEnabled = app.allowStorage
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false

            webViewClient = WebViewClient()
            webChromeClient =
              object : WebChromeClient() {
                override fun onJsAlert(
                  view: WebView?,
                  url: String?,
                  message: String?,
                  result: JsResult?,
                ): Boolean {
                  if (result == null) return false
                  jsDialog = JsDialogState.Alert(message.orEmpty(), result)
                  return true
                }

                override fun onJsConfirm(
                  view: WebView?,
                  url: String?,
                  message: String?,
                  result: JsResult?,
                ): Boolean {
                  if (result == null) return false
                  jsDialog = JsDialogState.Confirm(message.orEmpty(), result)
                  return true
                }

                override fun onJsPrompt(
                  view: WebView?,
                  url: String?,
                  message: String?,
                  defaultValue: String?,
                  result: JsPromptResult?,
                ): Boolean {
                  if (result == null) return false
                  jsDialog =
                    JsDialogState.Prompt(
                      message = message.orEmpty(),
                      defaultValue = defaultValue.orEmpty(),
                      result = result,
                    )
                  return true
                }
              }

            tag = Triple(app.code, app.allowStorage, reloadCounter)
            loadDataWithBaseURL(baseUrl, app.code, "text/html", "UTF-8", null)
            webViewRef = this
          }
        },
        update = { webView ->
          webView.settings.domStorageEnabled = app.allowStorage
          webView.settings.databaseEnabled = app.allowStorage
          val desiredTag = Triple(app.code, app.allowStorage, reloadCounter)
          if (webView.tag != desiredTag) {
            webView.tag = desiredTag
            webView.loadDataWithBaseURL(baseUrl, app.code, "text/html", "UTF-8", null)
          }
        },
      )

      AnimatedVisibility(
        visible = isFullscreen,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
      ) {
        Surface(
          onClick = { isFullscreen = false },
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
          tonalElevation = 4.dp,
          modifier = Modifier.testTag("runner_exit_fullscreen_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.FullscreenExit,
              contentDescription = stringResource(R.string.runner_exit_fullscreen),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.runner_exit_fullscreen),
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }
      }
    }
  }

  when (val dlg = jsDialog) {
    is JsDialogState.Alert -> {
      AlertDialog(
        onDismissRequest = {
          dlg.result.cancel()
          jsDialog = null
        },
        title = { Text(app.title) },
        text = { Text(dlg.message) },
        confirmButton = {
          Button(
            onClick = {
              dlg.result.confirm()
              jsDialog = null
            }
          ) {
            Text("ঠিক আছে")
          }
        },
      )
    }
    is JsDialogState.Confirm -> {
      AlertDialog(
        onDismissRequest = {
          dlg.result.cancel()
          jsDialog = null
        },
        title = { Text(app.title) },
        text = { Text(dlg.message) },
        confirmButton = {
          Button(
            onClick = {
              dlg.result.confirm()
              jsDialog = null
            }
          ) {
            Text("হ্যাঁ")
          }
        },
        dismissButton = {
          TextButton(
            onClick = {
              dlg.result.cancel()
              jsDialog = null
            }
          ) {
            Text(stringResource(R.string.btn_cancel))
          }
        },
      )
    }
    is JsDialogState.Prompt -> {
      var promptInput by remember(dlg) { mutableStateOf(dlg.defaultValue) }
      AlertDialog(
        onDismissRequest = {
          dlg.result.cancel()
          jsDialog = null
        },
        title = { Text(app.title) },
        text = {
          OutlinedTextField(
            value = promptInput,
            onValueChange = { promptInput = it },
            label = { Text(dlg.message) },
            modifier = Modifier.fillMaxWidth(),
          )
        },
        confirmButton = {
          Button(
            onClick = {
              dlg.result.confirm(promptInput)
              jsDialog = null
            }
          ) {
            Text("ঠিক আছে")
          }
        },
        dismissButton = {
          TextButton(
            onClick = {
              dlg.result.cancel()
              jsDialog = null
            }
          ) {
            Text(stringResource(R.string.btn_cancel))
          }
        },
      )
    }
    null -> Unit
  }
}
