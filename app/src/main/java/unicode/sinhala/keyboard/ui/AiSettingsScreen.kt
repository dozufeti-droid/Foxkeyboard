package unicode.sinhala.keyboard.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import unicode.sinhala.keyboard.ai.FoxKoreanFallback
import unicode.sinhala.keyboard.ai.FoxQuickTranslator
import unicode.sinhala.keyboard.ai.WmTranslationEngine

@Composable
private fun SettingsCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun TranslationSwitch(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(uncheckedTrackColor = MaterialTheme.colorScheme.outlineVariant,
                uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline))
    }
}

@Composable
fun AiSettingsScreen() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("prefs", Context.MODE_PRIVATE) }
    val provider = "Google Gemini"
    var model by remember { mutableStateOf(prefs.getString("ai_model_$provider", "") ?: "") }
    var quickEnabled by remember { mutableStateOf(prefs.getBoolean("wm_fast_one_tap_enabled", true)) }
    var fallback by remember { mutableStateOf(FoxKoreanFallback.enabled(context)) }
    var offlineStatus by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }
    var toolsExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Gemini is the only selectable AI in this page. Keep other engines, models
    // and encrypted credentials intact for existing internal translation tools.
    LaunchedEffect(prefs) {
        val edit = prefs.edit().putString("ai_provider", provider)
        val quick = prefs.getString("wm_one_tap_provider", FoxQuickTranslator.FOLLOW)
        if (quick != FoxQuickTranslator.FOLLOW && quick != provider) {
            edit.putString("wm_one_tap_provider", provider)
        }
        edit.apply()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Manage your translation engine, Korean backup and secure API keys.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        SettingsCard("AI provider", "Used for English and Sinhala AI translation.") {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Google Gemini", style = MaterialTheme.typography.titleMedium)
                        Text("Selected provider", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("✓", style = MaterialTheme.typography.titleLarge)
                }
            }
            OutlinedTextField(value = model, onValueChange = {
                model = it; prefs.edit().putString("ai_model_$provider", it).apply()
            }, label = { Text("Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            AiConnectionControls(provider, model)
        }

        SettingsCard("Korean translation", "English → Korean") {
            Text("Papago · Primary", style = MaterialTheme.typography.titleSmall)
            HorizontalDivider()
            TranslationSwitch("Gemini fallback", "Only if Papago fails. Sends the English draft to Gemini using your saved model and API keys.", fallback) {
                fallback = it
                prefs.edit().putBoolean(FoxKoreanFallback.PREF_KEY, it).apply()
            }
            Text(if (fallback) "Papago first → Gemini on failure" else "Papago only · No Gemini fallback",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }

        SettingsCard("Translation behavior") {
            TranslationSwitch("One-tap translation", "English replaces the draft; Sinhala explains copied text. The selected language translates English independently; Korean uses Papago.", quickEnabled) {
                quickEnabled = it; prefs.edit().putBoolean("wm_fast_one_tap_enabled", it).apply()
            }
        }

        SettingsCard("Gemini configuration", "Manage encrypted credentials and existing smart-engine settings.") {
            FoxGeminiSmartControls(model)
        }

        SettingsCard("Additional translation tools", "Existing offline and advanced translation tools remain available.") {
            TextButton(onClick = { toolsExpanded = !toolsExpanded }) {
                Text(if (toolsExpanded) "Hide offline model tools" else "Show offline model tools")
            }
            if (toolsExpanded) {
                OutlinedButton(enabled = !downloading, modifier = Modifier.fillMaxWidth(), onClick = {
                    downloading = true
                    offlineStatus = "Downloading EN/KO models..."
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { WmTranslationEngine.downloadEnglishKoreanModels() }
                            offlineStatus = "English/Korean models ready"
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { offlineStatus = "Download failed. Check internet and storage." }
                        finally { downloading = false }
                    }
                }) { Text(if (downloading) "Downloading…" else "Download EN ↔ KO offline models") }
                if (offlineStatus.isNotBlank()) Text(offlineStatus, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
