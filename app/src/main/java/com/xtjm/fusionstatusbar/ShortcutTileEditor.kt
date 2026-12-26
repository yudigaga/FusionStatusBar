package com.xtjm.fusionstatusbar

import android.app.Dialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.xtjm.fusionstatusbar.ShortcutTileConfig.Binding
import java.util.function.Consumer
import java.util.function.Predicate
import kotlinx.coroutines.*
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object ShortcutTileEditor {
    @JvmStatic fun chooseAction(activity: MainActivity, initial: ShortcutTileAction,
                                changed: Consumer<ShortcutTileAction>) {
        val labels = intArrayOf(R.string.desktop_action_native, R.string.desktop_action_launch_app,
            R.string.desktop_action_launch_shortcut, R.string.shortcut_tile_link, R.string.shortcut_tile_preset)
        val current = when (initial.type()) {
            DesktopConfig.ACTION_NATIVE -> 0
            DesktopConfig.ACTION_LAUNCH_APP -> 1
            DesktopConfig.ACTION_LAUNCH_SHORTCUT -> 2
            DesktopConfig.ACTION_LAUNCH_ACTIVITY -> 3
            else -> 4
        }
        val sheets = activity.utilitySheets()
        sheets.showChoices(activity.getString(R.string.shortcut_tile_actions),
            labels.map { activity.getString(it) }.toTypedArray(), { index ->
                when (index) {
                    0 -> changed.accept(ShortcutTileAction.none())
                    1, 2 -> chooseTarget(activity, index == 2, changed)
                    3 -> chooseLink(activity, initial, changed)
                    4 -> {
                        val entries = ShortcutTileAction.SYSTEM.map { ShortcutTileAction.system(it) } +
                            listOf(ShortcutTileAction.toggle(ShortcutTileAction.AUTO_BRIGHTNESS),
                                ShortcutTileAction.toggle(ShortcutTileAction.ROTATION))
                        sheets.showChoices(activity.getString(R.string.shortcut_tile_preset),
                            entries.map { it.label(activity) }.toTypedArray(),
                            { changed.accept(entries[it]) }, entries.indexOf(initial))
                    }
                }
            }, current)
    }

    private fun chooseTarget(activity: MainActivity, shortcuts: Boolean, changed: Consumer<ShortcutTileAction>) {
        lateinit var dialog: Dialog
        dialog = activity.utilitySheets().show(activity.getString(if (shortcuts)
            R.string.desktop_choose_gesture_shortcut else R.string.desktop_choose_gesture_app),
            activity.getString(R.string.backup_cancel)) {
            var query by remember { mutableStateOf("") }
            val choices by produceState<List<Pair<String, ShortcutTileAction>>?>(null) {
                value = withContext(Dispatchers.IO) {
                    if (shortcuts) DesktopShortcutCatalog.read(activity).map {
                        it.label to ShortcutTileAction.shortcut(it)
                    } else DesktopAppCatalog.installed(activity).filter {
                        it.launcherActivity != null && !it.launcherDisabled && !it.suspended
                    }.map { it.label to ShortcutTileAction.app(it.packageName) }
                }
            }
            TextField(value = query, onValueChange = { query = it },
                label = stringResource(R.string.shortcut_tile_search), singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            val filtered = remember(choices, query) {
                choices.orEmpty().filter { (label, action) ->
                    label.contains(query, true) || action.packageName().contains(query, true)
                }
            }
            if (filtered.isEmpty()) Text(stringResource(if (choices == null) R.string.shortcut_tile_loading
                else if (shortcuts) R.string.desktop_no_shortcuts else R.string.desktop_search_empty))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = sheetHeight(.54f))) {
                itemsIndexed(filtered) { _, item ->
                    BasicComponent(title = item.first, summary = item.second.packageName(),
                        modifier = Modifier.testTag("shortcut_target_" + item.second.packageName()),
                        onClick = { dialog.dismiss(); changed.accept(item.second) })
                }
            }
        }
    }

    private fun chooseLink(activity: MainActivity, initial: ShortcutTileAction, changed: Consumer<ShortcutTileAction>) {
        var raw by mutableStateOf(if (initial.type() == DesktopConfig.ACTION_LAUNCH_ACTIVITY) initial.value() else "")
        var root by mutableStateOf(initial.useRoot())
        var pkg by mutableStateOf<String?>(null)
        fun binding(): ShortcutTileAction? {
            val text = raw.trim()
            val intent = FingerprintQuickOpenIntent.read(text).intent() ?: return null
            val bound = if (intent.`package` != null) text
                else FingerprintQuickOpenIntent.bindPackage(intent, pkg ?: return null) ?: return null
            return ShortcutTileAction.link(bound, root)
        }
        activity.utilitySheets().show(activity.getString(R.string.shortcut_tile_link), confirm = {
            val target = binding()
            if (target == null) false else { changed.accept(target); true }
        }) {
            Column(Modifier.heightIn(max = sheetHeight(.64f))
                .verticalScroll(rememberScrollState())) {
                TextField(raw, { if (it != raw) { raw = it; root = false; pkg = null } }, label = stringResource(R.string.shortcut_tile_link_help),
                    maxLines = 4, modifier = Modifier.fillMaxWidth().testTag("shortcut_link"))
                val parsed = remember(raw) { FingerprintQuickOpenIntent.read(raw.trim()) }
                val source = parsed.intent()
                if (source == null && raw.isNotBlank()) Text(stringResource(parsed.errorRes()), color = Color(0xffd32f2f))
                if (source != null && source.`package` == null) key(raw) {
                    val options by produceState<List<String>?>(null) {
                        val matched = withContext(Dispatchers.IO) { FingerprintQuickOpenTarget.matchingPackages(activity, source) }
                        pkg = matched.singleOrNull()
                        value = matched
                    }
                    if (options == null) Text(stringResource(R.string.fingerprint_quick_open_matching_apps))
                    else if (options!!.isEmpty()) Text(stringResource(R.string.fingerprint_quick_open_no_match))
                    else if (options!!.size > 1) options!!.forEach { candidate ->
                        BasicComponent(title = ShortcutTileAction.app(candidate).label(activity), summary = candidate,
                            modifier = Modifier.semantics { selected = pkg == candidate },
                            onClick = { if (pkg != candidate) { root = false; pkg = candidate } })
                    }
                }
                if (parsed.adjustedFlags()) Text(stringResource(R.string.fingerprint_quick_open_adjusted_flags))
                val target = remember(raw, pkg, root) { binding() }
                if (target != null) key(target) {
                    val status by produceState<Int?>(null) {
                        value = withContext(Dispatchers.IO) {
                            val intent = FingerprintQuickOpenIntent.parse(target.value())
                            FingerprintQuickOpenTarget.statusRes(FingerprintQuickOpenTarget.inspectTarget(activity,
                                intent, target.useRoot()).reason())
                        }
                    }
                    Text(target.label(activity), modifier = Modifier.padding(vertical = 6.dp))
                    status?.let { Text(stringResource(it), fontSize = 13.sp) }
                }
                SuperSwitch(title = stringResource(R.string.fingerprint_quick_open_root_toggle),
                    checked = root, enabled = target != null, onCheckedChange = { root = it })
                if (target != null) TestAction(activity, target)
            }
        }
    }

    @Composable private fun TestAction(activity: MainActivity, action: ShortcutTileAction) = key(action) {
        val scope = rememberCoroutineScope()
        var result by remember { mutableIntStateOf(0) }
        val running = result == R.string.shortcut_tile_busy
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(text = stringResource(R.string.shortcut_tile_test), enabled = !running,
                onClick = {
                    result = R.string.shortcut_tile_busy
                    scope.launch {
                        val job = coroutineContext.job
                        result = withTimeoutOrNull(17000L) {
                            runInterruptible(Dispatchers.IO) { ShortcutTileExecutor.execute(activity, action) { job.isActive } }
                        } ?: R.string.shortcut_tile_timeout
                    }
                })
            if (result != 0) Text(stringResource(result), modifier = Modifier.padding(start = 8.dp), fontSize = 13.sp)
        }
    }

    @JvmStatic fun edit(activity: MainActivity, custom: Boolean, initial: Binding, submit: Predicate<Binding>) {
        var name by mutableStateOf(initial.name())
        var icon by mutableStateOf(initial.icon())
        var color by mutableIntStateOf(initial.color())
        val actions = mutableStateListOf(initial.single(), initial.twice(), initial.hold())
        var importing by mutableStateOf(false)
        fun draft(): Binding = Binding(name.trim().ifEmpty {
            if (custom) actions[0].label(activity).take(ShortcutTileConfig.MAX_NAME) else ""
        }, icon, color, actions[0], actions[1], actions[2])
        activity.utilitySheets().show(activity.getString(if (custom)
            R.string.shortcut_tile_title else R.string.shortcut_tile_actions), confirm = {
            if (importing) false
            else if (custom && actions.first().isEmpty()) {
                Toast.makeText(activity, R.string.shortcut_tile_required, Toast.LENGTH_SHORT).show()
                false
            } else submit.test(draft())
        }) {
            Column(Modifier.fillMaxWidth().heightIn(max = sheetHeight(.64f))
                .verticalScroll(rememberScrollState())) {
                val gestures = listOf(R.string.shortcut_tile_single, R.string.shortcut_tile_double, R.string.shortcut_tile_hold)
                gestures.forEachIndexed { index, title ->
                    val action = actions[index]
                    val label = if (action.isEmpty() && custom) stringResource(R.string.shortcut_tile_none)
                        else remember(action) { action.label(activity) }
                    BasicComponent(title = stringResource(title), summary = label,
                        modifier = Modifier.testTag("shortcut_gesture_" + index),
                        onClick = { chooseAction(activity, action) { actions[index] = it } })
                    if (!action.isEmpty()) TestAction(activity, action)
                }
                if (custom) {
                    TextField(name, { name = it.take(ShortcutTileConfig.MAX_NAME) }, singleLine = true,
                        label = stringResource(R.string.shortcut_tile_name),
                        modifier = Modifier.fillMaxWidth().testTag("shortcut_name"))
                    val scope = rememberCoroutineScope()
                    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
                        if (uri != null) scope.launch {
                            importing = true
                            try {
                                val image = withContext(Dispatchers.IO) { ShortcutTileView.importIcon(activity, uri) }
                                if (image.isEmpty()) Toast.makeText(activity, R.string.fingerprint_quick_open_icon_error,
                                    Toast.LENGTH_SHORT).show()
                                else icon = image
                            } finally { importing = false }
                        }
                    }
                    val preview = draft()
                    AndroidView(factory = { ShortcutTileView(activity) }, update = { it.bind(preview) },
                        modifier = Modifier.padding(vertical = 10.dp).size(152.dp, 74.dp).align(Alignment.CenterHorizontally))
                    Text(stringResource(R.string.shortcut_tile_icon))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ShortcutTileConfig.SYMBOLS.forEach { symbol ->
                            val bitmap = remember(symbol, actions[0]) { ShortcutTileView.icon(activity, symbol, actions[0]) }
                            val title = stringResource(ShortcutTileView.iconLabel(symbol))
                            Image(bitmap.asImageBitmap(), title, Modifier.size(42.dp)
                                .background(if (icon == symbol) Color(color) else Color(0xff515665), CircleShape)
                                .clickable { icon = symbol }.padding(9.dp))
                        }
                    }
                    TextButton(text = stringResource(R.string.fingerprint_quick_open_choose_icon), enabled = !importing,
                        onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) })
                    Text(stringResource(R.string.shortcut_tile_color))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ShortcutTileConfig.COLORS.forEach { swatch ->
                            Box(Modifier.size(44.dp).semantics {
                                selected = color == swatch
                                contentDescription = "#%06X".format(swatch and 0xffffff)
                            }.clickable { color = swatch }.padding(4.dp).background(Color(swatch), CircleShape)
                                .then(if (color == swatch) Modifier.border(3.dp, MiuixTheme.colorScheme.onSurface,
                                    CircleShape) else Modifier))
                        }
                    }
                }
            }
        }
    }
}
