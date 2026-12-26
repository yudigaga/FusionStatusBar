package com.xtjm.fusionstatusbar

import android.app.Dialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object SceneEditor {
    @JvmStatic fun gestures(activity: MainActivity) = with(activity) {
        val initial = sceneBase().scenes
        var lock by mutableStateOf(initial.doubleTapLock)
        var slide by mutableStateOf(initial.swipeBrightness)
        var hold by mutableStateOf(initial.hold)
        utilitySheets().show(getString(R.string.status_gestures), confirm = {
            val current = sceneBase().scenes
            save(this) { SceneConfig.create(lock, slide, hold, current.rules, current.presets.values.toList()) }
        }) {
            Column(Modifier.heightIn(max = sheetHeight(.64f))
                .verticalScroll(rememberScrollState())) {
                Hint(getString(R.string.status_gestures_hint))
                SuperSwitch(title = getString(R.string.status_gesture_lock), checked = lock,
                    onCheckedChange = { lock = it }, modifier = Modifier.testTag("status_gesture_lock"))
                SuperSwitch(title = getString(R.string.status_gesture_slide), checked = slide,
                    onCheckedChange = { slide = it }, modifier = Modifier.testTag("status_gesture_slide"))
                BasicComponent(title = getString(R.string.status_gesture_hold),
                    summary = if (hold.isEmpty) getString(R.string.desktop_action_none) else hold.label(this@with),
                    onClick = { ShortcutTileEditor.chooseAction(this@with, hold) { hold = it } })
                if (!hold.isEmpty) TextButton(text = getString(R.string.desktop_action_none),
                    onClick = { hold = ShortcutTileAction.none() })
            }
        }
        Unit
    }

    @JvmStatic fun rules(activity: MainActivity) = with(activity) {
        val initial = sceneBase().scenes
        val list = initial.rules.toMutableStateList()
        var presets by mutableStateOf(initial.presets.values.toList())
        utilitySheets().show(getString(R.string.scenes_title), confirm = {
            val current = sceneBase().scenes
            save(this) { SceneConfig.create(current.doubleTapLock, current.swipeBrightness, current.hold, list, presets) }
        }) {
            LaunchedEffect(Unit) {
                try {
                    val userPresets = withContext(Dispatchers.IO) { LayoutPresetStore(applicationContext).list() }
                    presets = (userPresets + initial.presets.values).distinctBy { it.id }
                } catch (error: IOException) {
                    Toast.makeText(this@with, R.string.preset_read_failed, Toast.LENGTH_LONG).show()
                }
            }
            Column(Modifier.heightIn(max = sheetHeight(.65f))
                .verticalScroll(rememberScrollState())) {
                Hint(getString(R.string.scenes_priority))
                BasicComponent(title = getString(R.string.scene_add), enabled = list.size < SceneConfig.MAX_RULES,
                    onClick = { edit(this@with, list, list.size, presets) },
                    modifier = Modifier.testTag("scene_add"))
                list.forEachIndexed { index, rule ->
                    val conditions = listOfNotNull(
                        if (rule.start() == rule.end()) getString(R.string.scene_all_day)
                        else time(rule.start()) + " – " + time(rule.end()),
                        orientations(this@with)[rule.orientation()],
                        if (rule.changesStatus()) getString(R.string.navigation_status) else null,
                        presets.firstOrNull { it.id == rule.presetId() }?.name
                    )
                    BasicComponent(title = appName(this@with, rule.target()), summary = conditions.joinToString(" · "),
                        onClick = { edit(this@with, list, index, presets) },
                        modifier = Modifier.testTag("scene_$index"),
                        endActions = {
                            if (index > 0) TextButton(text = getString(R.string.scene_move_up),
                                onClick = { list.add(index - 1, list.removeAt(index)) })
                        })
                }
            }
        }
        Unit
    }

    private fun edit(activity: MainActivity, rules: MutableList<SceneConfig.Rule>, index: Int,
                     presets: List<LayoutPresetStore.Preset>) = with(activity) {
        val before = rules.getOrNull(index)
        var target by mutableStateOf(before?.target().orEmpty())
        var orientation by mutableIntStateOf(before?.orientation() ?: 0)
        var range by mutableStateOf(before != null && before.start() != before.end())
        var from by mutableIntStateOf(if (range) before!!.start() else 22 * 60)
        var until by mutableIntStateOf(if (range) before!!.end() else 7 * 60)
        var rows by mutableIntStateOf(before?.rows() ?: 0)
        var layout by mutableStateOf(before?.layout())
        var visible by mutableIntStateOf(before?.show() ?: 0)
        var hidden by mutableIntStateOf(before?.hide() ?: 0)
        var presetId by mutableStateOf(before?.presetId().orEmpty())
        val rowOptions = arrayOf(R.string.scene_inherit, R.string.scene_single_row, R.string.double_row,
            R.string.scene_capture).map { getString(it) }.toTypedArray()
        val switches = arrayOf(R.string.scene_inherit, R.string.scene_show, R.string.scene_hide)
            .map { getString(it) }.toTypedArray()
        lateinit var dialog: Dialog
        dialog = utilitySheets().show(getString(if (before == null) R.string.scene_add else R.string.scene_edit),
            confirm = {
                val rule = SceneConfig.Rule(target, if (range) from else 0, if (range) until else 0,
                    orientation, rows, if (rows == 3) layout else null, visible, hidden, presetId)
                if (range && from == until || !rule.changesStatus() && presetId.isEmpty()) {
                    Toast.makeText(this, if (range && from == until) R.string.scene_bad_time
                        else R.string.scene_select_effect, Toast.LENGTH_SHORT).show()
                    false
                } else {
                    if (before == null) rules.add(rule) else rules[index] = rule
                    true
                }
            }) {
            Column(Modifier.heightIn(max = sheetHeight(.66f))
                .verticalScroll(rememberScrollState())) {
                BasicComponent(title = getString(R.string.scene_app), summary = appName(this@with, target),
                    onClick = { selectApp(this@with) { target = it } })
                Choice(this@with, R.string.scene_orientation, orientations(this@with), orientation) { orientation = it }
                SuperSwitch(title = getString(R.string.scene_schedule), checked = range, onCheckedChange = { range = it })
                if (range) {
                    BasicComponent(title = getString(R.string.scene_from), summary = time(from), onClick = {
                        pickTime(this@with, from) { from = it }
                    })
                    BasicComponent(title = getString(R.string.scene_until), summary = time(until), onClick = {
                        pickTime(this@with, until) { until = it }
                    })
                }
                Choice(this@with, R.string.layout_title, rowOptions, rows) {
                    rows = it
                    layout = if (it == 3) SceneConfig.Layout.capture(sceneBase()) else null
                }
                val labels = intArrayOf(R.string.telemetry_temperatures, R.string.telemetry_power_current,
                    R.string.telemetry_net_speed, R.string.ui_control_settings_weather)
                labels.forEachIndexed { metric, label ->
                    val bit = 1 shl metric
                    val value = if (visible and bit != 0) 1 else if (hidden and bit != 0) 2 else 0
                    Choice(this@with, label, switches, value) {
                        visible = if (it == 1) visible or bit else visible and bit.inv()
                        hidden = if (it == 2) hidden or bit else hidden and bit.inv()
                    }
                }
                val selected = presets.indexOfFirst { it.id == presetId } + 1
                val names = arrayOf(getString(R.string.scene_inherit)) + presets.map { it.name }
                Choice(this@with, R.string.scene_panel, names, selected) {
                    presetId = presets.getOrNull(it - 1)?.id.orEmpty()
                }
                if (presets.isEmpty()) Hint(getString(R.string.scene_create_preset))
                else if (!sceneBase().controlCenter.enabled) Hint(getString(R.string.scene_enable_panel))
                if (before != null) TextButton(text = getString(R.string.preset_delete), onClick = {
                    rules.removeAt(index)
                    dialog.dismiss()
                })
            }
        }
    }

    @Composable private fun Hint(message: String) {
        Text(message, fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceSecondary,
            modifier = Modifier.padding(vertical = 10.dp))
    }

    @Composable private fun Choice(activity: MainActivity, title: Int, labels: Array<String>,
                                    selected: Int, change: (Int) -> Unit) {
        val name = activity.getString(title)
        BasicComponent(title = name, summary = labels[selected], onClick = {
            activity.utilitySheets().showChoices(name, labels, { change(it) }, selected)
        })
    }

    private fun selectApp(activity: MainActivity, change: (String) -> Unit) = with(activity) {
        lateinit var dialog: Dialog
        dialog = utilitySheets().show(getString(R.string.scene_app), getString(R.string.backup_cancel)) {
            val apps by produceState<List<DesktopAppCatalog.App>>(emptyList()) {
                value = withContext(Dispatchers.IO) {
                    DesktopAppCatalog.installed(applicationContext).filter { DesktopConfig.isValidPackageName(it.packageName) }
                }
            }
            var query by remember { mutableStateOf("") }
            TextField(query, onValueChange = { query = it }, singleLine = true,
                label = getString(R.string.scene_find), modifier = Modifier.fillMaxWidth())
            LazyColumn(Modifier.heightIn(max = sheetHeight(.5f))) {
                if (query.isBlank()) items(listOf("", SceneConfig.HOME, SceneConfig.VIDEO, SceneConfig.GAME)) { key ->
                    BasicComponent(title = appName(this@with, key), onClick = { change(key); dialog.dismiss() })
                }
                items(apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) },
                    key = { it.packageName }) { app ->
                    BasicComponent(title = app.label, summary = app.packageName,
                        onClick = { change(app.packageName); dialog.dismiss() })
                }
            }
        }
    }

    private fun appName(activity: MainActivity, target: String): String = with(activity) {
        when (target) {
            "" -> getString(R.string.scene_any_app)
            SceneConfig.HOME -> getString(R.string.scene_home)
            SceneConfig.GAME -> getString(R.string.scene_game)
            SceneConfig.VIDEO -> getString(R.string.scene_video)
            else -> try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(target, 0)).toString()
            } catch (missing: PackageManager.NameNotFoundException) { target }
        }
    }

    private fun orientations(activity: MainActivity) = arrayOf(R.string.scene_any_orientation,
        R.string.scene_portrait, R.string.scene_landscape).map { activity.getString(it) }.toTypedArray()

    private fun time(minutes: Int) = String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)

    private fun pickTime(activity: MainActivity, value: Int, change: (Int) -> Unit) {
        TimePickerDialog(activity, { _, hour, minute -> change(hour * 60 + minute) }, value / 60, value % 60, true).show()
    }

    private fun save(activity: MainActivity, make: () -> SceneConfig): Boolean {
        val next = try { make() } catch (invalid: IllegalArgumentException) {
            Toast.makeText(activity, R.string.scene_too_large, Toast.LENGTH_LONG).show()
            return false
        }
        activity.update(activity.sceneBase().withScenes(next))
        return true
    }
}
