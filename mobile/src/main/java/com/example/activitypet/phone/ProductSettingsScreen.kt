package com.example.activitypet.phone

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.activitypet.engine.AppLanguage
import com.example.activitypet.engine.PhoneAppState
import com.example.activitypet.engine.PetGameEngine
import com.example.activitypet.engine.ProgressBackupCodec
import com.example.activitypet.engine.ProgressBackupPreview
import com.example.activitypet.engine.ProgressWriteResult
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Product controls are deliberately separate from the legacy avatar/profile editor. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ProductSettingsScreen(
    state: PhoneAppState,
    hasHealthPermission: Boolean,
    onEditProfile: () -> Unit,
    onConnectHealth: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) { PhoneRepository.get(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val ru = state.language == AppLanguage.RU
    fun copy(russian: String, english: String) = if (ru) russian else english
    var water by rememberSaveable(state.profile.manualWaterMl) { mutableStateOf(state.profile.manualWaterMl?.toString().orEmpty()) }
    var steps by rememberSaveable(state.profile.manualStepGoal) { mutableStateOf(state.profile.manualStepGoal?.toString().orEmpty()) }
    var sleep by rememberSaveable(state.profile.manualSleepHours) { mutableStateOf(state.profile.manualSleepHours?.toString().orEmpty()) }
    val automatic = remember(state.profile) {
        PetGameEngine.buildTargets(state.profile.copy(manualWaterMl = null, manualStepGoal = null, manualSleepHours = null))
    }
    val waterValue = water.trim().toIntOrNull()
    val stepValue = steps.trim().toIntOrNull()
    val sleepValue = sleep.trim().replace(',', '.').toFloatOrNull()
    val waterValid = water.isBlank() || (waterValue != null && waterValue in 500..6000)
    val stepsValid = steps.isBlank() || (stepValue != null && stepValue in 500..50000)
    val sleepValid = sleep.isBlank() || (sleepValue != null && sleepValue.isFinite() && sleepValue in 4f..12f)
    val goalsChanged = !waterValid || !stepsValid || !sleepValid ||
        waterValue != state.profile.manualWaterMl || stepValue != state.profile.manualStepGoal ||
        sleepValue != state.profile.manualSleepHours
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<ByteArray?>(null) }
    var preview by remember { mutableStateOf<ProgressBackupPreview?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var pendingNavigation by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun navigate(action: () -> Unit) {
        if (goalsChanged) pendingNavigation = action else action()
    }
    var reminders by remember { mutableStateOf(WaterReminderScheduler.isEnabled(context)) }
    var notificationAllowed by remember { mutableStateOf(WaterReminderScheduler.canPostNotifications(context)) }
    var healthSdk by remember { mutableIntStateOf(runCatching { HealthConnectClient.getSdkStatus(context) }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reminders = WaterReminderScheduler.isEnabled(context)
                notificationAllowed = WaterReminderScheduler.canPostNotifications(context)
                healthSdk = runCatching { HealthConnectClient.getSdkStatus(context) }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        WaterReminderScheduler.setEnabled(context, granted)
        reminders = granted
        notificationAllowed = WaterReminderScheduler.canPostNotifications(context)
        feedback = if (granted && notificationAllowed) copy("Напоминания включены с 10:00 до 20:00.", "Reminders enabled between 10:00 and 20:00.")
        else copy("Уведомления не разрешены. Разрешение можно изменить в настройках Android.", "Notifications are not allowed. You can change permission in Android settings.")
    }
    fun setReminders(enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            WaterReminderScheduler.setEnabled(context, enabled)
            reminders = enabled
            notificationAllowed = WaterReminderScheduler.canPostNotifications(context)
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                withContext(Dispatchers.IO) {
                    val bytes = repository.exportProgressBackup()
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes); it.flush() }
                        ?: error("No output stream")
                }
                feedback = copy("Копия сохранена в выбранный файл.", "Backup saved to the selected file.")
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) {
                feedback = copy("Не удалось сохранить копию. Выбери другое место и повтори.", "Could not save the backup. Choose another location and try again.")
            } finally { busy = false }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val (bytes, checked) = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            require(output.size().toLong() + count <= ProgressBackupCodec.MAX_BYTES.toLong())
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    } ?: error("No input stream")
                    bytes to repository.previewProgressBackup(bytes)
                }
                pendingImport = bytes
                preview = checked
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) {
                feedback = copy("Файл не подходит: копия повреждена, слишком большая или создана более новой версией. Прогресс не изменён.", "This backup is invalid, too large or from a newer version. Your progress was not changed.")
            } finally { busy = false }
        }
    }

    MaterialTheme(colorScheme = storySettingsColors()) {
    Column(Modifier.fillMaxSize()
        .background(Brush.verticalGradient(listOf(StoryPalette.Ink, StoryPalette.Plum, StoryPalette.Ink)))
        .semantics { testTagsAsResourceId = true }.testTag("product_settings_screen")) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(14.dp), color = StoryPalette.Plum, border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .6f))) {
                IconButton(onClick = { navigate(onBack) }, enabled = !busy, modifier = Modifier.size(48.dp).testTag("product_settings_back")) {
                    Icon(Icons.Outlined.ArrowBack, copy("Назад", "Back"), tint = if (busy) StoryPalette.Muted else StoryPalette.Gold)
                }
            }
            Box(Modifier.weight(1f)) {
                StoryTitle(title = copy("Настройки", "Settings"), subtitle = copy("Твой путь · твои правила", "Your journey · your choices"))
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 16.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            feedback?.let {
                StoryPanel(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Text(it, color = StoryPalette.Gold, modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
            StoryPanel(modifier = Modifier.fillMaxWidth(), parchment = true, contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    StoryIcon(StoryIconKind.SCROLL, Modifier.size(58.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(copy("Путеводитель героя", "Your hero's guide"), color = StoryPalette.Ink, fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(copy("Цели, напоминания и память твоего пути.", "Goals, reminders and the memory of your journey."), color = StoryPalette.Ink.copy(alpha = .78f), fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
            SettingsPanel(copy("Твои цели на день", "Your daily goals"), StoryIconKind.STEPS) {
                Text(copy("Оставь поле пустым, чтобы использовать расчёт по профилю. Цели помогают вести дневник и не являются назначением нагрузки.", "Leave a field empty to use your profile estimate. Goals help your diary; they are not exercise prescriptions."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = water, onValueChange = { if (it.length <= 6) water = it }, enabled = !busy,
                    shape = RoundedCornerShape(14.dp), leadingIcon = { StoryIcon(StoryIconKind.WATER, Modifier.size(32.dp)) },
                    label = { Text(copy("Вода, мл", "Water, ml")) }, placeholder = { Text("${automatic.waterMl}") },
                    supportingText = { Text(copy("500–6000 мл · автоматически: ${automatic.waterMl}", "500–6000 ml · automatic: ${automatic.waterMl}")) },
                    isError = !waterValid, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_goal_water"))
                OutlinedTextField(value = steps, onValueChange = { if (it.length <= 6) steps = it }, enabled = !busy,
                    shape = RoundedCornerShape(14.dp), leadingIcon = { StoryIcon(StoryIconKind.STEPS, Modifier.size(32.dp)) },
                    label = { Text(copy("Шаги", "Steps")) }, placeholder = { Text("${automatic.stepGoal}") },
                    supportingText = { Text(copy("500–50000 · автоматически: ${automatic.stepGoal}", "500–50000 · automatic: ${automatic.stepGoal}")) },
                    isError = !stepsValid, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_goal_steps"))
                OutlinedTextField(value = sleep, onValueChange = { if (it.length <= 5) sleep = it }, enabled = !busy,
                    shape = RoundedCornerShape(14.dp), leadingIcon = { StoryIcon(StoryIconKind.SLEEP, Modifier.size(32.dp)) },
                    label = { Text(copy("Сон, часы", "Sleep, hours")) }, placeholder = { Text("${automatic.sleepGoalHours}") },
                    supportingText = { Text(copy("4–12 ч · автоматически: ${automatic.sleepGoalHours}", "4–12 h · automatic: ${automatic.sleepGoalHours}")) },
                    isError = !sleepValid, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_goal_sleep"))
                StoryActionButton(text = copy("Сохранить цели", "Save goals"), onClick = {
                    scope.launch {
                        busy = true
                        try {
                            val profile = state.profile.copy(manualWaterMl = waterValue, manualStepGoal = stepValue, manualSleepHours = sleepValue)
                            val saved = withContext(Dispatchers.IO) { repository.updateProfile(profile) }
                            check(saved != ProgressWriteResult.FAILED)
                            feedback = copy("Цели сохранены. Они учитываются в дневнике и состоянии духа.", "Goals saved. Your diary and spirit now use them.")
                        } catch (cancelled: CancellationException) { throw cancelled
                        } catch (_: Exception) { feedback = copy("Не удалось сохранить цели. Повтори попытку.", "Could not save goals. Please try again.")
                        } finally { busy = false }
                    }
                }, enabled = !busy && waterValid && stepsValid && sleepValid, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("product_goals_save"))
                TextButton(onClick = { water = ""; steps = ""; sleep = "" }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(copy("Выбрать расчётные цели", "Use profile estimates"))
                }
            }
            SettingsPanel(copy("Профиль и язык", "Profile and language"), StoryIconKind.JOURNAL) {
                Text("${state.profile.name} · ${languageDisplayName(state.language)}", style = MaterialTheme.typography.bodyMedium)
                SettingsSecondaryAction(icon = StoryIconKind.JOURNAL, onClick = { navigate(onEditProfile) }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(copy("Профиль, язык и внешний вид", "Profile, language and appearance"))
                }
            }
            SettingsPanel(copy("Подключения", "Connections"), StoryIconKind.WORLD) {
                Text("Health Connect", fontWeight = FontWeight.SemiBold)
                Text(when {
                    healthSdk != HealthConnectClient.SDK_AVAILABLE -> copy("Недоступен или требует обновления. Дневник и игра работают без него.", "Unavailable or needs updating. Your diary and game still work.")
                    hasHealthPermission -> copy("Есть доступ к части данных. Синхронизируются только разрешённые и доступные показатели.", "Some data access is granted. Only permitted, available readings are synced.")
                    else -> copy("Доступ не разрешён. Подключи нужные показатели по своему выбору.", "Access is not granted. Choose which readings to connect.")
                }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SettingsSecondaryAction(icon = StoryIconKind.WORLD, onClick = onConnectHealth, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(copy("Подключить или обновить доступ", "Connect or update access")) }
                Text(copy("AI-анализ питания и помощник", "Food AI and assistant"), fontWeight = FontWeight.SemiBold)
                Text(when (AiGatewayConfiguration.state()) {
                    AiGatewayState.NOT_CONFIGURED -> copy("Сервис не подключён. Записывай питание вручную; камера тренировок работает на устройстве.", "The service is not configured. Use the manual diary; workout detection runs on your device.")
                    AiGatewayState.AUTH_REQUIRED -> copy("Сервер настроен, но требуется действующий доступ. Анализ пока недоступен.", "A gateway is configured but valid access is required. Analysis is unavailable for now.")
                    AiGatewayState.READY_UNVERIFIED -> copy("Подключение настроено. Доступность сервиса проверится при запросе анализа.", "Connection is configured. Service availability is checked when you request analysis.")
                }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SettingsPanel(copy("Напоминания о воде", "Water reminders"), StoryIconKind.WATER) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(copy("Напоминать с 10:00 до 20:00", "Remind between 10:00 and 20:00"), modifier = Modifier.weight(1f))
                    Switch(checked = reminders, onCheckedChange = { setReminders(it) }, enabled = !busy,
                        modifier = Modifier.semantics { contentDescription = copy("Напоминания о воде", "Water reminders") })
                }
                Text(if (reminders && !notificationAllowed) copy("Android блокирует уведомления. Разреши их в системных настройках.", "Android is blocking notifications. Allow them in system settings.")
                    else copy("Напоминания приблизительные: Android может задержать их для экономии батареи. После достижения цели они прекращаются.", "Reminders are approximate: Android may delay them to save battery. They stop after you reach your goal."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!notificationAllowed) TextButton(onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                    } catch (_: ActivityNotFoundException) {
                        feedback = copy("Открой разрешения уведомлений в настройках Android.", "Open notification permissions in Android settings.")
                    }
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(copy("Настройки Android", "Android settings")) }
            }
            SettingsPanel(copy("Твой прогресс", "Your progress"), StoryIconKind.SCROLL) {
                Text(copy("Копия содержит профиль, личные записи и награды. Фотографии и незаконченные забеги в неё не входят. Файл не зашифрован — выбери личное место хранения.", "A backup contains your profile, personal records and rewards. Photos and unfinished runs are excluded. The file is not encrypted; choose private storage."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SettingsSecondaryAction(icon = StoryIconKind.SCROLL, onClick = { export.launch("PawHero-${state.stats.date}.json") }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("product_backup_export")) { Text(copy("Сохранить копию", "Save a backup")) }
                SettingsSecondaryAction(icon = StoryIconKind.JOURNAL, onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("product_backup_import")) { Text(copy("Восстановить из файла", "Restore from file")) }
                TextButton(onClick = { context.startActivity(Intent(context, HealthConnectRationaleActivity::class.java)) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(copy("Какие данные использует PawHero", "How PawHero uses your data")) }
                TextButton(onClick = { confirmReset = true }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(copy("Сбросить локальный прогресс…", "Reset local progress…")) }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                StoryIcon(StoryIconKind.FLAME, Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("PawHero ${BuildConfig.VERSION_NAME}", color = StoryPalette.Muted, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    BackHandler(enabled = goalsChanged && !busy) { navigate(onBack) }
    BackHandler(enabled = busy) { /* Keep an atomic import/reset or document write attached to its UI. */ }
    if (pendingNavigation != null) AlertDialog(
        onDismissRequest = { pendingNavigation = null },
        shape = RoundedCornerShape(18.dp),
        containerColor = StoryPalette.Plum,
        title = { SettingsDialogHeading(copy("Цели не сохранены", "Goals are not saved"), StoryIconKind.STEPS) },
        text = { Text(copy("Остаться и сохранить изменения или выйти без них?", "Stay and save your changes, or leave without them?")) },
        confirmButton = { TextButton(onClick = { val action = pendingNavigation; pendingNavigation = null; action?.invoke() }) { Text(copy("Выйти без сохранения", "Leave without saving")) } },
        dismissButton = { TextButton(onClick = { pendingNavigation = null }) { Text(copy("Остаться", "Stay")) } },
    )
    val checked = preview
    if (checked != null) AlertDialog(onDismissRequest = { if (!busy) { preview = null; pendingImport = null } },
        shape = RoundedCornerShape(18.dp),
        containerColor = StoryPalette.Plum,
        title = { SettingsDialogHeading(copy("Восстановить прогресс?", "Restore progress?"), StoryIconKind.JOURNAL) },
        text = { Text(copy("Профиль: ${checked.profileName}\nДней в истории: ${checked.dayCount}\nСоздана: ", "Profile: ${checked.profileName}\nHistory days: ${checked.dayCount}\nCreated: ") + DateFormat.getDateTimeInstance().format(Date(checked.exportedAtEpochMillis)) + copy("\n\nТекущий прогресс будет заменён. Сначала сохрани его копию, если она нужна.", "\n\nThis replaces current progress. Save a backup first if you need it.")) },
        confirmButton = { TextButton(enabled = !busy, onClick = {
            val bytes = pendingImport ?: return@TextButton
            scope.launch {
                busy = true
                try {
                    val result = withContext(Dispatchers.IO) { repository.importProgressBackup(bytes) }
                    if (result != ProgressWriteResult.FAILED) {
                        AiGatewaySession.clear()
                        preview = null; pendingImport = null
                        onBack()
                    } else {
                        preview = null; pendingImport = null
                        feedback = copy("Не удалось восстановить копию. Прогресс не изменён.", "Could not restore the backup. Your progress was not changed.")
                    }
                } catch (cancelled: CancellationException) { throw cancelled
                } catch (_: Exception) {
                    preview = null; pendingImport = null
                    feedback = copy("Не удалось восстановить копию. Повтори попытку.", "Could not restore the backup. Please try again.")
                } finally { busy = false }
            }
        }) { Text(copy("Восстановить", "Restore")) } },
        dismissButton = { TextButton(enabled = !busy, onClick = { preview = null; pendingImport = null }) { Text(copy("Отмена", "Cancel")) } })
    if (confirmReset) AlertDialog(onDismissRequest = { if (!busy) confirmReset = false },
        shape = RoundedCornerShape(18.dp),
        containerColor = StoryPalette.Plum,
        title = { SettingsDialogHeading(copy("Сбросить прогресс?", "Reset progress?"), StoryIconKind.SCROLL) },
        text = { Text(copy("Удалятся локальные записи, фотографии и игровой прогресс. Это действие нельзя отменить без сохранённой копии. Исходные данные Health Connect останутся в Health Connect.", "This removes local records, photos and game progress. You need a saved backup to recover them. Source Health Connect readings remain in Health Connect.")) },
        confirmButton = { TextButton(enabled = !busy, onClick = {
            scope.launch {
                busy = true
                try {
                    val result = withContext(Dispatchers.IO) { repository.resetLocalProgress() }
                    if (result != ProgressWriteResult.FAILED) {
                        AiGatewaySession.clear()
                        WaterReminderScheduler.setEnabled(context, false)
                        confirmReset = false
                        onBack()
                    } else {
                        confirmReset = false
                        feedback = copy("Не удалось сбросить прогресс. Повтори попытку.", "Could not reset progress. Please try again.")
                    }
                } catch (cancelled: CancellationException) { throw cancelled
                } catch (_: Exception) {
                    confirmReset = false
                    feedback = copy("Не удалось сбросить прогресс. Повтори попытку.", "Could not reset progress. Please try again.")
                } finally { busy = false }
            }
        }) { Text(copy("Сбросить", "Reset"), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(enabled = !busy, onClick = { confirmReset = false }) { Text(copy("Отмена", "Cancel")) } })
    }
}

@Composable
private fun SettingsPanel(title: String, icon: StoryIconKind, content: @Composable ColumnScope.() -> Unit) {
    StoryPanel(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StoryIcon(icon, Modifier.size(34.dp))
                Text(title, color = StoryPalette.Cream, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).semantics { heading() })
            }
            HorizontalDivider(color = StoryPalette.Gold.copy(alpha = .24f))
            content()
        }
    }
}

@Composable
private fun storySettingsColors() = MaterialTheme.colorScheme.copy(
    primary = StoryPalette.Gold,
    onPrimary = StoryPalette.Ink,
    primaryContainer = StoryPalette.Plum,
    onPrimaryContainer = StoryPalette.Cream,
    secondary = StoryPalette.Gold,
    onSecondary = StoryPalette.Ink,
    secondaryContainer = StoryPalette.Plum,
    onSecondaryContainer = StoryPalette.Cream,
    background = StoryPalette.Ink,
    onBackground = StoryPalette.Cream,
    surface = StoryPalette.Ink,
    onSurface = StoryPalette.Cream,
    surfaceVariant = StoryPalette.Plum,
    onSurfaceVariant = StoryPalette.Muted,
    outline = StoryPalette.Gold.copy(alpha = .45f),
    outlineVariant = StoryPalette.Gold.copy(alpha = .24f),
    error = Color(0xFFFFA49D),
    onError = StoryPalette.Ink,
    errorContainer = Color(0xFF4A2335),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceTint = StoryPalette.Gold,
)

@Composable
private fun SettingsSecondaryAction(
    icon: StoryIconKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = if (enabled) .55f else .18f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = StoryPalette.Plum.copy(alpha = .65f),
            contentColor = StoryPalette.Cream,
            disabledContainerColor = StoryPalette.Plum.copy(alpha = .35f),
            disabledContentColor = StoryPalette.Muted,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        StoryIcon(icon, Modifier.size(27.dp))
        Spacer(Modifier.width(9.dp))
        content()
    }
}

@Composable
private fun SettingsDialogHeading(title: String, icon: StoryIconKind) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StoryIcon(icon, Modifier.size(36.dp))
        Text(title, color = StoryPalette.Cream, fontFamily = FontFamily.Serif, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
    }
}
