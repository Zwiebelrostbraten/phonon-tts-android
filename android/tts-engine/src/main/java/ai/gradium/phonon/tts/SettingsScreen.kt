package ai.gradium.phonon.tts

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.util.Locale

internal data class InstalledChoice(val id: String, val label: String, val details: String, val languages: List<String> = emptyList())
internal data class LanguageChoice(val code: String, val label: String, val effectiveId: String?)
internal fun canDownloadSelection(selected: Int, visible: List<Int>) = selected in visible
internal data class SettingsUiState(
    val installed: List<InstalledChoice> = emptyList(), val selectedInstalled: String? = null, val installedCatalog: Set<String> = emptySet(),
    val deleting: Boolean = false, val ready: Boolean = false, val busy: Boolean = false, val loading: Boolean = false,
    val error: Boolean = false, val status: String = "", val installedDetails: String = "",
    val operation: String = "", val operationError: String = "", val nativeEngineMissing: Boolean = false,
    val selectedModel: Int = 0,
    val packLabel: String = "", val packReady: Boolean = false,
    val voices: List<Pair<String, String>> = emptyList(), val selectedVoice: Int = 0,
    val sample: String = "", val rate: Int = 100, val pitch: Int = 100, val systemProsody: Boolean = true, val speaking: Boolean = false,
    val previewError: String = "", val token: String = "", val tokenStatus: String = "", val hasSavedToken: Boolean = false,
    val confirmReplacement: Boolean = false, val licenseText: String? = null,
    val automatic: Boolean = true, val languages: List<LanguageChoice> = emptyList(), val failedCatalogId: String? = null
)
internal data class SettingsActions(
    val deleteInstalled: (String) -> Unit,
    val downloadPack: () -> Unit,
    val selectInstalled: (String) -> Unit,
    val selectModel: (Int) -> Unit, val selectVoice: (Int) -> Unit,
    val editSample: (String) -> Unit, val changeRate: (Int) -> Unit, val changePitch: (Int) -> Unit, val useAndroidProsody: (Boolean) -> Unit,
    val editToken: (String) -> Unit, val saveToken: () -> Unit, val deleteToken: () -> Unit,
    val download: () -> Unit, val importModel: () -> Unit, val cancelInstall: () -> Unit,
    val preview: () -> Unit, val stopPreview: () -> Unit, val terms: () -> Unit,
    val systemSettings: () -> Unit, val confirmReplacement: () -> Unit,
    val dismissReplacement: () -> Unit, val dismissOperationError: () -> Unit,
    val licenses: () -> Unit, val dismissLicenses: () -> Unit,
    val setAutomatic: (Boolean) -> Unit, val setDefault: (String, String) -> Unit, val openFailedModel: () -> Unit
)

private val SageLight = lightColorScheme(
    primary = Color(0xFF35694D), onPrimary = Color.White,
    primaryContainer = Color(0xFFB8ECCE), onPrimaryContainer = Color(0xFF123D28),
    secondary = Color(0xFF506357), secondaryContainer = Color(0xFFD3E8D8),
    background = Color(0xFFF6FAF5), surface = Color(0xFFF6FAF5),
    surfaceContainer = Color(0xFFEAF0E9), surfaceContainerLow = Color(0xFFF0F5EE),
    onSurface = Color(0xFF18201A), onSurfaceVariant = Color(0xFF424B44), outline = Color(0xFF737D74)
)
private val SageDark = darkColorScheme(
    primary = Color(0xFF9DD5B3), onPrimary = Color(0xFF003921),
    primaryContainer = Color(0xFF1B5037), onPrimaryContainer = Color(0xFFB8ECCE),
    secondary = Color(0xFFB7CCBD), secondaryContainer = Color(0xFF394C40),
    background = Color(0xFF0E1510), surface = Color(0xFF0E1510),
    surfaceContainer = Color(0xFF1A231C), surfaceContainerLow = Color(0xFF151D17),
    onSurface = Color(0xFFDFE7DD), onSurfaceVariant = Color(0xFFBFC9BF), outline = Color(0xFF89948A)
)

