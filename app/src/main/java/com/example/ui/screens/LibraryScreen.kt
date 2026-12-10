package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VaultAppEntity
import com.example.data.VaultUtils
import com.example.ui.VaultTab
import com.example.ui.VaultUiState
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
  uiState: VaultUiState,
  snackbarHostState: SnackbarHostState,
  onSelectTab: (VaultTab) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onCycleTheme: () -> Unit,
  onOpenBackup: () -> Unit,
  onNewApp: () -> Unit,
  onRunApp: (VaultAppEntity) -> Unit,
  onOpenActionSheet: (VaultAppEntity) -> Unit,
  onCloseActionSheet: () -> Unit,
  onEditApp: (VaultAppEntity) -> Unit,
  onToggleFavorite: (VaultAppEntity) -> Unit,
  onDuplicateApp: (VaultAppEntity) -> Unit,
  onRequestDelete: (VaultAppEntity) -> Unit,
  onCancelDelete: () -> Unit,
  onConfirmDelete: () -> Unit,
) {
  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onNewApp,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text(stringResource(R.string.action_new_app)) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("fab_new_app"),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 164.dp),
        modifier = Modifier.fillMaxSize().widthIn(max = 960.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          VaultTopBar(
            themeMode = uiState.themeMode,
            onCycleTheme = onCycleTheme,
            onOpenBackup = onOpenBackup,
          )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
          HeroBannerCard()
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SearchField(
              query = uiState.searchQuery,
              onQueryChange = onSearchQueryChange,
            )
            FilterTabsRow(
              selectedTab = uiState.selectedTab,
              allCount = uiState.allCount,
              favoriteCount = uiState.favoriteCount,
              recentCount = uiState.recentCount,
              onSelectTab = onSelectTab,
            )
          }
        }

        if (uiState.isLoaded && uiState.allApps.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyVaultState(
              title = stringResource(R.string.empty_title),
              subtitle = stringResource(R.string.empty_subtitle),
              ctaText = stringResource(R.string.empty_cta),
              onCtaClick = onNewApp,
            )
          }
        } else if (uiState.isLoaded && uiState.filteredApps.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyVaultState(
              title = stringResource(R.string.no_match_title),
              subtitle =
                if (uiState.selectedTab == VaultTab.ALL) {
                  stringResource(R.string.no_match_all)
                } else {
                  stringResource(R.string.no_match_tab)
                },
              ctaText = null,
              onCtaClick = null,
            )
          }
        } else {
          items(items = uiState.filteredApps, key = { it.id }) { app ->
            VaultAppCard(
              app = app,
              onClick = { onRunApp(app) },
              onMoreClick = { onOpenActionSheet(app) },
            )
          }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
          Text(
            text = stringResource(R.string.footer_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
          )
        }
      }
    }
  }

  uiState.actionSheetApp?.let { app ->
    ModalBottomSheet(
      onDismissRequest = onCloseActionSheet,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(modifier = Modifier.padding(bottom = 24.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AppEmojiAvatar(appId = app.id, icon = app.icon, size = 44.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = app.title,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (app.description.isNotBlank()) {
              Text(
                text = app.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        ListItem(
          headlineContent = { Text(stringResource(R.string.sheet_run)) },
          leadingContent = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
          modifier =
            Modifier.clickable { onRunApp(app) }.testTag("sheet_run_action"),
        )
        ListItem(
          headlineContent = { Text(stringResource(R.string.sheet_edit)) },
          leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
          modifier =
            Modifier.clickable { onEditApp(app) }.testTag("sheet_edit_action"),
        )
        ListItem(
          headlineContent = {
            Text(
              stringResource(
                if (app.isFavorite) R.string.sheet_fav_remove else R.string.sheet_fav_add
              )
            )
          },
          leadingContent = {
            Icon(
              imageVector = if (app.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
              contentDescription = null,
              tint =
                if (app.isFavorite) MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          modifier =
            Modifier.clickable { onToggleFavorite(app) }.testTag("sheet_fav_action"),
        )
        ListItem(
          headlineContent = { Text(stringResource(R.string.sheet_dup)) },
          leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
          modifier =
            Modifier.clickable { onDuplicateApp(app) }.testTag("sheet_dup_action"),
        )
        ListItem(
          headlineContent = {
            Text(
              text = stringResource(R.string.sheet_del),
              color = MaterialTheme.colorScheme.error,
            )
          },
          leadingContent = {
            Icon(
              Icons.Outlined.DeleteOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
            )
          },
          modifier =
            Modifier.clickable { onRequestDelete(app) }.testTag("sheet_del_action"),
        )
      }
    }
  }

  uiState.pendingDeleteApp?.let { target ->
    AlertDialog(
      onDismissRequest = onCancelDelete,
      title = { Text(stringResource(R.string.confirm_title)) },
      text = {
        Text("“${target.title}” অ্যাপটি স্থায়ীভাবে মুছে ফেলতে চান?")
      },
      confirmButton = {
        Button(
          onClick = onConfirmDelete,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("confirm_delete_button"),
        ) {
          Text(stringResource(R.string.sheet_del))
        }
      },
      dismissButton = {
        TextButton(
          onClick = onCancelDelete,
          modifier = Modifier.testTag("cancel_delete_button"),
        ) {
          Text(stringResource(R.string.btn_cancel))
        }
      },
    )
  }
}

@Composable
private fun VaultTopBar(
  themeMode: ThemeMode,
  onCycleTheme: () -> Unit,
  onOpenBackup: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              Brush.linearGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                  )
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stringResource(R.string.brand_badge),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onPrimary,
          fontWeight = FontWeight.Bold,
        )
      }
      Text(
        text = stringResource(R.string.brand_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onOpenBackup,
        modifier = Modifier.testTag("backup_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Backup,
          contentDescription = stringResource(R.string.action_backup),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = onCycleTheme,
        modifier = Modifier.testTag("theme_button"),
      ) {
        val icon =
          when (themeMode) {
            ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
            ThemeMode.LIGHT -> Icons.Outlined.LightMode
            ThemeMode.DARK -> Icons.Outlined.DarkMode
          }
        Icon(
          imageVector = icon,
          contentDescription = stringResource(R.string.action_theme),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun HeroBannerCard() {
  val gradient =
    Brush.linearGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        )
    )
  Surface(
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    color = Color.Transparent,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.background(gradient).padding(horizontal = 20.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.hero_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = stringResource(R.string.hero_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SearchField(
  query: String,
  onQueryChange: (String) -> Unit,
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    singleLine = true,
    placeholder = {
      Text(
        text = stringResource(R.string.search_placeholder),
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    leadingIcon = {
      Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = stringResource(R.string.cd_search),
      )
    },
    trailingIcon = {
      AnimatedVisibility(visible = query.isNotEmpty()) {
        IconButton(
          onClick = { onQueryChange("") },
          modifier = Modifier.testTag("clear_search_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_clear_search),
          )
        }
      }
    },
    shape = RoundedCornerShape(16.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
      ),
    modifier = Modifier.fillMaxWidth().testTag("search_input"),
  )
}

@Composable
private fun FilterTabsRow(
  selectedTab: VaultTab,
  allCount: Int,
  favoriteCount: Int,
  recentCount: Int,
  onSelectTab: (VaultTab) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    VaultTabChip(
      label = "${stringResource(R.string.tab_all)} (${VaultUtils.toBengaliNumber(allCount)})",
      selected = selectedTab == VaultTab.ALL,
      onClick = { onSelectTab(VaultTab.ALL) },
      tag = "tab_all",
    )
    VaultTabChip(
      label = "${stringResource(R.string.tab_fav)} (${VaultUtils.toBengaliNumber(favoriteCount)})",
      selected = selectedTab == VaultTab.FAVORITES,
      onClick = { onSelectTab(VaultTab.FAVORITES) },
      tag = "tab_fav",
    )
    VaultTabChip(
      label = "${stringResource(R.string.tab_rec)} (${VaultUtils.toBengaliNumber(recentCount)})",
      selected = selectedTab == VaultTab.RECENT,
      onClick = { onSelectTab(VaultTab.RECENT) },
      tag = "tab_recent",
    )
  }
}

@Composable
private fun VaultTabChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
      )
    },
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
      ),
    border =
      FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = MaterialTheme.colorScheme.outline,
      ),
    modifier = Modifier.testTag(tag),
  )
}

@Composable
private fun VaultAppCard(
  app: VaultAppEntity,
  onClick: () -> Unit,
  onMoreClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("app_card_${app.id}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        AppEmojiAvatar(appId = app.id, icon = app.icon, size = 48.dp)

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (app.isFavorite) {
            Icon(
              imageVector = Icons.Rounded.Star,
              contentDescription = stringResource(R.string.cd_fav_badge),
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(2.dp))
          }
          IconButton(
            onClick = onMoreClick,
            modifier = Modifier.size(48.dp).testTag("app_more_${app.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.MoreVert,
              contentDescription = stringResource(R.string.cd_more),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = app.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            app.description.ifBlank {
              "HTML অ্যাপ • এক ট্যাপে চালান"
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          minLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (app.allowStorage) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Storage,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "ডেটা সেভ",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        } else {
          Spacer(modifier = Modifier.width(1.dp))
        }

        Box(
          modifier =
            Modifier.clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
              .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = stringResource(R.string.sheet_run),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AppEmojiAvatar(
  appId: String,
  icon: String,
  size: androidx.compose.ui.unit.Dp,
) {
  val isDark = isSystemInDarkTheme()
  val hue = remember(appId) { VaultUtils.hueForId(appId) }
  val bg =
    remember(hue, isDark) {
      Color.hsl(
        hue = hue,
        saturation = if (isDark) 0.35f else 0.48f,
        lightness = if (isDark) 0.22f else 0.90f,
      )
    }
  val border =
    remember(hue, isDark) {
      Color.hsl(
        hue = hue,
        saturation = if (isDark) 0.45f else 0.45f,
        lightness = if (isDark) 0.34f else 0.78f,
      )
    }

  Box(
    modifier =
      Modifier.size(size)
        .clip(RoundedCornerShape(14.dp))
        .background(bg)
        .border(1.dp, border, RoundedCornerShape(14.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = icon.ifBlank { "🧩" },
      style = MaterialTheme.typography.titleLarge,
    )
  }
}

@Composable
private fun EmptyVaultState(
  title: String,
  subtitle: String,
  ctaText: String?,
  onCtaClick: (() -> Unit)?,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (ctaText != null && onCtaClick != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onCtaClick,
          modifier = Modifier.testTag("empty_cta_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(ctaText)
        }
      }
    }
  }
}
