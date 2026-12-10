package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VaultAppEntity
import com.example.data.VaultBackupCodec
import com.example.data.VaultDatabase
import com.example.data.VaultPreferences
import com.example.data.VaultUtils
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class VaultTab {
  ALL,
  FAVORITES,
  RECENT,
}

data class EditorDraft(
  val editingAppId: String? = null,
  val title: String = "",
  val icon: String = "🧩",
  val description: String = "",
  val code: String = "",
  val allowStorage: Boolean = false,
)

data class VaultUiState(
  val allApps: List<VaultAppEntity> = emptyList(),
  val filteredApps: List<VaultAppEntity> = emptyList(),
  val allCount: Int = 0,
  val favoriteCount: Int = 0,
  val recentCount: Int = 0,
  val selectedTab: VaultTab = VaultTab.ALL,
  val searchQuery: String = "",
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val runningApp: VaultAppEntity? = null,
  val editorDraft: EditorDraft? = null,
  val showBackupDialog: Boolean = false,
  val actionSheetApp: VaultAppEntity? = null,
  val pendingDeleteApp: VaultAppEntity? = null,
  val isLoaded: Boolean = false,
)

private data class VaultControlState(
  val selectedTab: VaultTab = VaultTab.ALL,
  val searchQuery: String = "",
  val runningAppId: String? = null,
  val editorDraft: EditorDraft? = null,
  val showBackupDialog: Boolean = false,
  val actionSheetAppId: String? = null,
  val pendingDeleteAppId: String? = null,
  val seededChecked: Boolean = false,
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {
  private val dao = VaultDatabase.getInstance(application).vaultAppDao()
  private val preferences = VaultPreferences(application)

  private val controlState = MutableStateFlow(VaultControlState())

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  val uiState: StateFlow<VaultUiState> =
    combine(
        dao.observeAllApps(),
        preferences.themeMode,
        controlState,
      ) { apps, themeMode, ctrl ->
        val query = ctrl.searchQuery.trim().lowercase()
        val tabBase =
          when (ctrl.selectedTab) {
            VaultTab.ALL -> apps
            VaultTab.FAVORITES -> apps.filter { it.isFavorite }
            VaultTab.RECENT ->
              apps
                .filter { it.openedAt > 0L }
                .sortedByDescending { it.openedAt }
                .take(12)
          }

        val filtered =
          if (query.isEmpty()) {
            tabBase
          } else {
            tabBase.filter { app ->
              app.title.lowercase().contains(query) ||
                app.description.lowercase().contains(query)
            }
          }

        VaultUiState(
          allApps = apps,
          filteredApps = filtered,
          allCount = apps.size,
          favoriteCount = apps.count { it.isFavorite },
          recentCount = apps.count { it.openedAt > 0L }.coerceAtMost(12),
          selectedTab = ctrl.selectedTab,
          searchQuery = ctrl.searchQuery,
          themeMode = themeMode,
          runningApp = ctrl.runningAppId?.let { id -> apps.firstOrNull { it.id == id } },
          editorDraft = ctrl.editorDraft,
          showBackupDialog = ctrl.showBackupDialog,
          actionSheetApp = ctrl.actionSheetAppId?.let { id -> apps.firstOrNull { it.id == id } },
          pendingDeleteApp = ctrl.pendingDeleteAppId?.let { id -> apps.firstOrNull { it.id == id } },
          isLoaded = ctrl.seededChecked,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState(),
      )

  init {
    seedInitialAppsIfNeeded()
  }

  private fun seedInitialAppsIfNeeded() {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        if (!preferences.isSeeded()) {
          val existing = dao.getAllAppsOnce()
          if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            val starterApps =
              listOf(
                VaultAppEntity(
                  id = VaultUtils.newAppId(),
                  title = "স্টপওয়াচ",
                  icon = "⏱️",
                  description = "ল্যাপ ও রিসেট সুবিধাসহ দ্রুত অফলাইন স্টপওয়াচ।",
                  code = VaultUtils.sampleStopwatchHtml,
                  allowStorage = false,
                  isFavorite = true,
                  createdAt = now,
                  updatedAt = now,
                  openedAt = 0L,
                ),
                VaultAppEntity(
                  id = VaultUtils.newAppId(),
                  title = "হিসাবের খাতা",
                  icon = "📒",
                  description = "দৈনন্দিন খরচ ও জমার সহজ তালিকা (লোকাল স্টোরেজসহ)।",
                  code = sampleLedgerHtml,
                  allowStorage = true,
                  isFavorite = false,
                  createdAt = now - 1_000L,
                  updatedAt = now - 1_000L,
                  openedAt = 0L,
                ),
              )
            dao.upsertApps(starterApps)
          }
          preferences.markSeeded()
        }
      }
      controlState.update { it.copy(seededChecked = true) }
    }
  }

  fun selectTab(tab: VaultTab) {
    controlState.update { it.copy(selectedTab = tab) }
  }

  fun updateSearchQuery(query: String) {
    controlState.update { it.copy(searchQuery = query) }
  }

  fun cycleThemeMode() {
    val next =
      when (uiState.value.themeMode) {
        ThemeMode.SYSTEM -> ThemeMode.LIGHT
        ThemeMode.LIGHT -> ThemeMode.DARK
        ThemeMode.DARK -> ThemeMode.SYSTEM
      }
    viewModelScope.launch {
      preferences.setThemeMode(next)
      val label =
        when (next) {
          ThemeMode.SYSTEM -> "সিস্টেম থিম চালু"
          ThemeMode.LIGHT -> "লাইট থিম চালু"
          ThemeMode.DARK -> "ডার্ক থিম চালু"
        }
      _messages.tryEmit(label)
    }
  }

  fun openApp(app: VaultAppEntity) {
    val now = System.currentTimeMillis()
    controlState.update {
      it.copy(
        runningAppId = app.id,
        actionSheetAppId = null,
      )
    }
    viewModelScope.launch(Dispatchers.IO) {
      dao.upsertApp(app.copy(openedAt = now))
    }
  }

  fun closeRunner() {
    controlState.update { it.copy(runningAppId = null) }
  }

  fun openNewEditor(initialTitle: String = "", initialCode: String = "") {
    val guessedTitle =
      initialTitle.trim().ifEmpty { VaultUtils.guessTitleFromHtml(initialCode) }
    controlState.update {
      it.copy(
        editorDraft =
          EditorDraft(
            editingAppId = null,
            title = guessedTitle,
            icon = "🧩",
            description = "",
            code = initialCode,
            allowStorage = false,
          ),
        actionSheetAppId = null,
      )
    }
  }

  fun openEditEditor(app: VaultAppEntity) {
    controlState.update {
      it.copy(
        editorDraft =
          EditorDraft(
            editingAppId = app.id,
            title = app.title,
            icon = app.icon,
            description = app.description,
            code = app.code,
            allowStorage = app.allowStorage,
          ),
        actionSheetAppId = null,
      )
    }
  }

  fun updateEditorDraft(transform: (EditorDraft) -> EditorDraft) {
    controlState.update { state ->
      val current = state.editorDraft ?: return@update state
      state.copy(editorDraft = transform(current))
    }
  }

  fun closeEditor() {
    controlState.update { it.copy(editorDraft = null) }
  }

  fun saveEditor(runAfterSave: Boolean) {
    val draft = controlState.value.editorDraft ?: return
    val code = draft.code.trim()
    if (code.isEmpty()) {
      _messages.tryEmit("অনুগ্রহ করে HTML কোড লিখুন বা পেস্ট করুন")
      return
    }

    val resolvedTitle =
      draft.title.trim()
        .ifEmpty { VaultUtils.guessTitleFromHtml(code) }
        .ifEmpty { "নামহীন অ্যাপ" }
    val resolvedIcon = draft.icon.trim().ifEmpty { "🧩" }
    val now = System.currentTimeMillis()
    val existing = draft.editingAppId?.let { id -> uiState.value.allApps.firstOrNull { it.id == id } }
    val newId = existing?.id ?: VaultUtils.newAppId()

    val entity =
      VaultAppEntity(
        id = newId,
        title = resolvedTitle,
        icon = resolvedIcon,
        description = draft.description.trim(),
        code = draft.code,
        allowStorage = draft.allowStorage,
        isFavorite = existing?.isFavorite ?: false,
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
        openedAt = if (runAfterSave) now else (existing?.openedAt ?: 0L),
      )

    viewModelScope.launch {
      withContext(Dispatchers.IO) { dao.upsertApp(entity) }
      controlState.update {
        it.copy(
          editorDraft = null,
          runningAppId = if (runAfterSave) newId else it.runningAppId,
        )
      }
      if (!runAfterSave) {
        _messages.tryEmit("অ্যাপ সংরক্ষিত হয়েছে")
      }
    }
  }

  fun openActionSheet(app: VaultAppEntity) {
    controlState.update { it.copy(actionSheetAppId = app.id) }
  }

  fun closeActionSheet() {
    controlState.update { it.copy(actionSheetAppId = null) }
  }

  fun toggleFavorite(app: VaultAppEntity) {
    val nextFav = !app.isFavorite
    controlState.update { it.copy(actionSheetAppId = null) }
    viewModelScope.launch(Dispatchers.IO) {
      dao.upsertApp(app.copy(isFavorite = nextFav, updatedAt = System.currentTimeMillis()))
    }
    _messages.tryEmit(if (nextFav) "প্রিয়তে যোগ করা হয়েছে" else "প্রিয় থেকে সরানো হয়েছে")
  }

  fun duplicateApp(app: VaultAppEntity) {
    val now = System.currentTimeMillis()
    val copyEntity =
      app.copy(
        id = VaultUtils.newAppId(),
        title = "${app.title} (কপি)",
        isFavorite = false,
        createdAt = now,
        updatedAt = now,
        openedAt = 0L,
      )
    controlState.update { it.copy(actionSheetAppId = null) }
    viewModelScope.launch(Dispatchers.IO) {
      dao.upsertApp(copyEntity)
    }
    _messages.tryEmit("কপি তৈরি হয়েছে")
  }

  fun requestDelete(app: VaultAppEntity) {
    controlState.update {
      it.copy(
        actionSheetAppId = null,
        pendingDeleteAppId = app.id,
      )
    }
  }

  fun cancelDelete() {
    controlState.update { it.copy(pendingDeleteAppId = null) }
  }

  fun confirmDelete() {
    val target = uiState.value.pendingDeleteApp ?: return
    controlState.update {
      it.copy(
        pendingDeleteAppId = null,
        runningAppId = if (it.runningAppId == target.id) null else it.runningAppId,
      )
    }
    viewModelScope.launch(Dispatchers.IO) {
      dao.deleteAppById(target.id)
    }
    _messages.tryEmit("অ্যাপ মুছে ফেলা হয়েছে")
  }

  fun openBackupDialog() {
    controlState.update { it.copy(showBackupDialog = true) }
  }

  fun closeBackupDialog() {
    controlState.update { it.copy(showBackupDialog = false) }
  }

  fun exportBackupJson(): String = VaultBackupCodec.exportJson(uiState.value.allApps)

  fun importBackupJson(raw: String) {
    val parsed = VaultBackupCodec.importJson(raw)
    parsed
      .onSuccess { imported ->
        if (imported.isEmpty()) {
          _messages.tryEmit("ইমপোর্ট করার মতো কোনো অ্যাপ পাওয়া যায়নি")
          return@onSuccess
        }
        viewModelScope.launch {
          withContext(Dispatchers.IO) { dao.upsertApps(imported) }
          controlState.update { it.copy(showBackupDialog = false) }
          _messages.tryEmit("${VaultUtils.toBengaliNumber(imported.size)}টি অ্যাপ ইমপোর্ট হয়েছে")
        }
      }
      .onFailure {
        _messages.tryEmit("সঠিক JSON ফরম্যাট নয়")
      }
  }

  fun notifyMessage(message: String) {
    _messages.tryEmit(message)
  }

  companion object {
    private val sampleLedgerHtml: String =
      """
      <!doctype html>
      <html lang="bn">
      <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width,initial-scale=1">
        <title>হিসাবের খাতা</title>
        <style>
          :root { color-scheme: light dark; --accent: #0b6b56; --bg: #eef3ef; --card: #fbfdfb; --ink: #10231d; --muted: #5f766c; }
          @media (prefers-color-scheme: dark) {
            :root { --accent: #7bdcb5; --bg: #07130f; --card: #0e1f19; --ink: #e6f1ea; --muted: #8aa79b; }
          }
          * { box-sizing: border-box; }
          body { margin: 0; font-family: system-ui, sans-serif; background: var(--bg); color: var(--ink); padding: 20px; }
          .wrap { max-width: 520px; margin: 0 auto; }
          .summary { background: var(--card); border-radius: 20px; padding: 20px; margin-bottom: 16px; border: 1px solid rgba(128,128,128,.16); }
          .total { font-size: 32px; font-weight: 700; color: var(--accent); margin: 4px 0 0; }
          form { display: grid; gap: 10px; background: var(--card); padding: 16px; border-radius: 18px; margin-bottom: 16px; border: 1px solid rgba(128,128,128,.16); }
          input, button { font: inherit; padding: 12px 14px; border-radius: 12px; border: 1px solid rgba(128,128,128,.25); background: transparent; color: inherit; }
          button { background: var(--accent); color: #06231b; font-weight: 700; border: 0; cursor: pointer; }
          .item { display: flex; justify-content: space-between; align-items: center; background: var(--card); padding: 14px 16px; border-radius: 14px; margin-bottom: 8px; border: 1px solid rgba(128,128,128,.12); }
          .del { background: transparent; color: var(--muted); padding: 6px 10px; font-size: 14px; }
        </style>
      </head>
      <body>
        <div class="wrap">
          <div class="summary">
            <div style="color:var(--muted);font-size:14px">মোট খরচ</div>
            <div class="total" id="total">৳ ০</div>
          </div>
          <form id="f">
            <input id="name" placeholder="খরচের বিবরণ (যেমন: বাজার)" required>
            <input id="amt" type="number" min="1" step="any" placeholder="টাকার পরিমাণ" required>
            <button type="submit">খরচ যোগ করুন</button>
          </form>
          <div id="list"></div>
        </div>
        <script>
          const KEY = 'hv_ledger_v1';
          const listEl = document.getElementById('list');
          const totalEl = document.getElementById('total');
          const bn = n => String(n).replace(/\d/g, d => '০১২৩৪৫৬৭৮৯'[d]);
          let items = [];
          try { items = JSON.parse(localStorage.getItem(KEY) || '[]'); } catch(e) {}
          function save() { try { localStorage.setItem(KEY, JSON.stringify(items)); } catch(e) {} }
          function render() {
            const sum = items.reduce((a, b) => a + Number(b.amt || 0), 0);
            totalEl.textContent = '৳ ' + bn(sum.toFixed(sum % 1 ? 2 : 0));
            listEl.innerHTML = items.map((it, idx) =>
              '<div class="item"><div><strong>' + it.name.replace(/</g,'&lt;') + '</strong></div>' +
              '<div><span>৳ ' + bn(it.amt) + '</span>' +
              '<button class="del" onclick="removeItem(' + idx + ')">✕</button></div></div>'
            ).join('');
          }
          window.removeItem = idx => { items.splice(idx, 1); save(); render(); };
          document.getElementById('f').addEventListener('submit', e => {
            e.preventDefault();
            const name = document.getElementById('name').value.trim();
            const amt = parseFloat(document.getElementById('amt').value);
            if (!name || isNaN(amt)) return;
            items.unshift({ name, amt });
            save(); render();
            e.target.reset();
          });
          render();
        </script>
      </body>
      </html>
      """.trimIndent()
  }
}
