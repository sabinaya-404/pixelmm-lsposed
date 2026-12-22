package com.sabinaya.pixelmm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sabinaya.pixelmm.theme.PixelAcrylicCard
import com.sabinaya.pixelmm.theme.PixelDivider
import com.sabinaya.pixelmm.theme.PixelMmTheme
import com.sabinaya.pixelmm.theme.PixelSectionHeader
import com.sabinaya.pixelmm.theme.PixelSwitchRow
import com.sabinaya.pixelmm.theme.PixelThemeMode
import com.sabinaya.pixelmm.theme.ThemePreference

class ComposeSettingsActivity : ComponentActivity() {

    private val repository = mutableStateOf<RemoteSettingsStore?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository.value = PixelMmApp.service()?.let { RemoteSettingsStore(it) }

        setContent {
            val themePreference = remember { ThemePreference(this@ComposeSettingsActivity) }
            var themeMode by remember { mutableStateOf(themePreference.load()) }

            PixelMmTheme(mode = themeMode) {
                PixelSettingsScreen(
                    repository = repository.value,
                    themeMode = themeMode,
                    onThemeModeChange = {
                        themeMode = it
                        themePreference.save(it)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        repository.value = PixelMmApp.service()?.let { RemoteSettingsStore(it) }
    }
}

@Composable
fun PixelSettingsScreen(
    repository: RemoteSettingsStore?,
    themeMode: PixelThemeMode,
    onThemeModeChange: (PixelThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mediaCards by remember(repository) { mutableStateOf<Boolean?>(null) }
    var controlCenter by remember(repository) { mutableStateOf<Boolean?>(null) }
    var error by remember(repository) { mutableStateOf<String?>(null) }
    var status by remember(repository) { mutableStateOf<String?>(null) }

    val openFromManager = stringResource(R.string.settings_open_from_manager)
    val savedMessage = stringResource(R.string.settings_saved)
    val saveFailedMessage = stringResource(R.string.settings_save_failed)

    LaunchedEffect(repository) {
        val store = repository
        if (store == null) {
            mediaCards = null
            controlCenter = null
            error = openFromManager
            status = null
            return@LaunchedEffect
        }
        try {
            mediaCards = store.areMediaCardsEnabled()
            controlCenter = store.isControlCenterEnabled()
            error = null
            status = null
        } catch (t: Throwable) {
            mediaCards = null
            controlCenter = null
            error = saveFailedMessage
            status = null
        }
    }

    val loaded = mediaCards != null && controlCenter != null

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = stringResource(R.string.settings_new_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        PixelSectionHeader(
            title = stringResource(R.string.settings_appearance),
            supportingText = stringResource(R.string.settings_appearance_description),
        )
        PixelAcrylicCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    PixelThemeMode.entries.forEach { option ->
                        SegmentedButton(
                            selected = themeMode == option,
                            onClick = { onThemeModeChange(option) },
                            shape = when (option) {
                                PixelThemeMode.SYSTEM ->
                                    RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                                PixelThemeMode.DARK ->
                                    RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
                                else -> RoundedCornerShape(0.dp)
                            },
                            label = {
                                Text(option.name.lowercase().replaceFirstChar { it.uppercase() })
                            },
                        )
                    }
                }
            }
        }

        PixelSectionHeader(title = stringResource(R.string.settings_behavior))
        PixelAcrylicCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                PixelSwitchRow(
                    title = stringResource(R.string.settings_media_cards),
                    description = stringResource(R.string.settings_media_cards_description),
                    checked = mediaCards ?: false,
                    onCheckedChange = { enabled ->
                        val store = repository
                        if (store == null || mediaCards == null) {
                            error = openFromManager
                            return@PixelSwitchRow
                        }
                        val previous = mediaCards ?: enabled
                        mediaCards = enabled
                        try {
                            store.setMediaCardsEnabled(enabled)
                            status = savedMessage
                            error = null
                        } catch (t: Throwable) {
                            mediaCards = previous
                            error = saveFailedMessage
                            status = null
                        }
                    },
                    enabled = loaded,
                )
                PixelDivider()
                PixelSwitchRow(
                    title = stringResource(R.string.settings_control_center),
                    description = stringResource(R.string.settings_control_center_description),
                    checked = controlCenter ?: false,
                    onCheckedChange = { enabled ->
                        val store = repository
                        if (store == null || controlCenter == null) {
                            error = openFromManager
                            return@PixelSwitchRow
                        }
                        val previous = controlCenter ?: enabled
                        controlCenter = enabled
                        try {
                            store.setControlCenterEnabled(enabled)
                            status = savedMessage
                            error = null
                        } catch (t: Throwable) {
                            controlCenter = previous
                            error = saveFailedMessage
                            status = null
                        }
                    },
                    enabled = loaded,
                )
            }
        }

        when {
            repository == null ->
                Text(
                    text = error ?: openFromManager,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            error != null ->
                Text(
                    text = error ?: saveFailedMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            !loaded ->
                Text(
                    text = stringResource(R.string.settings_loading),
                    style = MaterialTheme.typography.bodyMedium,
                )
            else -> {
                status?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
    }
}