private enum class ModelSheet { Closed, Source, Catalog, Defaults, Pronunciation }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreen(state: SettingsUiState, actions: SettingsActions) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val localeList = LocalConfiguration.current.locales
    val displayLocale = localeList[0] ?: Locale.ENGLISH
    val recommendedLanguage = Routing.matchLanguage((0 until localeList.size()).map { localeList[it].toLanguageTag() }, Model.SUPPORTED)
    val colors = if (Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) SageDark else SageLight
    MaterialTheme(colorScheme = colors, typography = Typography(), shapes = Shapes()) {
        ReleaseCheck()
        var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
        var modelSheet by rememberSaveable { mutableStateOf(ModelSheet.Closed) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var tokenEditorOpen by rememberSaveable { mutableStateOf(false) }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge) }) }
        ) { padding ->
            BoxWithConstraints(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
                val horizontalPadding = if (maxWidth < 400.dp) 16.dp else 24.dp
                Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = horizontalPadding, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionLabel(stringResource(R.string.installed_model))
                            if (state.busy || state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                            if (state.operation.isNotBlank()) Text(state.operation, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (state.operationError.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth().testTag("operation_error_banner"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                ) {
                                    Column(
                                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            state.operationError,
                                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            if (state.failedCatalogId != null) TextButton(onClick = actions.openFailedModel, modifier = Modifier.heightIn(min = 48.dp).testTag("open_failed_model_button")) { Text(stringResource(R.string.open_failed_model)) }
                                            TextButton(
                                                onClick = actions.dismissOperationError,
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("dismiss_error_button"),
                                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                                            ) {
                                                Text(stringResource(R.string.dismiss))
                                            }
                                        }
                                    }
                                }
                            }
                            if (state.busy && !state.deleting) OutlinedButton(onClick = actions.cancelInstall, modifier = Modifier.testTag("cancel_install_button")) { Text(stringResource(R.string.cancel)) }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = MaterialTheme.shapes.medium, color = if (state.error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer) {
                                    val ink = if (state.error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                    Canvas(Modifier.padding(14.dp).size(24.dp)) {
                                        if (state.error) {
                                            drawLine(ink, Offset(size.width / 2, 2.dp.toPx()), Offset(size.width / 2, 14.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                                            drawCircle(ink, 1.5.dp.toPx(), Offset(size.width / 2, 21.dp.toPx()))
                                        } else {
                                            listOf(8f, 16f, 24f, 16f, 8f).forEachIndexed { index, height ->
                                                val x = (index * 5 + 2).dp.toPx()
                                                drawLine(ink, Offset(x, (24f - height).dp.toPx() / 2), Offset(x, (24f + height).dp.toPx() / 2), 2.dp.toPx(), StrokeCap.Round)
                                            }
                                        }
                                    }
                                }
                                Text(state.status, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleLarge, color = if (state.error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                                if (state.installed.isNotEmpty()) {
                                    Row {
                                        IconButton(onClick = { modelSheet = ModelSheet.Defaults }, enabled = !state.busy,
                                            modifier = Modifier.testTag("model_settings_button")) {
                                            Icon(painterResource(R.drawable.ic_model_settings), stringResource(R.string.model_defaults))
                                        }
                                        FilledTonalIconButton(onClick = { modelSheet = ModelSheet.Source }, enabled = !state.busy,
                                            modifier = Modifier.testTag("add_model_button")) {
                                            Icon(painterResource(R.drawable.ic_add_model), stringResource(R.string.add_model))
                                        }
                                    }
                                }
                            }
                            if (state.installed.isEmpty() && !state.busy) {
                                Button(onClick = { modelSheet = ModelSheet.Source },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("empty_add_model_button")) {
                                    Icon(painterResource(R.drawable.ic_add_model), null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.add_model))
                                }
                            }
                            Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.installed.forEach { entry ->
                                    val selected = entry.id == state.selectedInstalled
                                    ModelChoiceRow(entry.label, entry.details, selected, !state.busy,
                                        onClick = { actions.selectInstalled(entry.id) },
                                        trailingAction = {
                                            val label = stringResource(R.string.delete_model_label, entry.label)
                                            IconButton(onClick = { deleteId = entry.id }, enabled = !state.busy,
                                                modifier = Modifier.semantics { contentDescription = label }) {
                                                Canvas(Modifier.size(20.dp)) {
                                                    val ink = colors.onSurfaceVariant
                                                    drawLine(ink, Offset(size.width * .2f, size.height * .25f), Offset(size.width * .8f, size.height * .25f), 2.dp.toPx())
                                                    drawRect(ink, Offset(size.width * .3f, size.height * .35f), androidx.compose.ui.geometry.Size(size.width * .4f, size.height * .55f))
                                                }
                                            }
                                        })
                                }
                            }
                            if (state.nativeEngineMissing && state.installed.isNotEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth().testTag("native_engine_notice"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) {
                                    Text(
                                        stringResource(R.string.native_engine_missing_notice),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    if (state.ready && !state.nativeEngineMissing) {
                        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (dark) .35f else .28f)) {
                            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                SectionLabel(stringResource(R.string.voice_preview))
                                VoiceSelect(state, actions)
                                if (state.packLabel.isNotBlank() && !state.packReady) {
                                    TextButton(onClick = actions.downloadPack, enabled = !state.busy) { Text(state.packLabel) }
                                }
                                OutlinedTextField(value = state.sample, onValueChange = actions.editSample, label = { Text(stringResource(R.string.sample_text)) }, modifier = Modifier.fillMaxWidth().testTag("sample_text_input"), minLines = 3, maxLines = 7, shape = MaterialTheme.shapes.medium)
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .toggleable(
                                            value = state.systemProsody,
                                            role = Role.Switch,
                                            onValueChange = actions.useAndroidProsody,
                                        )
                                        .testTag("follow_system_prosody"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.system_prosody), style = MaterialTheme.typography.titleSmall)
                                        if (state.systemProsody) Text(
                                            stringResource(R.string.preview_rate, state.rate) + " · " + stringResource(R.string.preview_pitch, state.pitch),
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                    Switch(
                                        checked = state.systemProsody,
                                        onCheckedChange = null,
                                        modifier = Modifier.clearAndSetSemantics { },
                                    )
                                }
                                if (!state.systemProsody) {
                                    PreviewSlider(stringResource(R.string.preview_rate, state.rate), state.rate, 300, actions.changeRate)
                                    PreviewSlider(stringResource(R.string.preview_pitch, state.pitch), state.pitch, 200, actions.changePitch)
                                }
                                Button(onClick = actions.preview, enabled = state.sample.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("preview_button")) { Text(stringResource(R.string.preview)) }
                                if (state.speaking) OutlinedButton(onClick = actions.stopPreview, modifier = Modifier.fillMaxWidth().testTag("stop_preview_button")) { Text(stringResource(R.string.stop_preview)) }
                                if (state.previewError.isNotBlank()) Text(state.previewError, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            }
                        }
                    }
                    HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { modelSheet = ModelSheet.Pronunciation }, modifier = Modifier.heightIn(min = 48.dp).testTag("edit_pronunciation")) {
                            Text(stringResource(R.string.pronunciation_title))
                        }
                        TextButton(onClick = actions.systemSettings, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.system_settings)) }
                        TextButton(onClick = actions.licenses, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.licenses)) }
                        Text(stringResource(R.string.about_fork), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        if (modelSheet == ModelSheet.Pronunciation) {
            PronunciationSheet(state.voices.getOrNull(state.selectedVoice)?.first ?: recommendedLanguage ?: "en") {
                modelSheet = ModelSheet.Closed
            }
        }
        if (modelSheet == ModelSheet.Source) {
            ModalBottomSheet(onDismissRequest = { modelSheet = ModelSheet.Closed }) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.add_model), style = MaterialTheme.typography.headlineSmall)
                    FilledTonalButton(onClick = {
                        searchQuery = ""
                        tokenEditorOpen = false
                        modelSheet = ModelSheet.Catalog
                    }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("choose_download_button")) {
                        Text(stringResource(R.string.choose_download))
                    }
                    OutlinedButton(onClick = {
                        modelSheet = ModelSheet.Closed
                        actions.importModel()
                    }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("import_model_button")) {
                        Text(stringResource(R.string.local_import))
                    }
                }
            }
        }
        if (modelSheet == ModelSheet.Defaults) {
            ModalBottomSheet(onDismissRequest = { modelSheet = ModelSheet.Closed }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.model_defaults), style = MaterialTheme.typography.headlineSmall)
                    val prefs = remember(context) { context.getSharedPreferences("speech", Context.MODE_PRIVATE) }
                    var detectionEnabled by remember(prefs) {
                        mutableStateOf(prefs.getBoolean(LanguageFallback.DETECTION_KEY, true))
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = detectionEnabled,
                                enabled = !state.busy,
                                role = Role.Switch,
                                onValueChange = { enabled ->
                                    detectionEnabled = enabled
                                    prefs.edit().putBoolean(LanguageFallback.DETECTION_KEY, enabled).apply()
                                }
                            )
                            .testTag("auto_detect_switch"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.auto_detect), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.auto_detect_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = detectionEnabled,
                            onCheckedChange = null,
                            enabled = !state.busy,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = state.automatic,
                                enabled = !state.busy,
                                role = Role.Switch,
                                onValueChange = actions.setAutomatic,
                            )
                            .testTag("automatic_selection_switch"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.automatic_selection), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.automatic_selection_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.automatic,
                            onCheckedChange = null,
                            enabled = !state.busy,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                    if (!state.automatic) state.languages.forEach { language ->
                        LanguageDefaultSelect(language, state.installed.filter { language.code in it.languages }, actions, !state.busy)
                    }
                }
            }
        }
        if (modelSheet == ModelSheet.Catalog) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val catalogLabels = ModelCatalog.all.map { stringResource(it.label) }
            val filtered = remember(searchQuery, catalogLabels, displayLocale) {
                ModelCatalog.all.mapIndexedNotNull { index, model ->
                    if (CatalogFilter.matches(model, catalogLabels[index], searchQuery, displayLocale)) index to model else null
                }
            }
            val selectedModel = ModelCatalog.all[state.selectedModel.coerceIn(0, ModelCatalog.all.lastIndex)]
            val selectedLabel = catalogLabels[state.selectedModel.coerceIn(0, catalogLabels.lastIndex)]
            ModalBottomSheet(
                onDismissRequest = { modelSheet = ModelSheet.Closed; searchQuery = "" },
                sheetState = sheetState,
            ) {
                Column(
                    Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SectionLabel(stringResource(R.string.model_actions))
                        if (searchQuery.isNotBlank()) {
                            Text(
                                stringResource(R.string.search_results_count, filtered.size, ModelCatalog.all.size),
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.search_models_placeholder)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        leadingIcon = { SearchIcon(MaterialTheme.colorScheme.onSurfaceVariant) },
                        trailingIcon = {
                            AnimatedVisibility(visible = searchQuery.isNotBlank()) {
                                val clearDesc = stringResource(R.string.clear_search)
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("clear_model_search").semantics { contentDescription = clearDesc },
                                ) {
                                    ClearIcon(MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("model_search_input"),
                    )
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                            .selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (filtered.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Column(
                                    Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.no_matching_models, searchQuery.trim()),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FilledTonalButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("empty_clear_search_button"),
                                    ) {
                                        Text(stringResource(R.string.clear_search))
                                    }
                                }
                            }
                        } else {
                            filtered.forEach { (index, model) ->
                                val badge = if (model.languages.size > 1) "${model.languages.size}×" else model.languages.first().uppercase(Locale.ROOT)
                                ModelChoiceRow(
                                    catalogLabels[index],
                                    stringResource(R.string.model_details, model.total / 1_000_000.0, if (model.gated) "CC-BY-NC 4.0" else "Apache 2.0"),
                                    state.selectedModel == index,
                                    !state.busy,
                                    onClick = { actions.selectModel(index) },
                                    annotations = listOfNotNull(
                                        if (model.id in state.installedCatalog) stringResource(R.string.already_installed) else null,
                                        if (recommendedLanguage != null && recommendedLanguage in model.languages) stringResource(R.string.recommended) else null,
                                    ),
                                    badge = badge,
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.selected_model_summary, selectedLabel),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (selectedModel.gated) {
                            val showTokenEditor = !state.hasSavedToken || tokenEditorOpen || state.token.isNotBlank()
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    state.tokenStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = actions.terms, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(stringResource(R.string.open_terms))
                                    }
                                    if (state.hasSavedToken) {
                                        TextButton(
                                            onClick = { tokenEditorOpen = !tokenEditorOpen },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_token_editor_button"),
                                        ) {
                                            Text(stringResource(if (showTokenEditor) R.string.hide_token_editor else R.string.manage_token))
                                        }
                                    }
                                }
                            }
                            AnimatedVisibility(visible = showTokenEditor) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.gated_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    OutlinedTextField(
                                        value = state.token,
                                        onValueChange = actions.editToken,
                                        label = { Text(stringResource(R.string.hf_token)) },
                                        supportingText = { Text(stringResource(R.string.token_hint)) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("hf_token_input"),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(onClick = { actions.saveToken(); tokenEditorOpen = false }, enabled = state.token.isNotBlank(), modifier = Modifier.testTag("save_token_button")) {
                                            Text(stringResource(R.string.save_token))
                                        }
                                        TextButton(onClick = actions.deleteToken, modifier = Modifier.testTag("delete_token_button")) {
                                            Text(stringResource(R.string.delete_token))
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(stringResource(R.string.free_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { modelSheet = ModelSheet.Closed; searchQuery = ""; actions.download() },
                            enabled = !state.busy && canDownloadSelection(state.selectedModel, filtered.map { it.first }) && (!selectedModel.gated || state.token.isBlank()),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("download_model_button"),
                        ) {
                            Text(stringResource(R.string.model_with_voices))
                        }
                    }
                }
            }
        }
        state.installed.firstOrNull { it.id == deleteId }?.let { entry ->
            AlertDialog(onDismissRequest = { deleteId = null },
                title = { Text(stringResource(R.string.delete_model_label, entry.label)) },
                text = { Text(stringResource(R.string.delete_model_message, entry.label)) },
                confirmButton = { TextButton(enabled = !state.busy, onClick = {
                    deleteId = null; actions.deleteInstalled(entry.id)
                }) { Text(stringResource(R.string.delete_model_confirm)) } },
                dismissButton = { TextButton(onClick = { deleteId = null }) { Text(stringResource(android.R.string.cancel)) } })
        }
        if (state.confirmReplacement) AlertDialog(onDismissRequest = actions.dismissReplacement,
            title = { Text(stringResource(R.string.replace_title)) }, text = { Text(stringResource(R.string.replace_message)) },
            confirmButton = { TextButton(onClick = actions.confirmReplacement) { Text(stringResource(R.string.replace_confirm)) } },
            dismissButton = { TextButton(onClick = actions.dismissReplacement) { Text(stringResource(android.R.string.cancel)) } })
        state.licenseText?.let { text -> AlertDialog(onDismissRequest = actions.dismissLicenses,
            title = { Text(stringResource(R.string.licenses)) },
            text = { SelectionContainer { Text(text, Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), style = MaterialTheme.typography.bodySmall) } },
            confirmButton = { TextButton(onClick = actions.dismissLicenses) { Text(stringResource(android.R.string.ok)) } }) }
    }
}


