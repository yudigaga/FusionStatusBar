package com.xtjm.fusionstatusbar

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xtjm.fusionstatusbar.FingerprintQuickOpenConfig.Entry
import com.xtjm.fusionstatusbar.FingerprintQuickOpenTarget.Reason
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Check
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class FingerprintQuickOpenEditor(private val context: Context) {
    var saved by mutableStateOf(FingerprintQuickOpenConfig.read(context))
        private set
    private var enabled by mutableStateOf(saved.enabled())
    private var entries by mutableStateOf<List<Entry>>(saved.entries())
    private var showDelayMs by mutableIntStateOf(saved.showDelayMs())
    private var expandDurationMs by mutableIntStateOf(saved.expandDurationMs())
    private var editingIndex by mutableIntStateOf(0)
    private var editing by mutableStateOf<Entry?>(null)
    private var selectedPackage by mutableStateOf<String?>(null)
    private var uriError by mutableStateOf(false)
    private var iconError by mutableStateOf(false)
    private var importingIcon by mutableStateOf(false)
    private var editSession = 0

    fun refresh() {
        saved = FingerprintQuickOpenConfig.read(context)
    }

    fun begin() {
        enabled = saved.enabled()
        entries = saved.entries()
        showDelayMs = saved.showDelayMs()
        expandDurationMs = saved.expandDurationMs()
    }

    fun selectSlot(index: Int) {
        discardEntry()
        editingIndex = index
        editing = entries.getOrNull(index) ?: Entry.EMPTY
        uriError = false
        iconError = false
    }

    suspend fun importIcon(uri: Uri) {
        val session = ++editSession
        importingIcon = true
        iconError = false
        val icon = withContext(Dispatchers.IO) { FingerprintQuickOpenIcon.importImage(context, uri) }
        if (session != editSession) return
        importingIcon = false
        iconError = icon.isEmpty()
        if (!iconError) updateIcon(icon)
    }

    fun discardEntry() {
        editSession++
        importingIcon = false
        selectedPackage = null
        editing = null
    }

    private fun changeInput(value: String) {
        val entry = editing ?: return
        if (value == entry.uri()) return
        selectedPackage = null
        editing = Entry(value, entry.label(), entry.icon())
        uriError = false
    }

    private fun launchUri(input: String, source: Intent?): String? {
        if (source == null || source.`package` != null) return input
        return FingerprintQuickOpenIntent.bindPackage(source, selectedPackage ?: return null)
    }

    fun applyEntry(): Boolean {
        val entry = editing ?: return false
        if (importingIcon) return false
        val input = entry.uri().trim()
        val uri = launchUri(input, FingerprintQuickOpenIntent.read(input).intent()) ?: return false
        val next = Entry(uri, entry.label().trim(), entry.icon(), entry.useRoot())
        uriError = next.isEmpty() || !next.isValid()
        if (uriError) return false
        setSlot(next)
        return true
    }

    fun save(onStored: (Boolean) -> Unit): Boolean {
        val next = FingerprintQuickOpenConfig(enabled, entries, showDelayMs, expandDurationMs)
        if (!next.save(context)) return false
        saved = next
        FingerprintQuickOpenRuntime.publish(context, next) { onStored(it) }
        return true
    }

    @Composable
    fun PreviewContent(appIcon: @Composable (String) -> Unit, edit: () -> Unit) {
        SuperSwitch(
            title = stringResource(R.string.fingerprint_quick_open_enable),
            summary = stringResource(R.string.fingerprint_quick_open_system_required),
            checked = enabled,
            onCheckedChange = { enabled = it },
            modifier = Modifier.testTag("fingerprint_quick_open_enabled"),
        )
        TimingSlider(stringResource(R.string.fingerprint_quick_open_delay), showDelayMs,
            FingerprintQuickOpenConfig.MIN_SHOW_DELAY_MS, FingerprintQuickOpenConfig.MAX_SHOW_DELAY_MS,
            "fingerprint_quick_open_delay") { showDelayMs = it }
        TimingSlider(stringResource(R.string.fingerprint_quick_open_expand), expandDurationMs,
            0, FingerprintQuickOpenConfig.MAX_EXPAND_DURATION_MS, "fingerprint_quick_open_expand") { expandDurationMs = it }
        BoxWithConstraints(
            Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF171D2C)).testTag("fingerprint_quick_open_preview"),
        ) {
            val button = 48.dp
            val panelWidth = maxWidth
            val radius = panelWidth / 2 - 32.dp
            val origin = radius + 38.dp
            Box(Modifier.fillMaxWidth().height(origin + 34.dp)) {
                Box(Modifier.matchParentSize().drawWithCache {
                    val appearance = FingerprintQuickOpenAppearance(size.width / 2, origin.toPx(), radius.toPx(), density)
                    appearance.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
                    onDrawBehind { drawIntoCanvas { appearance.draw(it.nativeCanvas) } }
                })
                repeat(FingerprintQuickOpenConfig.MAX_ENTRIES) { index ->
                    val entry = entries.getOrNull(index) ?: Entry.EMPTY
                    val angle = -Math.PI + index * Math.PI / (FingerprintQuickOpenConfig.MAX_ENTRIES - 1)
                    val intent = remember(entry.uri()) { FingerprintQuickOpenIntent.parse(entry.uri()) }
                    val name = intent?.`package`.orEmpty()
                    val command = remember(entry.uri()) { FingerprintQuickOpenShell.parse(entry.uri()) }
                    val configured = !entry.isEmpty()
                    val status = inspect(intent, entry.useRoot())
                    val warning = status != null && status != Reason.READY && status != Reason.ROOT
                    val statusText = status?.let { stringResource(FingerprintQuickOpenTarget.statusRes(it)) }
                    val description = if (configured) {
                        val label = entry.label().ifEmpty {
                            if (command != null) stringResource(command.labelRes()) else appTitle(name)
                        }
                        stringResource(R.string.fingerprint_quick_open_slot_item, index + 1, label)
                    } else stringResource(R.string.fingerprint_quick_open_slot_empty, index + 1)
                    Box(
                        modifier = Modifier.absoluteOffset(
                            x = panelWidth / 2 + radius * cos(angle).toFloat() - button / 2,
                            y = origin + radius * sin(angle).toFloat() - button / 2,
                        ).size(button).clip(CircleShape)
                            .background(Brush.verticalGradient(if (configured)
                                listOf(Color(0x65ECFAFF), Color(0x2F90B4D8))
                            else listOf(Color(0x28ECFAFF), Color(0x1290B4D8))))
                            .border(1.dp, Color(0x85DDF5FF), CircleShape)
                            .testTag("fingerprint_quick_open_slot_$index")
                            .semantics {
                                contentDescription = description
                                if (statusText != null) stateDescription = statusText
                            }
                            .clickable(role = Role.Button) { selectSlot(index); edit() },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (configured) IconPreview(entry, name, command, appIcon, 30)
                        else Text("+", color = Color(0xFFE7EEFF), fontSize = 25.sp)
                        if (warning) StatusBadge(status == Reason.FROZEN,
                            Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 4.dp)
                                .testTag("fingerprint_quick_open_slot_status_$index"))
                    }
                }
            }
        }
        Text(
            stringResource(R.string.fingerprint_quick_open_preview_help),
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp,
        )
    }

    @Composable
    private fun inspect(intent: Intent?, useRoot: Boolean, result: Int = 0): Reason? {
        if (intent == null) return null
        return key(intent, useRoot) {
            val reason by produceState<Reason?>(null, result) {
                value = withContext(Dispatchers.IO) {
                    FingerprintQuickOpenTarget.inspectTarget(context, intent, useRoot).reason()
                }
            }
            reason
        }
    }

    @Composable
    private fun StatusBadge(frozen: Boolean, modifier: Modifier) {
        Canvas(modifier.size(16.dp)) {
            drawCircle(if (frozen) Color(0xFF246BDD) else Color(0xFFD32F2F))
            if (frozen) {
                repeat(3) { index ->
                    val angle = Math.PI / 6 + index * Math.PI / 3
                    val vector = Offset(cos(angle).toFloat(), sin(angle).toFloat()) * 4.5.dp.toPx()
                    drawLine(Color.White, center - vector, center + vector, 1.5.dp.toPx(), StrokeCap.Round)
                }
            } else {
                drawLine(Color.White, center - Offset(0f, 4.dp.toPx()), center + Offset(0f, 1.dp.toPx()),
                    2.dp.toPx(), StrokeCap.Round)
                drawCircle(Color.White, 1.dp.toPx(), center + Offset(0f, 4.dp.toPx()))
            }
        }
    }

    @Composable
    private fun TimingSlider(title: String, value: Int, minimum: Int, maximum: Int, tag: String, change: (Int) -> Unit) {
        val focus = LocalFocusManager.current
        var input by remember { mutableStateOf<String?>(null) }
        val invalid = input != null && (input?.toIntOrNull() ?: -1) !in minimum..maximum
        val formatted = stringResource(R.string.desktop_back_hold_delay_value, value)
        val range = "$minimum–" + stringResource(R.string.desktop_back_hold_delay_value, maximum)
        val primary = MiuixTheme.colorScheme.primary
        val error = Color(0xFFD32F2F)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, modifier = Modifier.weight(1f), fontSize = 15.sp)
            Text(range, fontSize = 12.sp, color = if (invalid) error else MiuixTheme.colorScheme.onSurfaceSecondary)
            BasicTextField(
                value = input ?: value.toString(),
                onValueChange = { text ->
                    if (text.length <= 4 && text.all(Char::isDigit)) {
                        input = text
                        text.toIntOrNull()?.takeIf { it in minimum..maximum }?.let(change)
                    }
                },
                singleLine = true,
                textStyle = TextStyle(color = if (invalid) error else primary, fontSize = 16.sp,
                    textAlign = TextAlign.Center),
                cursorBrush = SolidColor(primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                modifier = Modifier.padding(start = 8.dp).width(64.dp)
                    .background(primary.copy(alpha = .09f), RoundedCornerShape(12.dp)).padding(vertical = 9.dp)
                    .onFocusChanged { if (!it.isFocused) input = null }
                    .testTag("${tag}_input").semantics { contentDescription = title },
            )
        }
        Slider(
            value = value.toFloat(), valueRange = minimum.toFloat()..maximum.toFloat(),
            onValueChange = {
                input = null
                change(it.roundToInt().coerceIn(minimum, maximum))
            },
            modifier = Modifier.testTag(tag).semantics {
                contentDescription = title
                stateDescription = formatted
            },
        )
    }

    @Composable
    fun EntryContent(
        appIcon: @Composable (String) -> Unit,
        selectIcon: () -> Unit,
        afterRemove: () -> Unit,
    ) {
        val entry = editing ?: return
        val input = entry.uri().trim()
        val command = remember(input) { FingerprintQuickOpenShell.parse(input) }
        val parsed = remember(input) { FingerprintQuickOpenIntent.read(input) }
        val source = parsed.intent()
        val needsApp = source != null && source.`package` == null
        var matches by remember(entry.uri()) { mutableStateOf<List<String>?>(null) }
        if (source != null && needsApp) LaunchedEffect(entry.uri()) {
            val packages = withContext(Dispatchers.IO) { FingerprintQuickOpenTarget.matchingPackages(context, source) }
            if (editing?.uri() == entry.uri()) {
                matches = packages
                selectedPackage = packages.singleOrNull()
            }
        }
        val uri = remember(input, selectedPackage) { launchUri(input, source) }
        val intent = remember(uri) {
            if (needsApp) uri?.let { FingerprintQuickOpenIntent.parse(it) } else source
        }
        val shellInput = FingerprintQuickOpenShell.isShell(input)
        val packageName = intent?.`package`.orEmpty()
        var showCommands by remember(editingIndex) { mutableStateOf(false) }
        val focus = LocalFocusManager.current
        val scope = key(uri, entry.useRoot()) { rememberCoroutineScope() }
        var testing by remember { mutableStateOf(false) }
        var testResult by remember(entry, uri) { mutableIntStateOf(0) }
        val targetReason = inspect(intent, entry.useRoot(), testResult)
        val canTest = command != null || targetReason == Reason.READY || targetReason == Reason.FROZEN ||
            targetReason == Reason.ROOT
        TextField(
            value = entry.uri(),
            onValueChange = { value ->
                changeInput(value)
                showCommands = false
            },
            label = stringResource(R.string.fingerprint_quick_open_uri),
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("fingerprint_quick_open_uri"),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        val error = when {
            command != null || input.isEmpty() && !uriError -> 0
            shellInput && source == null -> R.string.fingerprint_shell_invalid
            parsed.errorRes() != 0 -> parsed.errorRes()
            matches?.isEmpty() == true -> R.string.fingerprint_quick_open_no_match
            needsApp && selectedPackage != null && uri == null -> R.string.fingerprint_quick_open_bind_failed
            uriError -> R.string.fingerprint_quick_open_invalid_uri
            else -> 0
        }
        if (error != 0) Text(
            stringResource(error),
            modifier = Modifier.padding(vertical = 4.dp).testTag("fingerprint_quick_open_target_error"),
            color = Color(0xFFD32F2F))
        if (parsed.adjustedFlags()) Text(
            stringResource(R.string.fingerprint_quick_open_adjusted_flags),
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
            color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp,
        )
        val candidates = matches
        if (needsApp && candidates == null) Text(
            stringResource(R.string.fingerprint_quick_open_matching_apps),
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
            color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp,
        )
        if (candidates != null && candidates.size > 1) {
            Text(stringResource(R.string.fingerprint_quick_open_choose_app),
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
                color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp)
            candidates.forEach { pkg ->
                val chosen = selectedPackage == pkg
                BasicComponent(
                    title = appTitle(pkg),
                    summary = pkg,
                    endActions = {
                        if (chosen) Icon(MiuixIcons.Basic.Check, null, tint = MiuixTheme.colorScheme.primary)
                    },
                    insideMargin = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("fingerprint_quick_open_package_$pkg").semantics {
                        selected = chosen
                        role = Role.RadioButton
                    },
                    onClick = {
                        focus.clearFocus()
                        if (!chosen) {
                            selectedPackage = pkg
                            editing = Entry(entry.uri(), entry.label(), entry.icon())
                        }
                    },
                )
            }
        } else if (packageName.isNotEmpty()) Text(
            if (intent != null && FingerprintQuickOpenIntent.isWechatWalletShortcut(intent))
                stringResource(R.string.fingerprint_quick_open_wechat_wallet) else appTitle(packageName),
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
            color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp,
        )
        if (targetReason != null) Text(
            stringResource(FingerprintQuickOpenTarget.statusRes(targetReason)),
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp)
                .testTag("fingerprint_quick_open_target_status"),
            color = when {
                canTest -> MiuixTheme.colorScheme.primary
                targetReason == Reason.PRIVATE -> MiuixTheme.colorScheme.onSurfaceSecondary
                else -> Color(0xFFD32F2F)
            },
            fontSize = 13.sp,
        )
        val canChooseRoot = intent != null && (entry.useRoot() || targetReason == Reason.READY ||
            targetReason == Reason.FROZEN || targetReason == Reason.PRIVATE && intent.component != null)
        SuperSwitch(
            title = stringResource(R.string.fingerprint_quick_open_root_toggle),
            summary = when {
                command != null -> stringResource(R.string.fingerprint_quick_open_root_command)
                targetReason == Reason.PRIVATE && intent?.component == null ->
                    stringResource(R.string.fingerprint_quick_open_root_component)
                else -> null
            },
            checked = command != null || entry.useRoot(),
            enabled = canChooseRoot,
            onCheckedChange = { editing = Entry(entry.uri(), entry.label(), entry.icon(), it) },
            modifier = Modifier.testTag("fingerprint_quick_open_root_toggle")
                .semantics { if (!canChooseRoot) disabled() },
        )
        TextButton(
            text = stringResource(if (testing) R.string.fingerprint_quick_open_testing
                else R.string.fingerprint_quick_open_test),
            enabled = canTest && !testing && !importingIcon,
            modifier = Modifier.padding(vertical = 6.dp).testTag("fingerprint_quick_open_test"),
            onClick = {
                if (!testing && uri != null) {
                    testing = true
                    testResult = 0
                    focus.clearFocus()
                    val draft = Entry(uri, entry.label().trim(), entry.icon(), entry.useRoot())
                    scope.launch {
                        try {
                            testResult = runInterruptible(Dispatchers.IO) {
                                FingerprintQuickOpenExecution.test(context, draft)
                            }
                        } finally {
                            testing = false
                        }
                    }
                }
            },
        )
        if (testResult != 0) Text(
            stringResource(testResult),
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp)
                .testTag("fingerprint_quick_open_test_result"),
            color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp,
        )
        BasicComponent(
            title = stringResource(if (showCommands) R.string.fingerprint_shell_hide
                else R.string.fingerprint_shell_choose),
            summary = if (command != null) stringResource(command.labelRes()) else null,
            endActions = {
                Icon(if (showCommands) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceSecondary)
            },
            insideMargin = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
            modifier = Modifier.testTag("fingerprint_shell_picker"),
            onClick = {
                focus.clearFocus()
                showCommands = !showCommands
            },
        )
        if (showCommands || shellInput) Text(
            stringResource(R.string.fingerprint_shell_help),
            color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        if (showCommands) FingerprintQuickOpenShell.values().forEachIndexed { index, action ->
            BasicComponent(
                title = stringResource(action.labelRes()),
                summary = action.input(),
                endActions = {
                    if (action == command) Icon(MiuixIcons.Basic.Check, null, tint = MiuixTheme.colorScheme.primary)
                },
                insideMargin = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                modifier = Modifier.testTag("fingerprint_shell_choice_$index").semantics {
                    selected = action == command
                    role = Role.RadioButton
                },
                onClick = {
                    changeInput(action.input())
                    showCommands = false
                },
            )
        }
        TextField(
            value = entry.label(),
            onValueChange = { value ->
                editing = Entry(entry.uri(), value.take(FingerprintQuickOpenConfig.MAX_LABEL_LENGTH),
                    entry.icon(), entry.useRoot())
            },
            label = stringResource(R.string.fingerprint_quick_open_label),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )
        BasicComponent(
            title = stringResource(R.string.fingerprint_quick_open_icon),
            summary = stringResource(R.string.fingerprint_quick_open_choose_icon),
            startAction = {
                Box(Modifier.padding(end = 12.dp)) { IconPreview(entry, packageName, command, appIcon, 36) }
            },
            endActions = {
                if (importingIcon) CircularProgressIndicator(modifier = Modifier.size(24.dp))
            },
            enabled = !importingIcon,
            modifier = Modifier.testTag("fingerprint_quick_open_icon"),
            onClick = selectIcon,
        )
        if (iconError) Text(stringResource(R.string.fingerprint_quick_open_icon_error),
            modifier = Modifier.padding(vertical = 4.dp), color = Color(0xFFD32F2F))
        if (entry.icon().isNotEmpty() && !importingIcon) TextButton(
            text = stringResource(R.string.fingerprint_quick_open_reset_icon),
            onClick = { updateIcon(""); iconError = false },
        )
        if (entries.getOrNull(editingIndex)?.uri()?.isNotEmpty() == true) TextButton(
            text = stringResource(R.string.fingerprint_quick_open_remove),
            modifier = Modifier.padding(vertical = 8.dp).testTag("fingerprint_quick_open_clear_slot"),
            onClick = {
                setSlot(Entry.EMPTY)
                discardEntry()
                afterRemove()
            },
        )
    }

    private fun setSlot(entry: Entry) {
        entries = List(FingerprintQuickOpenConfig.MAX_ENTRIES) { index ->
            if (index == editingIndex) entry else entries.getOrNull(index) ?: Entry.EMPTY
        }
    }

    private fun updateIcon(icon: String) {
        val entry = editing ?: return
        editing = Entry(entry.uri(), entry.label(), icon, entry.useRoot())
    }

    @Composable
    private fun IconPreview(entry: Entry, packageName: String, command: FingerprintQuickOpenShell?,
                            appIcon: @Composable (String) -> Unit, size: Int) {
        val customIcon = remember(entry.icon()) { FingerprintQuickOpenIcon.decode(entry.icon())?.asImageBitmap() }
        val icon = customIcon ?: if (command != null) {
            remember { FingerprintQuickOpenShell.icon(context).asImageBitmap() }
        } else null
        if (icon != null) Image(icon, null, Modifier.size(size.dp).clip(RoundedCornerShape(8.dp)))
        else if (packageName.isNotEmpty()) appIcon(packageName)
    }

    @Composable
    private fun appTitle(packageName: String): String {
        val label by produceState(packageName, packageName) {
            value = withContext(Dispatchers.IO) {
                val manager = context.packageManager
                try {
                    val info = manager.getApplicationInfo(packageName, PackageManager.MATCH_DISABLED_COMPONENTS)
                    manager.getApplicationLabel(info).toString()
                } catch (_: PackageManager.NameNotFoundException) {
                    packageName
                }
            }
        }
        return label
    }
}
