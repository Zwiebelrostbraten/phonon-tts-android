package ai.gradium.phonon.tts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PronunciationSheet(initialLanguage: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val speechPrefs = remember(context) { context.getSharedPreferences("speech", 0) }
    var stripSsml by remember(speechPrefs) { mutableStateOf(speechPrefs.getBoolean("strip_ssml", false)) }
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ENGLISH
    var language by remember { mutableStateOf(initialLanguage.takeIf { it in Model.SUPPORTED } ?: Model.SUPPORTED.first()) }
    var rules by remember(language) { mutableStateOf(PronunciationRules.load(context, language)) }
    var picker by remember { mutableStateOf(false) }
    var editing by remember(language) { mutableStateOf<Int?>(null) }
    var pattern by remember(language) { mutableStateOf("") }
    var replacement by remember(language) { mutableStateOf("") }
    var example by remember(language) { mutableStateOf("") }
    var error by remember(language) { mutableStateOf(false) }
    fun persist(updated: List<PronunciationRule>): Boolean {
        val ok = PronunciationRules.save(context, language, updated)
        if (ok) rules = updated else error = true
        return ok
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.pronunciation_title), style = MaterialTheme.typography.headlineSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = stripSsml,
                        role = Role.Switch,
                        onValueChange = {
                            stripSsml = it
                            speechPrefs.edit().putBoolean("strip_ssml", it).apply()
                        },
                    ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ssml_title), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.ssml_hint), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = stripSsml, onCheckedChange = null)
            }
            HorizontalDivider()
            ExposedDropdownMenuBox(expanded = picker, onExpandedChange = { picker = it }) {
                val name = Locale.forLanguageTag(language).getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
                OutlinedTextField(value = name, onValueChange = {}, readOnly = true, label = { Text(stringResource(R.string.pronunciation_language)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(picker) }, modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
                ExposedDropdownMenu(expanded = picker, onDismissRequest = { picker = false }) {
                    Model.SUPPORTED.forEach { code ->
                        DropdownMenuItem(text = { Text(Locale.forLanguageTag(code).getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }) }, onClick = { language = code; picker = false })
                    }
                }
            }
            if (error) Text(stringResource(R.string.pronunciation_save_error), color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            rules.forEachIndexed { index, rule ->
                HorizontalDivider()
                Text(stringResource(R.string.pronunciation_rule_number, index + 1), style = MaterialTheme.typography.titleSmall)
                Text(rule.pattern + " → " + rule.replacement, maxLines = 3)
                val enabledLabel = stringResource(R.string.pronunciation_enabled_rule, index + 1)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = rule.enabled, onCheckedChange = { value -> persist(rules.toMutableList().apply { set(index, rule.copy(enabled = value)) }) }, modifier = Modifier.semantics { contentDescription = enabledLabel })
                    Text(stringResource(if (rule.enabled) R.string.pronunciation_enabled else R.string.pronunciation_disabled), modifier = Modifier.padding(top = 12.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { editing = index; pattern = rule.pattern; replacement = rule.replacement; example = "" }) { Text(stringResource(R.string.pronunciation_edit)) }
                    TextButton(onClick = { persist(rules.toMutableList().apply { removeAt(index) }); if (editing == index) editing = null }, enabled = editing == null) { Text(stringResource(R.string.pronunciation_delete)) }
                    TextButton(onClick = { persist(rules.toMutableList().apply { add(index - 1, removeAt(index)) }) }, enabled = index > 0 && editing == null) { Text(stringResource(R.string.pronunciation_up)) }
                    TextButton(onClick = { persist(rules.toMutableList().apply { add(index + 1, removeAt(index)) }) }, enabled = index < rules.lastIndex && editing == null) { Text(stringResource(R.string.pronunciation_down)) }
                }
            }
            if (editing == null) {
                Button(onClick = { editing = -1; pattern = ""; replacement = ""; example = "" }, enabled = rules.size < PronunciationEngine.MAX_RULES) { Text(stringResource(R.string.pronunciation_add)) }
            } else {
                HorizontalDivider()
                Text(stringResource(if (editing == -1) R.string.pronunciation_add else R.string.pronunciation_edit), style = MaterialTheme.typography.titleMedium)
                val invalid = PronunciationEngine.validate(pattern, replacement) != null
                OutlinedTextField(value = pattern, onValueChange = { if (it.length <= PronunciationEngine.MAX_PATTERN) pattern = it }, label = { Text(stringResource(R.string.pronunciation_pattern)) }, modifier = Modifier.fillMaxWidth(), isError = pattern.isNotEmpty() && invalid, singleLine = true)
                OutlinedTextField(value = replacement, onValueChange = { if (it.length <= PronunciationEngine.MAX_REPLACEMENT) replacement = it }, label = { Text(stringResource(R.string.pronunciation_replacement)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text(stringResource(R.string.pronunciation_help), style = MaterialTheme.typography.bodySmall)
                if (pattern.isNotEmpty() && invalid) Text(stringResource(R.string.pronunciation_invalid), color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                OutlinedTextField(value = example, onValueChange = { if (it.length <= 1000) example = it }, label = { Text(stringResource(R.string.pronunciation_example)) }, modifier = Modifier.fillMaxWidth())
                val preview = if (invalid) example else PronunciationEngine.compile(listOf(PronunciationRule(pattern, replacement)))(example)
                Text(stringResource(R.string.pronunciation_preview, preview), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !invalid, onClick = {
                        val index = editing ?: return@Button
                        val updated = rules.toMutableList()
                        if (index == -1) updated.add(PronunciationRule(pattern, replacement)) else updated[index] = updated[index].copy(pattern = pattern, replacement = replacement)
                        if (persist(updated)) editing = null
                    }) { Text(stringResource(R.string.pronunciation_save)) }
                    TextButton(onClick = { editing = null }) { Text(stringResource(R.string.pronunciation_cancel)) }
                }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.pronunciation_close)) }
        }
    }
}