@Composable private fun PreviewSlider(label: String, value: Int, maximum: Int, change: (Int) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Slider(value = value.toFloat(), onValueChange = { change(it.toInt().coerceIn(50, maximum)) },
            valueRange = 50f..maximum.toFloat(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .semantics { contentDescription = label })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun LanguageDefaultSelect(language: LanguageChoice, choices: List<InstalledChoice>, actions: SettingsActions, enabled: Boolean) {
    var expanded by remember(language.code) { mutableStateOf(false) }
    val selected = choices.firstOrNull { it.id == language.effectiveId }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (enabled) expanded = it }) {
        OutlinedTextField(value = selected?.label.orEmpty(), onValueChange = {}, readOnly = true, enabled = enabled,
            label = { Text(stringResource(R.string.default_for_language, language.label)) },
            supportingText = { Text(stringResource(R.string.effective_default)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag("language_default_" + language.code))
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { choice -> DropdownMenuItem(text = { Text(choice.label) }, onClick = { actions.setDefault(language.code, choice.id); expanded = false }) }
        }
    }
}

@Composable private fun SectionLabel(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable private fun SearchIcon(tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension * 0.31f
        val center = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(tint, radius, center, style = Stroke(width = stroke))
        drawLine(
            tint,
            Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            Offset(size.width * 0.86f, size.height * 0.86f),
            stroke,
            StrokeCap.Round,
        )
    }
}

@Composable private fun ClearIcon(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val stroke = 2.dp.toPx()
        val inset = size.minDimension * 0.22f
        drawLine(tint, Offset(inset, inset), Offset(size.width - inset, size.height - inset), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width - inset, inset), Offset(inset, size.height - inset), stroke, StrokeCap.Round)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun VoiceSelect(state: SettingsUiState, actions: SettingsActions) {
    var expanded by remember { mutableStateOf(false) }
    val defaultLabel = stringResource(R.string.default_voice)
    val displayLocale = LocalConfiguration.current.locales[0] ?: Locale.ENGLISH
    fun label(choice: Pair<String, String>): String {
        val speaker = if (choice.second == "default") defaultLabel else BundledVoices.label(choice.second)
        return "$speaker · ${Locale.forLanguageTag(choice.first).getDisplayLanguage(displayLocale)}"
    }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value = state.voices.getOrNull(state.selectedVoice)?.let { label(it) }.orEmpty(), onValueChange = {}, readOnly = true,
            label = { Text(stringResource(R.string.voice)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.voices.forEachIndexed { index, voice -> DropdownMenuItem(text = { Text(label(voice)) }, onClick = { actions.selectVoice(index); expanded = false }) }
        }
    }
}

/** The radio is centered against the complete text block in both model pickers. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelChoiceRow(
    title: String,
    details: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    annotations: List<String> = emptyList(),
    badge: String? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(
                    selected = selected,
                    onClick = null,
                    enabled = enabled,
                    modifier = Modifier.size(24.dp).clearAndSetSemantics { },
                )
                if (badge != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            badge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (annotations.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            annotations.forEach { note ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) MaterialTheme.colorScheme.surface.copy(alpha = 0.72f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                ) {
                                    Text(
                                        note,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            trailingAction?.invoke()
        }
    }
}