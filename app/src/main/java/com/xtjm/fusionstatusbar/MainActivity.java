package com.xtjm.fusionstatusbar;

import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

/* JADX INFO: loaded from: classes2.dex */
public final class MainActivity extends androidx.activity.ComponentActivity implements ControlCenterSettingsPage.Host {
    @Override public android.content.Context pageContext() { return this; }
    private static final java.lang.String KEY_SELECTED_PAGE = "selected_page";
    private static final String KEY_PAGE_SCROLL = "selected_page_scroll";
    private static final String KEY_PENDING_APP_LANGUAGE = "pending_app_language";
    private static final String KEY_PENDING_APP_LANGUAGE_CONFIG = "pending_app_language_config";
    private static final String KEY_PENDING_APP_LANGUAGE_PUBLICATION = "pending_app_language_publication";
    private static final String KEY_PENDING_APP_LANGUAGE_DRAFT = "pending_app_language_submitted_draft";
    private android.os.Bundle pendingAppLanguageRestore;
    private SettingsChoiceSelector appLanguageChoice;
    private int pendingAppLanguage = -1;
    private boolean languageConfigurationChange;
    private ControlCenterConfig pendingControlCenterSubmission;
    private ControlCenterConfig pendingControlCenterDraft;
    private ControlCenterConfig pendingLanguagePublication;
    private ControlCenterConfig pendingLanguageSubmittedDraft;
    private static final java.lang.String PROJECT_REPOSITORY_URL = "https://github.com/yudigaga/FusionStatusBar";
    private static final java.lang.String MIUIX_REPOSITORY_URL = "https://github.com/compose-miuix-ui/miuix";
    private static final int REQUEST_EXPORT_LOGS = 1027;
    private android.view.View activationIndicator;
    private android.database.ContentObserver activationObserver;
    private AutoCloseable runtimeConfigExchange;
    private android.widget.TextView activationSummary;
    private android.widget.TextView activationTitle;
    private android.widget.Switch hideLauncherIconSwitch;
    private android.widget.Switch floatingNavigationSwitch;
    private android.widget.Switch hideGestureLineSwitch;
    private android.widget.Switch chainStartSwitch;
    private android.widget.Switch screenshotClipboardSwitch;
    private android.widget.Switch removeScreenshotRestrictionsSwitch;
    private android.widget.Switch moduleLoggingSwitch;
    private boolean updatingAuxiliarySwitches;
    private android.widget.TextView clockSettingsSummary;
    private com.xtjm.fusionstatusbar.FusionConfig config;
    private android.widget.LinearLayout controlCenterActivePreview;
    private android.widget.LinearLayout controlCenterActualPanel;
    private com.xtjm.fusionstatusbar.ControlCenterActualEditor controlCenterActualPreview;
    private android.widget.TextView controlCenterActualSummary;
    private android.widget.LinearLayout controlCenterAvailablePreview;
    private android.widget.Button controlCenterCompactModeButton;
    private com.xtjm.fusionstatusbar.ControlCenterGridEditor controlCenterGridEditor;
    private android.widget.LinearLayout controlCenterGridPanel;
    private ControlCenterWallpaperWorkspace controlCenterWallpaperWorkspace;
    private android.widget.LinearLayout controlCenterPreview;
    private int controlCenterPreviewPolls;
    private long controlCenterPreviewRequest;
    private android.view.View controlCenterPreviewTitle;
    private android.widget.Button controlCenterPushButton;
    private android.widget.Button controlCenterRegularModeButton;
    private LinearLayout controlOrientationBar;
    private android.widget.Button portraitCanvasButton, landscapeCanvasButton;
    private android.widget.Button mediaPreviewButton, landscapePreviewButton;
    private android.widget.TextView controlCenterSummary;
    private android.widget.Switch controlCenterEnabledSwitch;
    private android.widget.Button controlCenterUndoButton;
    private android.widget.Button controlCenterRedoButton;
    private ControlCenterSettingsPage controlCenterSettingsPage;
    private ControlCenterPageCoordinator editorPage;
    private android.widget.TextView controlCenterDraftHint;
    private android.widget.Button controlCenterDraftRetryButton;
    private ControlCenterPreviewLoader previewLoader;
    private FusionConfigRepository.Session configSession;
    private DiagnosticLogExporter.ExportOptions pendingDiagnosticOptions =
            DiagnosticLogExporter.ExportOptions.defaults();
    private java.util.concurrent.atomic.AtomicBoolean diagnosticExportCancellation;
    private android.app.Dialog diagnosticExportDialog;
    private MiuixSheetHost utilitySheets;
    private boolean settingsLoaded;
    private boolean controlCenterSaving;
    private boolean configWriteInFlight;
    private boolean configRestoring;
    private android.widget.Button restartingSystemUiButton;
    private Runnable pendingSystemUiRestart;
    private CharSequence restartButtonLabel;
    private boolean controlCenterSaveFailed;
    private long controlCenterSavedRevision;
    private boolean suppressEditorSelection;
    private boolean resumed;
    private android.view.View startupOverlay;
    private SettingsDialogController settingsDialogs;
    private SettingsPageController settingsPages;
    private ConfigurationBackupController backupController;
    private LayoutPresetController presetController;
    private SettingsStartupCoordinator startupCoordinator;
    private android.widget.TextView controlCenterCanvasSummary;
    private android.widget.TextView controlCenterPublishHint;
    private android.widget.TextView controlCenterReferenceToggle;
    private boolean controlCenterReferenceExpanded;
    private android.widget.TextView fusionSettingsSummary;
    private android.widget.TextView layoutSettingsSummary;
    private android.widget.TextView notificationClockSummary;
    private android.widget.TextView notificationListPreview;
    private android.widget.TextView notificationListSummary;
    private android.widget.LinearLayout notificationPreview;
    private android.widget.TextView notificationTimePreview;
    private android.widget.ScrollView pageScroll;
    private DesktopSettingsPage desktopSettingsPage;
    private MiuixNavigation miuixNavigation;
    private MiuixPreviewMode miuixPreviewMode;
    private boolean pendingSettingsSave;
    private com.xtjm.fusionstatusbar.FusionIconView preview;
    private com.xtjm.fusionstatusbar.FusionPreviewBackdrop previewBackdrop;
    private int previewSliderIndex;
    private int selectedPage;
    private android.widget.TextView telemetrySettingsSummary;
    private boolean updating;
    private static final int[] TELEMETRY_TITLES = {com.xtjm.fusionstatusbar.R.string.telemetry_temperatures, com.xtjm.fusionstatusbar.R.string.telemetry_power_current, com.xtjm.fusionstatusbar.R.string.telemetry_net_speed};
    private static final java.lang.String[] CONTROL_TILE_SPECS = {"cell", "wifi", "bt", "airplane", "mute", "flashlight", "screenshot", "batterysaver", "rotation", "controls", "custom(com.miui.screenrecorder/.service.QuickService)", "hotspot", "satellite", "autobrightness", "screenlock", "night", "quietmode", "gps", "nfc", "sync", "vibrate", "edit", "settings", "wallet", "internet"};
    private static final int[] CONTROL_TILE_LABELS = {R.string.ui_main_a0e635b985, R.string.ui_main_780ff71c8f, R.string.ui_main_c4dc12d3de, R.string.ui_main_599fbf62ae, R.string.ui_main_afdbd1ddec, R.string.ui_main_cfa348a535, R.string.ui_main_9bed17eabd, R.string.ui_main_d31d72e630, R.string.ui_main_8f1079b06e, R.string.ui_control_component_device_controls, R.string.ui_main_8766c4e8d4, R.string.ui_main_4fcaa2ab50, R.string.ui_main_e089904118, R.string.ui_main_b35ef53715, R.string.ui_main_84c5bdd621, R.string.ui_main_27f2e31b49, R.string.ui_main_00188fe7a9, R.string.ui_main_88c34452cc, R.string.ui_main_65f7a7975a, R.string.ui_main_e88ab5ba61, R.string.ui_main_117bac1e45, R.string.ui_main_a7f814c0a4, R.string.ui_main_7debf9cb03, R.string.ui_main_c434901e8a, R.string.ui_main_4ed766e0c3};
    private final android.widget.Switch[] telemetrySwitches = new android.widget.Switch[3];
    private final SettingsChoiceSelector[] telemetryPositions = new SettingsChoiceSelector[3];
    private final android.widget.LinearLayout[] pages = new android.widget.LinearLayout[6];
    private final android.widget.LinearLayout[] navigationItems = new android.widget.LinearLayout[6];
    private long lastControlCenterPreviewFailure = -1;
    private final java.util.ArrayList<java.lang.String> controlCenterCapturedSpecs = new java.util.ArrayList<>();
    private final java.util.ArrayList<java.lang.String> controlCenterNativeCatalog = new java.util.ArrayList<>();
    private java.util.List<ControlCenterAppTiles.Entry> controlCenterAppTiles = java.util.Collections.emptyList();
    private boolean controlCenterAppTilesLoading;
    private Runnable controlCenterAppTilesReady;
    private java.lang.ref.WeakReference<ControlCenterGroupEditor> controlCenterGroupEditor =
            new java.lang.ref.WeakReference<>(null);
    private boolean previewWifi = true;
    private final android.os.Handler saveHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final java.lang.Runnable controlCenterPreviewPoll = new java.lang.Runnable() { // from class: com.xtjm.fusionstatusbar.MainActivity.1
        @Override // java.lang.Runnable
        public void run() {
            com.xtjm.fusionstatusbar.MainActivity.this.pollControlCenterPreview();
        }
    };
    private final java.lang.Runnable saveSettings = new java.lang.Runnable() { // from class: com.xtjm.fusionstatusbar.MainActivity.2
        @Override // java.lang.Runnable
        public final void run() {
            com.xtjm.fusionstatusbar.MainActivity.this.lambda$new$0();
        }
    };

    interface BooleanUpdate {
        void apply(boolean z);
    }

    interface DialogBuilder {
        void build(android.widget.LinearLayout linearLayout);
    }

    interface IntegerUpdate {
        void apply(int i);
    }

    interface ScaleUpdate {
        com.xtjm.fusionstatusbar.FusionConfig apply(int i);
    }

    public void lambda$new$0() {
        if (controlCenterSaving || configRestoring || configWriteInFlight) return;
        this.pendingSettingsSave = false;
        if (configSession == null || config == null) return;
        FusionConfig submitted = config;
        configWriteInFlight = true;
        configSession.write(submitted, result -> {
            configWriteInFlight = false;
            if (!result.success) {
                pendingSettingsSave = true;
                cancelPendingAppLanguage();
                cancelPendingSystemUiRestart();
                Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
            } else if (config == submitted) {
                config = result.config;
                controlCenterSavedRevision = result.revision;
                editorPage.published(result.revision);
                updateSettingsSummaries();
            }
            if (result.success && pendingLanguagePublication != null) {
                controlCenterSettingsPage.saved(pendingLanguageSubmittedDraft == null
                        ? pendingLanguagePublication : pendingLanguageSubmittedDraft, result.config.controlCenter);
                pendingLanguagePublication = null;
                pendingLanguageSubmittedDraft = null;
                persistEditorSession();
            }
            if (result.success && pendingSettingsSave) flushSettingsSave();
            continuePendingSystemUiRestart();
        });
    }

    @Override // android.app.Activity
    protected void onCreate(android.os.Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) selectedPage = savedInstanceState.getInt(KEY_SELECTED_PAGE, 0);
        pendingAppLanguageRestore = copyPendingAppLanguage(savedInstanceState);
        runtimeConfigExchange = RuntimeConfigExchange.registerSettings(this);
        FingerprintQuickOpenRuntime.publish(this, FingerprintQuickOpenConfig.read(this), null);
        MiscSystemConfigExchange.publish(this, MiscConfig.read(this));
        setContentView(com.xtjm.fusionstatusbar.R.layout.activity_main);
        installStartupOverlay();
        editorPage = new ControlCenterPageCoordinator(new ControlCenterDraftStore(this), this::updateSettingsSummaries);
        previewLoader = new ControlCenterPreviewLoader(this);
        configSession = FusionConfigRepository.forApplication(this).newSession();
        startupCoordinator = new SettingsStartupCoordinator(configSession, editorPage,
                new SettingsStartupCoordinator.Host() {
                    @Override public boolean isAlive() { return !isDestroyed() && !isFinishing(); }

                    @Override public void onSettingsReady(SettingsStartupCoordinator.Snapshot loaded,
                            ControlCenterEditorSession restoredSession, android.os.Bundle state) {
                        config = loaded.config;
                        controlCenterSavedRevision = loaded.revision;
                        controlCenterSettingsPage = new ControlCenterSettingsPage(restoredSession);
                        initializeSettingsViews(state);
                        settingsLoaded = true;
                        if (controlCenterSettingsPage.isDirty())
                            Toast.makeText(MainActivity.this, R.string.editor_draft_restored, Toast.LENGTH_SHORT).show();
                        refreshOverview();
                        ((android.view.ViewGroup) startupOverlay.getParent()).removeView(startupOverlay);
                        startupOverlay = null;
                        resumePendingAppLanguage(state);
                    }

                    @Override public void onDeferredActivityResult(int requestCode, int resultCode,
                            android.content.Intent data) {
                        backupController().onActivityResult(requestCode, resultCode, data);
                    }
                });
        startupCoordinator.start(savedInstanceState);
    }

    private void installStartupOverlay() {
        android.widget.FrameLayout root = findViewById(android.R.id.content);
        android.widget.FrameLayout overlay = new android.widget.FrameLayout(this);
        overlay.setBackgroundColor(pageColor());
        overlay.setClickable(true);
        android.widget.LinearLayout loading = new android.widget.LinearLayout(this);
        loading.setOrientation(LinearLayout.VERTICAL);
        loading.setGravity(android.view.Gravity.CENTER);
        android.widget.ProgressBar progress = new android.widget.ProgressBar(this);
        loading.addView(progress, new android.widget.LinearLayout.LayoutParams(dp(40), dp(40)));
        android.widget.TextView label = labelView(getString(R.string.starting_settings), 15, false);
        label.setContentDescription(getString(R.string.starting_settings));
        label.setTextColor(textSecondaryColor());
        android.widget.LinearLayout.LayoutParams labelParams = matchWrap();
        labelParams.topMargin = dp(16);
        loading.addView(label, labelParams);
        overlay.addView(loading, new android.widget.FrameLayout.LayoutParams(-2, -2, android.view.Gravity.CENTER));
        loading.setVisibility(View.GONE);
        overlay.addView(MiuixControls.startup(this, getString(R.string.starting_settings)),
                new android.widget.FrameLayout.LayoutParams(-1, -1));
        root.addView(overlay, new android.widget.FrameLayout.LayoutParams(-1, -1));
        startupOverlay = overlay;
    }

    private void initializeSettingsViews(android.os.Bundle savedInstanceState) {
        final android.widget.Button restartSystemUi = (android.widget.Button) findViewById(com.xtjm.fusionstatusbar.R.id.restart_systemui_button);
        restartSystemUi.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.3
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$1(restartSystemUi, view);
            }
        });
        findViewById(com.xtjm.fusionstatusbar.R.id.export_logs_button).setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.4
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$2(view);
            }
        });
        this.preview = (com.xtjm.fusionstatusbar.FusionIconView) findViewById(com.xtjm.fusionstatusbar.R.id.preview);
        this.previewBackdrop = (com.xtjm.fusionstatusbar.FusionPreviewBackdrop) findViewById(com.xtjm.fusionstatusbar.R.id.preview_backdrop);
        refreshPreview();
        this.preview.setPreviewConfig(this.config);
        android.widget.RadioGroup previewMode = (android.widget.RadioGroup) findViewById(com.xtjm.fusionstatusbar.R.id.preview_mode);
        previewMode.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.5
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.RadioGroup radioGroup, int i) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$3(radioGroup, i);
            }
        });
        bindScale(com.xtjm.fusionstatusbar.R.id.icon_size_seek, com.xtjm.fusionstatusbar.R.id.icon_size_value, new com.xtjm.fusionstatusbar.MainActivity.ScaleUpdate() { // from class: com.xtjm.fusionstatusbar.MainActivity.6
            @Override // com.xtjm.fusionstatusbar.MainActivity.ScaleUpdate
            public final com.xtjm.fusionstatusbar.FusionConfig apply(int i) {
                com.xtjm.fusionstatusbar.FusionConfig lambda$onCreate$4 = com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$4(i);
                return lambda$onCreate$4;
            }
        });
        bindScale(com.xtjm.fusionstatusbar.R.id.stroke_size_seek, com.xtjm.fusionstatusbar.R.id.stroke_size_value, new com.xtjm.fusionstatusbar.MainActivity.ScaleUpdate() { // from class: com.xtjm.fusionstatusbar.MainActivity.7
            @Override // com.xtjm.fusionstatusbar.MainActivity.ScaleUpdate
            public final com.xtjm.fusionstatusbar.FusionConfig apply(int i) {
                com.xtjm.fusionstatusbar.FusionConfig lambda$onCreate$5 = com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$5(i);
                return lambda$onCreate$5;
            }
        });
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.custom_clock_switch)).setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.8
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$6(compoundButton, z);
            }
        });
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.show_weather_switch)).setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.9
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$7(compoundButton, z);
            }
        });
        android.widget.EditText clockFormatInput = (android.widget.EditText) findViewById(com.xtjm.fusionstatusbar.R.id.clock_format_input);
        final android.widget.TextView clockFormatError = (android.widget.TextView) findViewById(com.xtjm.fusionstatusbar.R.id.clock_format_error);
        clockFormatInput.addTextChangedListener(new android.text.TextWatcher() { // from class: com.xtjm.fusionstatusbar.MainActivity.10
            @Override // android.text.TextWatcher
            public void beforeTextChanged(java.lang.CharSequence text, int start, int count, int after) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(java.lang.CharSequence text, int start, int before, int count) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(android.text.Editable text) {
                if (com.xtjm.fusionstatusbar.MainActivity.this.updating) {
                    return;
                }
                java.lang.String pattern = text.toString();
                boolean valid = com.xtjm.fusionstatusbar.ClockTextFormatter.isValidPattern(pattern);
                clockFormatError.setVisibility(valid ? View.GONE : View.VISIBLE);
                if (valid) {
                    com.xtjm.fusionstatusbar.MainActivity.this.config = com.xtjm.fusionstatusbar.MainActivity.this.config.withClockPattern(pattern);
                    com.xtjm.fusionstatusbar.MainActivity.this.updatePreviewElements();
                    com.xtjm.fusionstatusbar.MainActivity.this.scheduleSettingsSave();
                }
            }
        });
        bindSpanOffset(com.xtjm.fusionstatusbar.R.id.span_horizontal_seek, com.xtjm.fusionstatusbar.R.id.span_horizontal_value, true);
        bindSpanOffset(com.xtjm.fusionstatusbar.R.id.span_vertical_seek, com.xtjm.fusionstatusbar.R.id.span_vertical_value, false);
        bindTelemetryControls();
        android.widget.Switch doubleRow = (android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.double_row_switch);
        doubleRow.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.11
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$8(compoundButton, z);
            }
        });
        android.widget.Switch spanRows = (android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.span_rows_switch);
        spanRows.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.12
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$9(compoundButton, z);
            }
        });
        android.widget.Switch wifiIcon = (android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.wifi_icon_switch);
        wifiIcon.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.13
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onCreate$10(compoundButton, z);
            }
        });
        bindPosition(com.xtjm.fusionstatusbar.R.id.clock_side, com.xtjm.fusionstatusbar.R.id.clock_row, 0);
        bindPosition(com.xtjm.fusionstatusbar.R.id.notification_side, com.xtjm.fusionstatusbar.R.id.notification_row, 1);
        bindPosition(com.xtjm.fusionstatusbar.R.id.system_side, com.xtjm.fusionstatusbar.R.id.system_row, 2);
        android.widget.SeekBar statusHeight = (android.widget.SeekBar) findViewById(com.xtjm.fusionstatusbar.R.id.statusbar_height_seek);
        final android.widget.TextView statusHeightLabel = (android.widget.TextView) findViewById(com.xtjm.fusionstatusbar.R.id.statusbar_height_label);
        statusHeight.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.14
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                int height = progress + 32;
                statusHeightLabel.setText(com.xtjm.fusionstatusbar.MainActivity.this.getString(com.xtjm.fusionstatusbar.R.string.statusbar_height_value, new java.lang.Object[]{java.lang.Integer.valueOf(height)}));
                if (fromUser && !com.xtjm.fusionstatusbar.MainActivity.this.updating) {
                    com.xtjm.fusionstatusbar.MainActivity.this.update(com.xtjm.fusionstatusbar.MainActivity.this.config.withStatusBarHeight(height));
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(android.widget.SeekBar bar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(android.widget.SeekBar bar) {
            }
        });
        installMiuixSettingsUi();
        applyControls();
        if (savedInstanceState != null) {
            selectPage(savedInstanceState.getInt(KEY_SELECTED_PAGE, 0));
            int scroll = savedInstanceState.getInt(KEY_PAGE_SCROLL, 0);
            if (pageScroll != null) pageScroll.post(() -> pageScroll.scrollTo(0, scroll));
        }
    }

    public void lambda$onCreate$1(android.widget.Button restartSystemUi, android.view.View view) {
        restartSystemUi(restartSystemUi);
    }

    public void lambda$onCreate$2(android.view.View view) {
        chooseLogDestination();
    }

    public void lambda$onCreate$3(android.widget.RadioGroup group, int checkedId) {
        this.previewWifi = checkedId == com.xtjm.fusionstatusbar.R.id.preview_wifi;
        refreshPreview();
    }

    public com.xtjm.fusionstatusbar.FusionConfig lambda$onCreate$4(int value) {
        return this.config.withIconScale(value);
    }

    public com.xtjm.fusionstatusbar.FusionConfig lambda$onCreate$5(int value) {
        return this.config.withStrokeScale(value);
    }

    public void lambda$onCreate$6(android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withCustomClock(checked));
        }
    }

    public void lambda$onCreate$7(android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withShowWeather(checked));
        }
    }

    public void lambda$onCreate$8(android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withDoubleRow(checked));
        }
    }

    public void lambda$onCreate$9(android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withSpanRows(checked));
        }
    }

    public void lambda$onCreate$10(android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withWifiIcon(checked));
        }
    }

    @Override // android.app.Activity
    protected void onSaveInstanceState(android.os.Bundle outState) {
        boolean previous = suppressEditorSelection;
        suppressEditorSelection = true;
        if (controlCenterWallpaperWorkspace != null) controlCenterWallpaperWorkspace.close();
        if (isChangingConfigurations() || languageConfigurationChange || pendingAppLanguage >= 0
                || pendingAppLanguageRestore != null) {
            outState.putInt(KEY_SELECTED_PAGE, this.selectedPage);
            if (pageScroll != null) outState.putInt(KEY_PAGE_SCROLL, pageScroll.getScrollY());
        }
        if (pendingAppLanguage >= 0 && config != null) {
            ControlCenterConfig publication = pendingControlCenterSubmission != null
                    ? pendingControlCenterSubmission : pendingLanguagePublication;
            outState.putInt(KEY_PENDING_APP_LANGUAGE, pendingAppLanguage);
            outState.putBoolean(KEY_PENDING_APP_LANGUAGE_PUBLICATION, publication != null);
            outState.putBundle(KEY_PENDING_APP_LANGUAGE_CONFIG,
                    (publication == null ? config : config.withControlCenter(publication)).toBundle());
            ControlCenterConfig rawDraft = pendingControlCenterDraft != null
                    ? pendingControlCenterDraft : pendingLanguageSubmittedDraft;
            if (rawDraft != null) {
                android.os.Bundle draftState = new android.os.Bundle();
                rawDraft.writeTo(draftState);
                outState.putBundle(KEY_PENDING_APP_LANGUAGE_DRAFT, draftState);
            }
        } else if (pendingAppLanguageRestore != null) {
            outState.putAll(pendingAppLanguageRestore);
        }
        if (editorPage != null) editorPage.saveState(outState);
        super.onSaveInstanceState(outState);
        suppressEditorSelection = previous;
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        resumed = true;
        suppressEditorSelection = false;
        if (controlCenterSettingsPage != null && controlCenterGridEditor != null)
            controlCenterGridEditor.restoreSelection(controlCenterSettingsPage.selection());
        if (desktopSettingsPage != null) desktopSettingsPage.refresh();
        refreshControlCenterAppTiles();
        if (this.activationObserver == null) {
            this.activationObserver = new android.database.ContentObserver(new android.os.Handler(android.os.Looper.getMainLooper())) { // from class: com.xtjm.fusionstatusbar.MainActivity.15
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange) {
                    com.xtjm.fusionstatusbar.MainActivity.this.refreshOverview();
                    updateSettingsSummaries();
                }
            };
            getContentResolver().registerContentObserver(com.xtjm.fusionstatusbar.FusionActivationStatus.contentUri(), false, this.activationObserver);
        }
        refreshOverview();
        if (this.controlCenterActualPreview != null) {
            loadLatestControlCenterPreview();
            if (this.config != null && controlCenterPreviewRequest > 0) {
                this.controlCenterPreviewPolls = 0;
                this.saveHandler.removeCallbacks(this.controlCenterPreviewPoll);
                this.saveHandler.post(this.controlCenterPreviewPoll);
            }
        }
    }

    private void installMiuixSettingsUi() {
        int systemUi;
        android.view.View previewModeView = findViewById(com.xtjm.fusionstatusbar.R.id.preview_mode);
        if (!(previewModeView.getParent() instanceof android.widget.LinearLayout)) {
            return;
        }
        android.widget.LinearLayout root = (android.widget.LinearLayout) previewModeView.getParent();
        root.setPadding(dp(18), dp(12), dp(18), dp(116));
        root.setBackgroundColor(pageColor());
        android.view.Window window = getWindow();
        window.setStatusBarColor(pageColor());
        window.setNavigationBarColor(pageColor());
        int systemUi2 = window.getDecorView().getSystemUiVisibility();
        if (isNightMode()) {
            systemUi = systemUi2 & (-8209);
        } else {
            systemUi = systemUi2 | 8208;
        }
        window.getDecorView().setSystemUiVisibility(systemUi);
        final android.view.View restart = findViewById(com.xtjm.fusionstatusbar.R.id.restart_systemui_button);
        final android.view.View export = findViewById(com.xtjm.fusionstatusbar.R.id.export_logs_button);
        android.widget.TextView previewTitle = (android.widget.TextView) root.getChildAt(4);
        android.widget.FrameLayout previewFrame = (android.widget.FrameLayout) findViewById(com.xtjm.fusionstatusbar.R.id.preview_frame);
        root.removeView(previewTitle);
        root.removeView(previewFrame);
        root.removeView(previewModeView);
        for (int index = 0; index < root.getChildCount(); index++) {
            root.getChildAt(index).setVisibility(View.GONE);
        }
        this.pageScroll = (android.widget.ScrollView) root.getParent();
        android.view.ViewGroup viewGroup = (android.view.ViewGroup) this.pageScroll.getParent();
        android.view.ViewGroup.LayoutParams originalParams = this.pageScroll.getLayoutParams();
        viewGroup.removeView(this.pageScroll);
        android.widget.FrameLayout frameLayout = new android.widget.FrameLayout(this);
        frameLayout.setClipChildren(false);
        frameLayout.setClipToPadding(false);
        frameLayout.setBackgroundColor(pageColor());
        viewGroup.addView(frameLayout, originalParams);
        frameLayout.addView(this.pageScroll, new android.widget.FrameLayout.LayoutParams(-1, -1));
        android.widget.LinearLayout desktopPage = newPage(root, 0, getString(R.string.ui_main_65fdeb927b));
        desktopSettingsPage = new DesktopSettingsPage(this);
        desktopSettingsPage.installInto(desktopPage);
        android.widget.LinearLayout statusPage = newPage(root, 1, getString(R.string.ui_main_f90aa1fc7e));
        previewTitle.setText(getString(R.string.ui_main_de61aa8e1c));
        previewTitle.setTextSize(15.0f);
        previewTitle.setTextColor(textSecondaryColor());
        android.widget.LinearLayout.LayoutParams previewHeadingParams = matchWrap();
        previewHeadingParams.topMargin = dp(16);
        previewHeadingParams.bottomMargin = dp(8);
        statusPage.addView(previewTitle, previewHeadingParams);
        previewFrame.setBackground(rounded(android.graphics.Color.parseColor("#FF1C242C"), dp(8)));
        previewFrame.setClipToOutline(true);
        statusPage.addView(previewFrame, new android.widget.LinearLayout.LayoutParams(-1, dp(200)));
        previewModeView.setVisibility(View.GONE);
        statusPage.addView(previewModeView, new LinearLayout.LayoutParams(0, 0));
        miuixPreviewMode = new MiuixPreviewMode((android.widget.RadioGroup) previewModeView);
        statusPage.addView(miuixPreviewMode.getView(), matchWrap());
        statusPage.addView(sectionTitle(getString(R.string.ui_main_c9fd96e1da)));
        android.widget.LinearLayout personalizationCard = card();
        statusPage.addView(personalizationCard, matchWrap());
        android.widget.LinearLayout fusionRow = addPreference(personalizationCard, getString(R.string.size_title), getString(R.string.ui_main_6164fd65d1), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.16
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$installMiuixSettingsUi$11(view);
            }
        });
        this.fusionSettingsSummary = (android.widget.TextView) fusionRow.getTag();
        addDivider(personalizationCard);
        android.widget.LinearLayout layoutRow = addPreference(personalizationCard, getString(R.string.layout_title), getString(R.string.ui_main_1a55548023), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.17
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$installMiuixSettingsUi$12(view);
            }
        });
        this.layoutSettingsSummary = (android.widget.TextView) layoutRow.getTag();
        addDivider(personalizationCard);
        addPreference(personalizationCard,
                getString(R.string.ui_main_icon_visibility_customization),
                getString(R.string.ui_main_icon_visibility_customization_summary),
                view -> showIconVisibilityDialog());
        addDivider(personalizationCard);
        android.widget.LinearLayout clockRow = addPreference(personalizationCard, getString(R.string.clock_settings_title), getString(R.string.ui_main_fd69741299), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.18
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$installMiuixSettingsUi$13(view);
            }
        });
        this.clockSettingsSummary = (android.widget.TextView) clockRow.getTag();
        addDivider(personalizationCard);
        android.widget.LinearLayout telemetryRow = addPreference(personalizationCard, getString(R.string.telemetry_title), getString(R.string.ui_main_a59a4239b0), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.19
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$installMiuixSettingsUi$14(view);
            }
        });
        this.telemetrySettingsSummary = (android.widget.TextView) telemetryRow.getTag();
        addDivider(personalizationCard);
        addPreference(personalizationCard, getString(R.string.status_gestures), getString(R.string.status_gestures_hint),
                this::showStatusGestures);
        addDivider(personalizationCard);
        addPreference(personalizationCard, getString(R.string.scenes_title), getString(R.string.scenes_hint),
                this::showSceneRules);
        android.widget.LinearLayout notificationPage = newPage(root, 2, getString(R.string.ui_main_c99b62d26b));
        notificationPage.addView(sectionTitle(getString(R.string.ui_main_de61aa8e1c)));
        this.notificationPreview = new android.widget.LinearLayout(this);
        this.notificationPreview.setOrientation(LinearLayout.VERTICAL);
        this.notificationPreview.setGravity(17);
        this.notificationPreview.setBackground(rounded(android.graphics.Color.parseColor("#FF1C242C"), dp(8)));
        this.notificationTimePreview = labelView("14:37", 52.0f, true);
        this.notificationTimePreview.setTextColor(-1);
        this.notificationTimePreview.setGravity(17);
        this.notificationTimePreview.setPadding(dp(12), 0, dp(12), 0);
        this.notificationTimePreview.setSingleLine(false);
        this.notificationTimePreview.setMaxLines(2);
        this.notificationPreview.addView(this.notificationTimePreview, new android.widget.LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.notificationListPreview = labelView(getString(R.string.ui_main_605a85c998), 14.0f, false);
        this.notificationListPreview.setTextColor(-1);
        this.notificationListPreview.setGravity(16);
        this.notificationListPreview.setPadding(dp(16), 0, dp(16), 0);
        this.notificationPreview.addView(this.notificationListPreview, new android.widget.LinearLayout.LayoutParams(-1, dp(44)));
        notificationPage.addView(this.notificationPreview, new android.widget.LinearLayout.LayoutParams(-1, dp(212)));
        notificationPage.addView(sectionTitle(getString(R.string.ui_main_d3d59c09bd)));
        android.widget.LinearLayout notificationCard = card();
        notificationPage.addView(notificationCard, matchWrap());
        android.widget.LinearLayout notificationRow = addPreference(notificationCard, getString(R.string.ui_control_settings_notification_clock), getString(R.string.ui_main_255a39f160), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.20
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$installMiuixSettingsUi$15(view);
            }
        });
        this.notificationClockSummary = (android.widget.TextView) notificationRow.getTag();
        addDivider(notificationCard);
        android.widget.LinearLayout listRow = addPreference(notificationCard, getString(R.string.ui_control_settings_notification_list), getString(R.string.ui_main_3721efa12a), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.21
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$installMiuixSettingsUi$17(view);
            }
        });
        this.notificationListSummary = (android.widget.TextView) listRow.getTag();
        android.widget.LinearLayout controlCenterPage = newPage(root, 3, getString(R.string.ui_control_card_control_center));
        installControlCenterPage(controlCenterPage);
        LinearLayout scenesCard = card();
        addPreference(scenesCard, getString(R.string.scenes_title), getString(R.string.scenes_hint),
                this::showSceneRules);
        controlCenterPage.addView(scenesCard, controlCenterSectionParams());
        android.widget.LinearLayout miscellaneousPage = newPage(root, 4, getString(R.string.ui_main_1f251c8a07));
        miscellaneousPage.addView(sectionTitle(getString(R.string.gesture_navigation)));
        android.widget.LinearLayout gestureNavigationCard = card();
        miscellaneousPage.addView(gestureNavigationCard, matchWrap());
        hideGestureLineSwitch = addSwitch(gestureNavigationCard, getString(R.string.hide_gesture_line),
                getString(R.string.hide_gesture_line_summary), config.hideGestureLine,
                value -> update(config.withHideGestureLine(value)));
        miscellaneousPage.addView(sectionTitle(getString(R.string.ui_main_3771dd6baa)));
        android.widget.LinearLayout miscellaneousCard = card();
        miscellaneousPage.addView(miscellaneousCard, matchWrap());
        chainStartSwitch = addSwitch(miscellaneousCard, getString(R.string.ui_main_8c2366a96d),
                getString(R.string.ui_main_fbab901503),
                MiscConfig.read(this).removeChainStartDialog, this::setChainStartDialogRemoved);
        miscellaneousPage.addView(sectionTitle(getString(R.string.ui_main_9bed17eabd)));
        android.widget.LinearLayout screenshotCard = card();
        miscellaneousPage.addView(screenshotCard, matchWrap());
        MiscConfig screenshotConfig = MiscConfig.read(this);
        screenshotClipboardSwitch = addSwitch(screenshotCard, getString(R.string.ui_main_10045df8c9),
                getString(R.string.ui_main_0c1893535c),
                screenshotConfig.screenshotClipboardEnabled, this::setScreenshotClipboardEnabled);
        removeScreenshotRestrictionsSwitch = addSwitch(screenshotCard,
                getString(R.string.remove_screenshot_restrictions),
                getString(R.string.remove_screenshot_restrictions_summary),
                screenshotConfig.removeScreenshotRestrictions, this::setRemoveScreenshotRestrictions);
        installSecurityCenterOptions(miscellaneousPage);
        android.widget.LinearLayout settingsPage = newPage(root, 5, getString(R.string.ui_main_7debf9cb03));
        settingsPage.addView(sectionTitle(getString(R.string.ui_main_3b3dedd8c5)));
        android.widget.LinearLayout linearLayoutCard = card();
        settingsPage.addView(linearLayoutCard, matchWrap());
        this.activationIndicator = new android.view.View(this);
        this.activationTitle = new MiuixControls.Label(this);
        this.activationTitle.setText(getString(R.string.ui_main_8872ba182f));
        this.activationSummary = new MiuixControls.Label(this);
        MiuixControls.status(linearLayoutCard, (MiuixControls.Label) activationTitle,
                (MiuixControls.Label) activationSummary, activationIndicator);
        addDivider(linearLayoutCard);
        android.widget.LinearLayout modulePreferences = new android.widget.LinearLayout(this);
        modulePreferences.setOrientation(LinearLayout.VERTICAL);
        modulePreferences.setPadding(dp(20), dp(4), dp(18), dp(8));
        linearLayoutCard.addView(modulePreferences, matchWrap());
        hideLauncherIconSwitch = addSwitch(modulePreferences, getString(R.string.hide_launcher_icon),
                getString(R.string.hide_launcher_icon_summary), LauncherIconVisibility.isHidden(this),
                this::setLauncherIconHidden);
        android.view.View launcherLabels = ((android.view.ViewGroup) hideLauncherIconSwitch
                .getParent()).getChildAt(0);
        launcherLabels.getLayoutParams().height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
        settingsPage.addView(sectionTitle(getString(R.string.ui_main_3c4065adbc)));
        android.widget.LinearLayout appearanceCard = card();
        settingsPage.addView(appearanceCard, matchWrap());
        appLanguageChoice = (SettingsChoiceSelector) addPageChoice(appearanceCard,
                getString(R.string.app_language_title), AppLanguageSettings.labels(this),
                AppLanguageSettings.selectedIndex(this), this::requestAppLanguage);
        addDivider(appearanceCard);
        floatingNavigationSwitch = addSwitch(appearanceCard, getString(R.string.ui_main_91ab2e741b), "",
                AppAppearanceSettings.floatingNavigation(this), this::setFloatingNavigation);
        settingsPage.addView(sectionTitle(getString(R.string.ui_main_b6f86d3938)));
        android.widget.LinearLayout deviceCard = card();
        settingsPage.addView(deviceCard, matchWrap());
        addDetail(deviceCard, getString(R.string.ui_main_01f2c16cda), android.os.Build.MANUFACTURER + "  " + android.os.Build.MODEL);
        addDivider(deviceCard);
        addDetail(deviceCard, getString(R.string.ui_main_1a1f6dff78), "Android " + android.os.Build.VERSION.RELEASE + "  ·  API " + android.os.Build.VERSION.SDK_INT);
        settingsPage.addView(sectionTitle(getString(R.string.ui_main_bed172efc9)));
        android.widget.LinearLayout aboutCard = card();
        settingsPage.addView(aboutCard, matchWrap());
        addDetail(aboutCard, "FusionStatusBar", getString(R.string.about_project_version,
                BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE));
        addDivider(aboutCard);
        addPreference(aboutCard, getString(R.string.about_project_repository),
                PROJECT_REPOSITORY_URL, view -> openRepositoryUrl(PROJECT_REPOSITORY_URL));
        addDivider(aboutCard);
        addPreference(aboutCard, getString(R.string.about_miuix_credit),
                getString(R.string.about_miuix_summary), view -> openRepositoryUrl(MIUIX_REPOSITORY_URL));
        settingsPage.addView(sectionTitle(getString(R.string.ui_main_0846bb3699)));
        android.widget.LinearLayout maintenanceCard = card();
        settingsPage.addView(maintenanceCard, matchWrap());
        addPreference(maintenanceCard, getString(R.string.editor_backup_export),
                getString(R.string.editor_backup_export_summary), view -> backupController().exportConfiguration());
        addDivider(maintenanceCard);
        addPreference(maintenanceCard, getString(R.string.editor_backup_import),
                getString(R.string.editor_backup_import_summary), view -> backupController().importConfiguration());
        addDivider(maintenanceCard);
        addPreference(maintenanceCard, getString(R.string.editor_backup_undo),
                getString(R.string.editor_backup_undo_summary), view -> backupController().undoRestore());
        addDivider(maintenanceCard);
        android.widget.LinearLayout desktopRestartRow = addPreference(maintenanceCard, getString(R.string.restart_desktop),
                getString(R.string.restart_desktop_summary), view -> showDesktopRestartConfirmation());
        desktopRestartRow.getChildAt(0).getLayoutParams().height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
        addDivider(maintenanceCard);
        addPreference(maintenanceCard, getString(R.string.restart_systemui), getString(R.string.ui_main_f1b4d5750c), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.24
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                restart.performClick();
            }
        });
        addDivider(maintenanceCard);
        moduleLoggingSwitch = addSwitch(maintenanceCard, getString(R.string.module_logging),
                "", Boolean.TRUE.equals(ModuleLoggingConfig.read(this)), this::setModuleLogging);
        addDivider(maintenanceCard);
        addPreference(maintenanceCard, getString(R.string.export_logs), getString(R.string.ui_main_16ffe4d1e6), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.25
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                export.performClick();
            }
        });
        addDivider(maintenanceCard);
        addPreference(maintenanceCard, getString(R.string.reset_settings), getString(R.string.ui_main_4fb9a43221), new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.26
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$installMiuixSettingsUi$22(view);
            }
        });
        android.widget.LinearLayout navigation = new android.widget.LinearLayout(this);
        navigation.setGravity(17);
        navigation.setPadding(dp(6), dp(4), dp(6), dp(4));
        android.graphics.drawable.GradientDrawable navigationBackground = rounded(surfaceColor(), dp(36));
        navigationBackground.setStroke(dp(1), android.graphics.Color.parseColor(isNightMode() ? "#FF3A3A3D" : "#FFE6E8EB"));
        navigation.setBackground(navigationBackground);
        navigation.setElevation(dp(12));
        int[] icons = {android.R.drawable.ic_menu_view, android.R.drawable.ic_menu_edit, android.R.drawable.ic_popup_reminder, android.R.drawable.ic_menu_view, android.R.drawable.ic_menu_more, android.R.drawable.ic_menu_manage};
        java.lang.String[] labels = {getString(R.string.ui_main_65fdeb927b), getString(R.string.ui_main_f90aa1fc7e), getString(R.string.ui_main_c99b62d26b), getString(R.string.ui_control_card_control_center), getString(R.string.ui_main_1f251c8a07), getString(R.string.ui_main_7debf9cb03)};
        int i = 0;
        while (i < this.pages.length) {
            final int page = i;
            android.widget.LinearLayout item = new android.widget.LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(17);
            item.setContentDescription(labels[i]);
            android.widget.ImageView icon = new android.widget.ImageView(this);
            icon.setImageResource(icons[i]);
            item.addView(icon, new android.widget.LinearLayout.LayoutParams(dp(23), dp(23)));
            android.widget.TextView label = labelView(labels[i], 11.0f, false);
            label.setGravity(17);
            android.widget.LinearLayout.LayoutParams labelParams = matchWrap();
            labelParams.topMargin = dp(5);
            item.addView(label, labelParams);
            item.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.27
                @Override // android.view.View.OnClickListener
                public final void onClick(android.view.View view) {
                    com.xtjm.fusionstatusbar.MainActivity.this.lambda$installMiuixSettingsUi$23(page, view);
                }
            });
            this.navigationItems[i] = item;
            navigation.addView(item, new android.widget.LinearLayout.LayoutParams(0, -1, 1.0f));
            i++;
            icons = icons;
            labels = labels;
        }
        android.widget.FrameLayout.LayoutParams navigationParams = new android.widget.FrameLayout.LayoutParams(-1, dp(68), 80);
        navigationParams.leftMargin = dp(18);
        navigationParams.rightMargin = dp(18);
        navigationParams.bottomMargin = dp(16);
        navigation.setVisibility(View.GONE);
        frameLayout.addView(navigation, navigationParams);
        miuixNavigation = new MiuixNavigation(this, this::selectPage);
        miuixNavigation.setFloating(AppAppearanceSettings.floatingNavigation(this));
        miuixNavigation.setHeightListener(height -> {
            root.setPadding(root.getPaddingLeft(), root.getPaddingTop(), root.getPaddingRight(), height + dp(16));
            desktopSettingsPage.setNavigationHeight(height + dp(16));
        });
        frameLayout.addView(miuixNavigation.getView(),
                new android.widget.FrameLayout.LayoutParams(-1, -2, android.view.Gravity.BOTTOM));
        selectPage(0);
        refreshOverview();
    }

    private void setFloatingNavigation(boolean enabled) {
        if (updatingAuxiliarySwitches) return;
        if (!AppAppearanceSettings.setFloatingNavigation(this, enabled)) {
            updatingAuxiliarySwitches = true;
            floatingNavigationSwitch.setChecked(!enabled);
            updatingAuxiliarySwitches = false;
            Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
            return;
        }
        if (miuixNavigation != null) miuixNavigation.setFloating(enabled);
    }

    private void setChainStartDialogRemoved(boolean enabled) {
        if (updatingAuxiliarySwitches) return;
        if (!MiscConfig.save(this, MiscConfig.read(this).withRemoveChainStartDialog(enabled))) {
            updatingAuxiliarySwitches = true;
            chainStartSwitch.setChecked(!enabled);
            updatingAuxiliarySwitches = false;
            Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void setModuleLogging(boolean enabled) {
        if (updatingAuxiliarySwitches || ModuleLoggingConfig.save(this, enabled)) return;
        updatingAuxiliarySwitches = true;
        moduleLoggingSwitch.setChecked(!enabled);
        updatingAuxiliarySwitches = false;
        Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
    }

    private final java.util.Map<SecurityCenterFeature, android.widget.Switch> securityFeatureSwitches =
            new java.util.EnumMap<>(SecurityCenterFeature.class);
    private View securityPrecisionSlider;

    private void installSecurityCenterOptions(LinearLayout page) {
        page.addView(sectionTitle(getString(R.string.ui_main_240e63fd16)));
        android.widget.TextView hint = labelView(getString(R.string.ui_main_cde09a7a38, "13.8.0-261020.0.1"),
                12f, false);
        hint.setTextColor(textSecondaryColor());
        page.addView(hint, matchWrap());
        int section = 0;
        LinearLayout group = null;
        MiscConfig initial = MiscConfig.read(this);
        for (SecurityCenterFeature feature : SecurityCenterFeature.values()) {
            if (feature.section != section) {
                section = feature.section;
                page.addView(sectionTitle(getString(section)));
                group = card();
                page.addView(group, matchWrap());
            }
            String summary = feature == SecurityCenterFeature.BATTERY_DETAILS
                    ? getString(feature.summary, "--") : getString(feature.summary);
            android.widget.Switch toggle = addSwitch(group, getString(feature.title), summary,
                    initial.isEnabled(feature), enabled -> setSecurityFeature(feature, enabled));
            securityFeatureSwitches.put(feature, toggle);
            if (feature == SecurityCenterFeature.SCREEN_ON_TIME)
                securityPrecisionSlider = addSlider(group, getString(R.string.ui_main_7390e5e477), getString(R.string.ui_main_d7c3ef9a57),
                        1, 60, initial.screenOnTimePrecisionMinutes, getString(R.string.ui_main_5b0acd185d), this::setScreenOnTimePrecision);
        }
    }

    private void setSecurityFeature(SecurityCenterFeature feature, boolean enabled) {
        if (updatingAuxiliarySwitches) return;
        if (!MiscConfig.save(this, MiscConfig.read(this).withSecurityFeature(feature, enabled))) {
            updatingAuxiliarySwitches = true;
            securityFeatureSwitches.get(feature).setChecked(!enabled);
            updatingAuxiliarySwitches = false;
            Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    void requestAppLanguage(int index) {
        if (index < 0 || index >= AppLanguageSettings.supportedTags().length) return;
        if (!settingsLoaded || configRestoring || isDestroyed() || isFinishing()
                || pendingSystemUiRestart != null || restartingSystemUiButton != null) {
            restoreAppLanguageChoice();
            Toast.makeText(this, R.string.restart_busy, Toast.LENGTH_SHORT).show();
            return;
        }
        pendingAppLanguage = index;
        if (appLanguageChoice != null) appLanguageChoice.setEnabled(false);
        continuePendingAppLanguage();
    }

    private void continuePendingAppLanguage() {
        if (pendingAppLanguage < 0 || !settingsLoaded || controlCenterSaving || configRestoring
                || configWriteInFlight || isDestroyed() || isFinishing()) return;
        if (pendingSettingsSave) {
            flushSettingsSave();
            return;
        }
        int requested = pendingAppLanguage;
        pendingAppLanguage = -1;
        languageConfigurationChange = true;
        if (!AppLanguageSettings.select(this, requested)) {
            languageConfigurationChange = false;
            Toast.makeText(this, R.string.app_language_change_failed, Toast.LENGTH_LONG).show();
        }
        restoreAppLanguageChoice();
    }

    private void cancelPendingAppLanguage() {
        pendingAppLanguage = -1;
        pendingLanguagePublication = null;
        pendingLanguageSubmittedDraft = null;
        pendingAppLanguageRestore = null;
        restoreAppLanguageChoice();
    }

    private static android.os.Bundle copyPendingAppLanguage(android.os.Bundle source) {
        if (source == null || !source.containsKey(KEY_PENDING_APP_LANGUAGE)) return null;
        android.os.Bundle config = source.getBundle(KEY_PENDING_APP_LANGUAGE_CONFIG);
        if (config == null) return null;
        android.os.Bundle copy = new android.os.Bundle();
        copy.putInt(KEY_PENDING_APP_LANGUAGE, source.getInt(KEY_PENDING_APP_LANGUAGE, -1));
        copy.putBoolean(KEY_PENDING_APP_LANGUAGE_PUBLICATION,
                source.getBoolean(KEY_PENDING_APP_LANGUAGE_PUBLICATION, false));
        copy.putBundle(KEY_PENDING_APP_LANGUAGE_CONFIG, new android.os.Bundle(config));
        android.os.Bundle draft = source.getBundle(KEY_PENDING_APP_LANGUAGE_DRAFT);
        if (draft != null) copy.putBundle(KEY_PENDING_APP_LANGUAGE_DRAFT, new android.os.Bundle(draft));
        return copy;
    }

    private void resumePendingAppLanguage(android.os.Bundle state) {
        if (pendingAppLanguageRestore != null) state = pendingAppLanguageRestore;
        pendingAppLanguageRestore = null;
        if (state == null) return;
        int requested = state.getInt(KEY_PENDING_APP_LANGUAGE, -1);
        android.os.Bundle intent = state.getBundle(KEY_PENDING_APP_LANGUAGE_CONFIG);
        if (requested < 0 || requested >= AppLanguageSettings.supportedTags().length || intent == null) return;
        FusionConfig resumed = FusionConfig.fromBundle(intent).withRevision(config.revision);
        if (state.getBoolean(KEY_PENDING_APP_LANGUAGE_PUBLICATION, false)) {
            pendingLanguagePublication = resumed.controlCenter;
            android.os.Bundle draft = state.getBundle(KEY_PENDING_APP_LANGUAGE_DRAFT);
            pendingLanguageSubmittedDraft = draft == null ? resumed.controlCenter : ControlCenterConfig.fromBundle(draft);
        } else resumed = resumed.withControlCenter(config.controlCenter);
        pendingAppLanguage = requested;
        if (appLanguageChoice != null) appLanguageChoice.setEnabled(false);
        // Resubmit the explicit intent; the previous Activity may have lost a failed-write callback.
        update(resumed);
        continuePendingAppLanguage();
    }

    private void restoreAppLanguageChoice() {
        // The choice commits its model after invoking the callback; restore on the next UI turn.
        saveHandler.post(() -> {
            if (isDestroyed() || appLanguageChoice == null) return;
            appLanguageChoice.setEnabled(true);
            appLanguageChoice.setSelection(AppLanguageSettings.selectedIndex(this));
        });
    }

    private void setScreenOnTimePrecision(int precision) {
        if (updatingAuxiliarySwitches) return;
        MiscConfig previous = MiscConfig.read(this);
        if (!MiscConfig.save(this, previous.withScreenOnTimePrecisionMinutes(precision))) {
            if (securityPrecisionSlider != null && securityPrecisionSlider.getTag() instanceof android.widget.SeekBar bar)
                bar.setProgress(previous.screenOnTimePrecisionMinutes - 1);
            Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void setScreenshotClipboardEnabled(boolean enabled) {
        if (updatingAuxiliarySwitches) return;
        if (!MiscConfig.save(this, MiscConfig.read(this).withScreenshotClipboardEnabled(enabled))) {
            updatingAuxiliarySwitches = true;
            screenshotClipboardSwitch.setChecked(!enabled);
            updatingAuxiliarySwitches = false;
            Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void setRemoveScreenshotRestrictions(boolean enabled) {
        if (updatingAuxiliarySwitches) return;
        if (!MiscConfig.save(this, MiscConfig.read(this).withRemoveScreenshotRestrictions(enabled))) {
            updatingAuxiliarySwitches = true;
            removeScreenshotRestrictionsSwitch.setChecked(!enabled);
            updatingAuxiliarySwitches = false;
            Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    public void lambda$installMiuixSettingsUi$11(android.view.View v) {
        showFusionDialog();
    }

    public void lambda$installMiuixSettingsUi$12(android.view.View v) {
        showLayoutDialog();
    }

    public void lambda$installMiuixSettingsUi$13(android.view.View v) {
        showClockDialog();
    }

    public void lambda$installMiuixSettingsUi$14(android.view.View v) {
        showTelemetryDialog();
    }

    public void lambda$installMiuixSettingsUi$15(android.view.View v) {
        showNotificationClockDialog();
    }

    public void lambda$installMiuixSettingsUi$17(android.view.View v) {
        showNotificationListDialog();
    }

    public void lambda$installMiuixSettingsUi$22(android.view.View v) {
        confirmResetSettings();
    }

    public void lambda$installMiuixSettingsUi$23(int page, android.view.View v) {
        selectPage(page);
    }

    private android.widget.LinearLayout newPage(android.widget.LinearLayout root, int index, java.lang.String heading) {
        android.widget.LinearLayout page = new android.widget.LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(MiuixControls.heading(this, heading), matchWrap());
        root.addView(page, matchWrap());
        this.pages[index] = page;
        return page;
    }

    private void installControlCenterPage(android.widget.LinearLayout page) {
        LinearLayout settingsCard = controlCenterCard();
        controlCenterEnabledSwitch = addSwitch(settingsCard, getString(R.string.ui_main_e7a426d04e),
                getString(R.string.ui_main_21eb350372), controlCenterSettings().enabled,
                value -> updateControlCenterDraft(controlCenterSettings().withEnabled(value)));
        View switchRow = settingsCard.getChildAt(0);
        View switchTexts = ((LinearLayout) switchRow).getChildAt(0);
        switchTexts.getLayoutParams().height = -2;
        addDivider(settingsCard);
        LinearLayout settingsRow = addPreference(settingsCard, getString(R.string.ui_control_page_appearance_title),
                getString(R.string.ui_main_c9f82b921f), view -> showControlCenterSettingsDialog());
        settingsRow.setPadding(0, dp(10), 0, 0);
        settingsRow.getChildAt(0).getLayoutParams().height = -2;
        controlCenterSummary = (android.widget.TextView) settingsRow.getTag();
        page.addView(settingsCard, controlCenterSectionParams());

        controlCenterPreviewTitle = sectionTitle(getString(R.string.ui_main_a0fb38c3ab));
        page.addView(controlCenterPreviewTitle);
        controlCenterGridPanel = controlCenterCard();
        controlOrientationBar = new LinearLayout(this);
        portraitCanvasButton = controlCenterButton(getString(R.string.cc_portrait_canvas), false,
                view -> controlCenterSettingsPage.selectLandscape(false, this));
        landscapeCanvasButton = controlCenterButton(getString(R.string.cc_landscape_canvas), false,
                view -> controlCenterSettingsPage.selectLandscape(true, this));
        addControlCenterAction(controlOrientationBar, portraitCanvasButton, false);
        addControlCenterAction(controlOrientationBar, landscapeCanvasButton, true);
        controlCenterGridPanel.addView(controlOrientationBar, matchWrap());
        LinearLayout modeBar = new LinearLayout(this);
        modeBar.setPadding(dp(4), dp(4), dp(4), dp(4));
        modeBar.setBackground(rounded(inputColor(), dp(14)));
        controlCenterRegularModeButton = controlCenterButton(getString(R.string.ui_control_page_regular_mode), false,
                view -> selectControlCenterMode(false));
        controlCenterCompactModeButton = controlCenterButton(getString(R.string.ui_control_page_compact_mode), false,
                view -> selectControlCenterMode(true));
        addControlCenterAction(modeBar, controlCenterRegularModeButton, false);
        addControlCenterAction(modeBar, controlCenterCompactModeButton, true);
        controlCenterGridPanel.addView(modeBar, matchWrap());
        controlCenterCanvasSummary = labelView("", 12f, false);
        controlCenterCanvasSummary.setTextColor(textSecondaryColor());
        controlCenterCanvasSummary.setPadding(0, dp(12), 0, dp(10));
        controlCenterGridPanel.addView(controlCenterCanvasSummary, matchWrap());
        controlCenterGridEditor = controlCenterSettingsPage.createGridEditor(this);
        controlCenterGridPanel.addView(new ControlCenterScaleViewport(this, controlCenterGridEditor,
                controlCenterGridEditor::scalePercent), matchWrap());
        landscapePreviewButton = addPageButton(controlCenterGridPanel, getString(R.string.cc_landscape_preview), true,
                () -> showControlCanvasPreview(false));
        mediaPreviewButton = addPageButton(controlCenterGridPanel, getString(R.string.cc_media_preview), true,
                () -> showControlCanvasPreview(true));
        android.widget.TextView gestureHint = labelView(getString(R.string.ui_main_21060eb7c7), 12f, false);
        gestureHint.setTextColor(textSecondaryColor());
        gestureHint.setPadding(0, dp(10), 0, dp(12));
        controlCenterGridPanel.addView(gestureHint, matchWrap());
        android.widget.Button wallpaperButton = controlCenterButton(getString(R.string.ui_main_f4bc0d1527), false, view -> {
            if (controlCenterWallpaperWorkspace == null) {
                controlCenterWallpaperWorkspace = new ControlCenterWallpaperWorkspace(this, controlCenterGridEditor);
            }
            controlCenterWallpaperWorkspace.open(isCompactControlCenter() ? getString(R.string.ui_main_2132740e22) : getString(R.string.ui_main_abb84a8cf5),
                    this::undoControlGridChange);
            controlCenterWallpaperWorkspace.setBackgroundStrength(controlCenterSettings().backgroundBlur);
        });
        MiuixControls.attachButton(controlCenterGridPanel, wallpaperButton, false, matchWrap());
        LinearLayout tools = new LinearLayout(this);
        android.widget.Button addItem = controlCenterButton(getString(R.string.editor_add), false,
                view -> showAddControlItemDialog());
        addItem.setContentDescription(getString(R.string.editor_add_description));
        addItem.setTooltipText(getString(R.string.editor_add_description));
        addControlCenterAction(tools, addItem, false);
        controlCenterUndoButton = controlCenterButton(getString(R.string.editor_undo), false,
                view -> undoControlGridChange());
        addControlCenterAction(tools, controlCenterUndoButton, true);
        controlCenterRedoButton = controlCenterButton(getString(R.string.editor_redo), false,
                view -> redoControlGridChange());
        addControlCenterAction(tools, controlCenterRedoButton, true);
        addControlCenterAction(tools, controlCenterButton(getString(R.string.ui_main_32019b6351), false,
                this::showControlCenterMoreMenu), true);
        controlCenterGridPanel.addView(tools, matchWrap());
        page.addView(controlCenterGridPanel, controlCenterSectionParams());

        LinearLayout reference = controlCenterCard();
        controlCenterActualPanel = reference;
        controlCenterReferenceToggle = labelView(getString(R.string.ui_main_714b4caceb), 16f, true);
        controlCenterReferenceToggle.setMinimumHeight(dp(48));
        controlCenterReferenceToggle.setGravity(android.view.Gravity.CENTER_VERTICAL);
        controlCenterReferenceToggle.setEnabled(false);
        controlCenterReferenceToggle.setOnClickListener(view -> {
            controlCenterReferenceExpanded = !controlCenterReferenceExpanded;
            updateControlCenterReferenceVisibility();
        });
        reference.addView(controlCenterReferenceToggle, matchWrap());
        android.widget.TextView referenceHint = labelView(getString(R.string.ui_main_8bf6bd9db8), 12f, false);
        referenceHint.setTextColor(textSecondaryColor());
        referenceHint.setPadding(0, dp(6), 0, dp(12));
        reference.addView(referenceHint, matchWrap());
        controlCenterActualPreview = new ControlCenterActualEditor(this);
        controlCenterActualPreview.setBackground(rounded(android.graphics.Color.rgb(15, 16, 18), dp(12)));
        controlCenterActualPreview.setVisibility(View.GONE);
        reference.addView(controlCenterActualPreview, matchWrap());
        controlCenterActualSummary = labelView(getString(R.string.ui_main_715c9f42d2), 12f, false);
        controlCenterActualSummary.setTextColor(textSecondaryColor());
        controlCenterActualSummary.setPadding(0, dp(8), 0, dp(12));
        reference.addView(controlCenterActualSummary, matchWrap());
        LinearLayout referenceActions = new LinearLayout(this);
        addControlCenterAction(referenceActions, controlCenterButton(getString(R.string.ui_main_cb961b6c41), false,
                view -> requestControlCenterPreview()), false);
        addControlCenterAction(referenceActions, controlCenterButton(getString(R.string.ui_main_3d28ab41be), false,
                view -> importActualControlCenterDraft()), true);
        reference.addView(referenceActions, matchWrap());
        page.addView(reference, controlCenterSectionParams());

        controlCenterPreview = null;
        controlCenterActivePreview = null;
        controlCenterAvailablePreview = null;
        controlCenterPublishHint = labelView("", 12f, false);
        controlCenterPublishHint.setTextColor(textSecondaryColor());
        controlCenterPublishHint.setPadding(dp(4), dp(6), dp(4), dp(10));
        page.addView(controlCenterPublishHint, matchWrap());
        controlCenterDraftHint = labelView("", 12f, false);
        controlCenterDraftHint.setTextColor(textSecondaryColor());
        page.addView(controlCenterDraftHint, matchWrap());
        controlCenterDraftRetryButton = controlCenterButton(getString(R.string.editor_draft_retry), false,
                view -> editorPage.retryDraft());
        MiuixControls.attachButton(page, controlCenterDraftRetryButton, false, controlCenterSectionParams());
        controlCenterPushButton = controlCenterButton(getString(R.string.ui_main_d22d87b4bd), true,
                view -> pushControlCenterDraft());
        controlCenterPushButton.setContentDescription(getString(R.string.ui_main_fa9d5ccdbf));
        MiuixControls.attachButton(page, controlCenterPushButton, true, controlCenterSectionParams());
        loadLatestControlCenterPreview();
    }

    private LinearLayout controlCenterCard() {
        LinearLayout result = card();
        result.setPadding(dp(16), dp(16), dp(16), dp(16));
        return result;
    }

    private LinearLayout.LayoutParams controlCenterSectionParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(10);
        params.bottomMargin = dp(4);
        return params;
    }

    private android.widget.Button controlCenterButton(String text, boolean primary,
            View.OnClickListener action) {
        android.widget.Button button = new MiuixControls.Command(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(14f);
        button.setMinHeight(0);
        button.setMinimumHeight(dp(48));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(8), dp(8), dp(8), dp(8));
        button.setMaxLines(2);
        button.setGravity(android.view.Gravity.CENTER);
        styleControlCenterButton(button, primary);
        button.setOnClickListener(action);
        return button;
    }

    private void styleControlCenterButton(android.widget.Button button, boolean primary) {
        if (button instanceof MiuixControls.Command command) command.primary(primary);
        button.setBackgroundTintList(null);
        int background = primary ? accentColor() : inputColor();
        int foreground = primary ? (isNightMode() ? android.graphics.Color.rgb(16, 30, 48)
                : android.graphics.Color.WHITE) : textPrimaryColor();
        android.graphics.drawable.GradientDrawable fill = rounded(background, dp(12));
        android.graphics.drawable.GradientDrawable mask = rounded(android.graphics.Color.WHITE, dp(12));
        button.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(android.graphics.Color.argb(40, 127, 127, 127)),
                fill, mask));
        button.setTextColor(foreground);
        button.setElevation(0f);
        button.setStateListAnimator(null);
    }

    private void addControlCenterAction(LinearLayout row, View action, boolean spaced) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1f);
        if (spaced) params.leftMargin = dp(8);
        if (action instanceof android.widget.Button button) {
            MiuixControls.attachButton(row, button, false, params);
        } else row.addView(action, params);
    }

    private void showControlCenterMoreMenu(View anchor) {
        String[] labels = {getString(R.string.ui_main_7f859d93c4), getString(R.string.ui_main_9806241d7d), getString(R.string.ui_main_f0b955a680), getString(R.string.editor_layout_presets)};
        int[] icons = {R.drawable.cc_preview_settings, android.R.drawable.ic_menu_delete,
                android.R.drawable.ic_menu_revert, android.R.drawable.ic_menu_save};
        showControlChoiceSheet(getString(R.string.ui_main_77836d3a99), labels, index ->
                ControlCenterIcons.load(this, icons[index], textPrimaryColor()), index -> {
            switch (index) {
                case 0: showControlCenterTilesDialog(); break;
                case 1: clearControlGridMode(); break;
                case 2: confirmResetControlCenter(); break;
                case 3: presetController().show(); break;
                default: break;
            }
        });
    }

    private void selectControlCenterMode(boolean compact) {
        if (configRestoring) return;
        if (controlCenterGridEditor != null) controlCenterGridEditor.finishEditing();
        controlCenterSettingsPage.selectCanvas(compact, this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public com.xtjm.fusionstatusbar.ControlCenterConfig controlCenterSettings() {
        if (controlCenterSettingsPage != null) return controlCenterSettingsPage.draft();
        return config == null ? ControlCenterConfig.defaults() : config.controlCenter;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateControlCenterDraft(com.xtjm.fusionstatusbar.ControlCenterConfig next) {
        if (next == null || this.config == null || controlCenterSettingsPage == null || configRestoring) {
            return;
        }
        controlCenterSettingsPage.edit(next);
        onPageDraftChanged();
    }

    private boolean hasPendingControlCenterDraft() {
        return controlCenterSettingsPage != null && controlCenterSettingsPage.isDirty();
    }

    private void pushControlCenterDraft() {
        if (controlCenterSaving || configRestoring) return;
        if (!hasPendingControlCenterDraft()) {
            if (editorPage.canRetryApplication()) {
                commitControlCenterDraft(config.controlCenter, "");
                return;
            }
            android.widget.Toast.makeText(this, getString(R.string.ui_main_abdc9f414f), Toast.LENGTH_SHORT).show();
            return;
        }
        com.xtjm.fusionstatusbar.ControlCenterConfig draft = controlCenterSettings();
        com.xtjm.fusionstatusbar.ControlCenterLayoutPlan plan = com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.decode(draft.layoutPlan);
        ControlCenterLayoutPlan landscape = ControlCenterLayoutPlan.decode(draft.landscapePlan);
        if (plan != null && (!plan.regular.validate().isEmpty() || !plan.compact.validate().isEmpty())
                || landscape != null && (!landscape.regular.validate().isEmpty() || !landscape.compact.validate().isEmpty())) {
            android.widget.Toast.makeText(this, getString(R.string.ui_main_2226343fe1), Toast.LENGTH_LONG).show();
        } else {
            if (plan != null) {
                plan = plan.forPublication(controlCenterSettingsPage.portraitCompact());
                draft = draft.withLayoutPlan(plan.encode());
                ModuleLog.i("FusionStatusBar", "control-center publish canvas="
                        + plan.runtimeLayout + " columns="
                        + plan.runtimeMode(false).columns + " items="
                        + plan.runtimeMode(false).items.size());
            }
            commitControlCenterDraft(draft, getString(R.string.ui_main_e5ace70d77));
        }
    }

    private void commitControlCenterDraft(com.xtjm.fusionstatusbar.ControlCenterConfig next, java.lang.String message) {
        ControlCenterConfig submittedDraft = controlCenterSettingsPage.draft();
        saveHandler.removeCallbacks(saveSettings);
        pendingSettingsSave = false;
        controlCenterSaving = true;
        controlCenterSaveFailed = false;
        FusionConfig submitted = config.withControlCenter(next);
        pendingControlCenterSubmission = submitted.controlCenter;
        pendingControlCenterDraft = submittedDraft;
        updateSettingsSummaries();
        configSession.write(submitted, result -> {
            pendingControlCenterSubmission = null;
            pendingControlCenterDraft = null;
            controlCenterSaving = false;
            configWriteInFlight = false;
            controlCenterSaveFailed = !result.success;
            if (result.success) {
                config = config.withControlCenter(result.config.controlCenter).withRevision(result.revision);
                controlCenterSavedRevision = result.revision;
                editorPage.published(result.revision);
                controlCenterSettingsPage.saved(submittedDraft, result.config.controlCenter);
                Toast.makeText(this, R.string.editor_saved_waiting, Toast.LENGTH_SHORT).show();
            } else {
                cancelPendingAppLanguage();
                cancelPendingSystemUiRestart();
                Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
            }
            persistEditorSession();
            updateSettingsSummaries();
            if (pendingSettingsSave) flushSettingsSave();
            continuePendingSystemUiRestart();
        });
    }

    ControlCenterEditorSession editorSession() {
        return controlCenterSettingsPage == null ? null : controlCenterSettingsPage.session();
    }

    private boolean isCompactControlCenter() {
        return controlCenterSettingsPage != null && controlCenterSettingsPage.compact();
    }

    boolean settingsLoaded() { return settingsLoaded; }
    boolean savingControlCenter() { return controlCenterSaving; }

    private void persistEditorSession() {
        if (editorPage != null) editorPage.persist();
    }

    private ConfigurationBackupController backupController() {
        if (backupController == null) backupController = new ConfigurationBackupController(this,
                new ConfigurationBackupController.Host() {
                    @Override public boolean hasDraft() { return hasPendingControlCenterDraft(); }
                    @Override public boolean beginRestore() {
                        if (!settingsLoaded || controlCenterSaving || configRestoring || configWriteInFlight
                                || pendingSettingsSave || restartingSystemUiButton != null) {
                            flushSettingsSave();
                            Toast.makeText(MainActivity.this, R.string.editor_backup_busy, Toast.LENGTH_SHORT).show();
                            return false;
                        }
                        configRestoring = true;
                        if (controlCenterGridEditor != null) controlCenterGridEditor.finishEditing();
                        if (settingsDialogs != null) settingsDialogs.close();
                        persistEditorSession();
                        setChildrenEnabled((android.view.ViewGroup) findViewById(android.R.id.content), false);
                        return true;
                    }

                    @Override public void finishRestore(FusionConfigStore.WriteResult result) {
                        configRestoring = false;
                        setChildrenEnabled((android.view.ViewGroup) findViewById(android.R.id.content), true);
                        if (result.success) {
                            config = result.config;
                            controlCenterSavedRevision = result.revision;
                            editorPage.replacePublished(config.controlCenter, result.revision);
                            controlCenterSettingsPage.replaceSession(editorPage.session());
                            controlCenterSaveFailed = false;
                            if (controlCenterSettingsPage.isDirty()) Toast.makeText(MainActivity.this,
                                    R.string.editor_backup_draft_kept, Toast.LENGTH_LONG).show();
                            preview.setPreviewConfig(config);
                            applyControls();
                        } else {
                            cancelPendingAppLanguage();
                            cancelPendingSystemUiRestart();
                            updateSettingsSummaries();
                        }
                        continuePendingSystemUiRestart();
                    }
                });
        return backupController;
    }

    private LayoutPresetController presetController() {
        if (presetController == null) presetController = new LayoutPresetController(this,
                new LayoutPresetController.Host() {
                    @Override public boolean canRename(String id, String name) {
                        try { config.scenes.presetChanged(id, name); return true; }
                        catch (IllegalArgumentException tooLarge) { return false; }
                    }
                    @Override public void presetChanged(String id, String name) {
                        try {
                            SceneConfig next = config.scenes.presetChanged(id, name);
                            if (next != config.scenes) update(config.withScenes(next));
                        } catch (IllegalArgumentException tooLarge) {
                            Toast.makeText(MainActivity.this, R.string.scene_too_large, Toast.LENGTH_LONG).show();
                        }
                    }
                    @Override public ControlCenterConfig draft() { return controlCenterSettingsPage.draft(); }
                    @Override public boolean compact() { return controlCenterSettingsPage.portraitCompact(); }
                    @Override public boolean canEdit() {
                        return settingsLoaded && controlCenterSettingsPage != null && !controlCenterSaving
                                && !configRestoring && !configWriteInFlight && !pendingSettingsSave;
                    }
                    @Override public void loadPreset(ControlCenterConfig next, boolean compact) {
                        if (!canEdit()) return;
                        if (controlCenterGridEditor != null) controlCenterGridEditor.finishEditing();
                        controlCenterSettingsPage.loadPreset(next, compact);
                        controlCenterSaveFailed = false;
                        renderEditorSession();
                    }
                }, (title, labels, selected) -> showControlChoiceSheet(title, labels, null, selected));
        return presetController;
    }

    private void requestControlCenterPreview() {
        if (this.config == null) {
            android.widget.Toast.makeText(this, getString(R.string.ui_main_a98663f918), Toast.LENGTH_SHORT).show();
            return;
        }
        saveHandler.removeCallbacks(controlCenterPreviewPoll);
        if (controlCenterActualPreview != null) controlCenterActualPreview.clearPreview();
        previewLoader.clear();
        previewLoader.request(this::onControlCenterPreviewRequested);
    }

    private void onControlCenterPreviewRequested(long request) {
        if (request <= 0) {
            android.widget.Toast.makeText(this, getString(R.string.ui_main_93ea900ab4), Toast.LENGTH_SHORT).show();
            return;
        }
        this.controlCenterPreviewRequest = request;
        this.controlCenterPreviewPolls = 0;
        this.lastControlCenterPreviewFailure = -1L;
        if (this.controlCenterActualPreview != null) {
            this.controlCenterActualPreview.clearPreview();
            previewLoader.clear();
            controlCenterReferenceExpanded = false;
            updateControlCenterReferenceVisibility();
        }
        if (this.controlCenterActualSummary != null) {
            this.controlCenterActualSummary.setText(getString(R.string.ui_main_2fda065bcd));
        }
        this.saveHandler.removeCallbacks(this.controlCenterPreviewPoll);
        this.saveHandler.post(this.controlCenterPreviewPoll);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pollControlCenterPreview() {
        loadLatestControlCenterPreview();
        int i = this.controlCenterPreviewPolls;
        this.controlCenterPreviewPolls = i + 1;
        if (i >= 120) {
            if (this.controlCenterActualSummary != null) {
                this.controlCenterActualSummary.setText(getString(R.string.ui_main_e3f14303ae));
                return;
            }
            return;
        }
        this.saveHandler.postDelayed(this.controlCenterPreviewPoll, 500L);
    }

    private boolean loadLatestControlCenterPreview() {
        if (config == null || controlCenterActualPreview == null) return false;
        int width = controlCenterActualPreview.getWidth();
        if (width <= 0) width = getResources().getDisplayMetrics().widthPixels;
        previewLoader.load(controlCenterPreviewRequest, width, new ControlCenterPreviewLoader.Listener() {
            @Override public void loaded(long generation, android.graphics.Bitmap bitmap, String layout) {
                if (isDestroyed() || isFinishing()) return;
                controlCenterPreviewRequest = generation;
                saveHandler.removeCallbacks(controlCenterPreviewPoll);
                controlCenterActualPreview.setPreview(bitmap, layout);
                controlCenterActualPanel.setVisibility(View.VISIBLE);
                updateControlCenterReferenceVisibility();
                controlCenterCapturedSpecs.clear();
                controlCenterCapturedSpecs.addAll(controlCenterActualPreview.capturedSpecs());
                controlCenterNativeCatalog.clear();
                for (String spec : previewLoader.nativeTileCatalog().split(",")) {
                    String normalized = ControlCenterConfig.canonicalSpec(
                            spec.trim().toLowerCase(java.util.Locale.ROOT));
                    if (!normalized.isEmpty() && !controlCenterNativeCatalog.contains(normalized))
                        controlCenterNativeCatalog.add(normalized);
                }
                refreshControlCenterPreview();
                controlCenterActualSummary.setText(R.string.editor_preview_ready);
            }
            @Override public void failed(long generation, Throwable error) {
                reportControlCenterPreviewFailure(generation, getString(R.string.editor_preview_failed), error);
            }
            @Override public void waiting(long generation) {
                if (controlCenterPreviewRequest != generation) {
                    controlCenterPreviewRequest = generation;
                    controlCenterPreviewPolls = 0;
                    saveHandler.removeCallbacks(controlCenterPreviewPoll);
                    if (resumed) saveHandler.postDelayed(controlCenterPreviewPoll, 500);
                }
            }
        });
        return false;
    }

    private void updateControlCenterReferenceVisibility() {
        boolean available = controlCenterActualPreview != null
                && controlCenterActualPreview.hasTileLayout();
        if (controlCenterReferenceToggle != null) {
            controlCenterReferenceToggle.setEnabled(available);
            controlCenterReferenceToggle.setText(available
                    ? getString(R.string.ui_main_fed31d5ca1) + (controlCenterReferenceExpanded ? "∧" : "∨")
                    : getString(R.string.ui_main_714b4caceb));
            controlCenterReferenceToggle.setContentDescription(available
                    ? (controlCenterReferenceExpanded ? getString(R.string.ui_main_14c6fc4c9c) : getString(R.string.ui_main_cc17a0eb41))
                    : getString(R.string.ui_main_de3798b027));
        }
        if (controlCenterActualPreview != null) {
            controlCenterActualPreview.setVisibility(available && controlCenterReferenceExpanded
                    ? View.VISIBLE : View.GONE);
        }
    }

    private void reportControlCenterPreviewFailure(long generation, java.lang.String message, java.lang.Throwable error) {
        if (this.controlCenterActualSummary != null) {
            this.controlCenterActualSummary.setText(message);
        }
        if (this.lastControlCenterPreviewFailure != generation) {
            this.lastControlCenterPreviewFailure = generation;
            ModuleLog.w("FusionStatusBar", "control-center preview load failed request=" + generation + " reason=" + message, error);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showControlCenterSettingsDialog() {
        if (controlCenterSettingsPage != null) controlCenterSettingsPage.showAppearanceDialog(this);
    }

    @Override public void showPageDialog(String title, ControlCenterSettingsPage.ContentBuilder builder) {
        showSettingsDialog(title, builder::build);
    }

    @Override public ControlCenterLayoutPlan currentGridPlan() { return currentControlGridPlan(); }

    @Override public ControlCenterLayoutPlan.Mode resolvedGridMode(boolean compact) {
        return currentControlGridPlan().resolve(compact, availableControlGridSpecs()).mode;
    }

    @Override public ControlCenterGridEditor createPageGridEditor(ControlCenterGridEditor.Listener listener) {
        return new ControlCenterGridEditor(this, listener);
    }

    @Override public void showFootprintEditor(ControlCenterLayoutPlan.Item item, int columns,
            java.util.function.Predicate<ControlCenterLayoutPlan.Item> apply) {
        ControlCenterFootprintEditor.show(this, item, columns, apply);
    }

    @Override public void showCornerEditor(ControlCenterLayoutPlan.Item item, int columns,
            java.util.function.Predicate<ControlCenterLayoutPlan.Item> apply) {
        ControlCenterCornerEditor.show(this, item, controlCenterGridEditor.getWidth(), columns, apply);
    }

    @Override public View addPageGroupEditor(LinearLayout content, String id) {
        ControlCenterGroupEditor editor = new ControlCenterGroupEditor(this,
                // The resolved canvas omits globally hidden members that still belong to the group.
                () -> currentControlGridPlan().mode(isCompactControlCenter()).items.stream()
                        .filter(item -> item.type == ControlCenterLayoutPlan.Type.GROUP && item.id.equals(id))
                        .findFirst().orElse(null), () -> {
                    java.util.List<String> available = availableControlGridSpecs();
                    ControlCenterLayoutPlan.Mode mode = currentControlGridPlan().mode(isCompactControlCenter());
                    available.removeIf(spec -> !ControlCenterGroupData.acceptsSpec(spec)
                            || mode.items.stream().anyMatch(item -> item.containsSpec(spec) && !item.canMoveIntoGroup()));
                    return available;
                }, group -> changeControlGroup(id, group), this::tileLabel,
                () -> {
                    controlCenterSettingsPage.applyGridAction(id,
                            ControlCenterGridEditor.EditAction.UNPAIR, this);
                    if (findControlGridItem(id) == null) content.removeAllViews();
                }, textPrimaryColor(), (specs, selectedIndex) ->
                        showControlTileChoiceSheet(getString(R.string.ui_control_group_add_member), specs, selectedIndex));
        controlCenterGroupEditor = new java.lang.ref.WeakReference<>(editor);
        editor.setAppTilesLoading(controlCenterAppTilesLoading);
        content.addView(editor, matchWrap());
        return editor;
    }

    @Override public void refreshPageGroupEditor(View editor) {
        if (editor instanceof ControlCenterGroupEditor group) group.refresh();
    }

    @Override public ControlCenterCardStylePicker addPageCardStylePicker(LinearLayout content,
            ControlCenterLayoutPlan.Item selected,
            java.util.function.UnaryOperator<ControlCenterLayoutPlan.Item> update) {
        ControlCenterCardStylePicker picker = new ControlCenterCardStylePicker(this, selected,
                textPrimaryColor(), surfaceColor(), update);
        if (selected.footprint != 0) {
            picker.addGroupCorners(controlCenterSettings(), controlCenterGridEditor.getWidth(),
                    currentGridPlan().mode(isCompactControlCenter()).columns);
        }
        content.addView(picker, matchWrap());
        return picker;
    }

    @Override public android.widget.Button addPageButton(LinearLayout content, String title,
            boolean enabled, Runnable action) {
        android.widget.Button button = controlCenterButton(title, false, view -> action.run());
        button.setEnabled(enabled);
        MiuixControls.attachButton(content, button, false, matchWrap());
        return button;
    }

    @Override public void showPairCreation() { showAddControlPairDialog(); }

    @Override public void editTileAction(String id, String spec, boolean duplicate) {
        ControlCenterLayoutPlan.Item source = id == null ? null : findControlGridItem(id);
        if (id != null && (source == null || source.locked || !source.containsSpec(spec))) {
            rejectPageEdit(getString(R.string.ui_control_page_locked_error));
            return;
        }
        boolean compact = isCompactControlCenter();
        boolean landscape = controlCenterSettingsPage.landscape();
        boolean create = source == null || duplicate;
        String target = create ? ShortcutTileConfig.newId() : spec;
        var initial = source == null ? ShortcutTileConfig.Binding.empty()
                : ShortcutTileConfig.read(controlCenterSettings().shortcutActions)
                        .getOrDefault(spec, ShortcutTileConfig.Binding.empty());
        ShortcutTileEditor.edit(this, ShortcutTileConfig.isCustom(target), initial, binding -> {
            ControlCenterLayoutPlan.Item current = id == null ? null : findControlGridItem(id);
            if (compact != isCompactControlCenter() || landscape != controlCenterSettingsPage.landscape()
                    || id != null && (current == null || current.locked || !current.containsSpec(spec))) {
                rejectPageEdit(getString(R.string.shortcut_tile_unavailable));
                return false;
            }
            ControlCenterConfig settings = controlCenterSettings();
            String encoded = ShortcutTileConfig.put(settings.shortcutActions, target, binding);
            if (encoded == null) {
                rejectPageEdit(getString(R.string.shortcut_tile_size_error));
                return false;
            }
            ControlCenterConfig next = settings.withShortcutActions(encoded);
            if (create) {
                ControlCenterLayoutPlan plan = currentControlGridPlan();
                ControlCenterLayoutPlan.Item item = ControlCenterLayoutPlan.Item.tile(target, -1, -1,
                        source == null ? 2 : source.width, source == null ? 1 : source.height);
                if (source != null) item = item.withShape(source.shape, source.cornerRadius);
                plan = plan.withItem(compact, item);
                if (!plan.mode(compact).validate().isEmpty()
                        || plan.resolve(compact, null).items.size() != plan.mode(compact).items.size()) {
                    rejectPageEdit(getString(R.string.ui_control_page_space_error));
                    return false;
                }
                next = controlCenterSettingsPage.withCanvasPlan(next, plan.encode());
            }
            updateControlCenterDraft(next);
            return true;
        });
    }
    @Override public boolean suppressPageSelection() { return suppressEditorSelection; }
    @Override public void persistPageSelection() { persistEditorSession(); }

    @Override public void onPageDraftChanged() {
        controlCenterSaveFailed = false;
        persistEditorSession();
        updateSettingsSummaries();
    }

    @Override public void rejectPageEdit(String reason) {
        Toast.makeText(this, reason, Toast.LENGTH_SHORT).show();
    }

    @Override public void addPageSectionLabel(LinearLayout content, String title) {
        addSectionLabel(content, title);
    }

    @Override public void addPageHint(LinearLayout content, String text) { addHint(content, text); }

    @Override public android.widget.Switch addPageToggle(LinearLayout content, String title,
            String summary, boolean checked, java.util.function.Consumer<Boolean> update) {
        return addSwitch(content, title, summary, checked, update::accept);
    }

    @Override public View addPageSlider(LinearLayout content, String title, String summary,
            int minimum, int maximum, int value, String suffix,
            java.util.function.IntConsumer update) {
        return addSlider(content, title, summary, minimum, maximum, value, suffix, update::accept);
    }

    @Override public View addPageChoice(LinearLayout content, String title, String[] options,
            int selected, java.util.function.IntConsumer update) {
        SettingsChoiceSelector selector = new SettingsChoiceSelector(this, title, options, selected,
                inputColor(), textPrimaryColor(), textSecondaryColor(), accentColor(), update::accept);
        content.addView(selector, matchWrap());
        return selector;
    }

    @Override public View addPageBlurSlider(LinearLayout content, String title, int value,
            java.util.function.IntConsumer update) {
        return addBlurSlider(content, title, value, update::accept);
    }

    @Override public void setPageSliderEnabled(View row, boolean enabled) {
        if (row instanceof LinearLayout linear) setControlCenterSliderEnabled(linear, enabled);
    }

    @Override public void setPageSliderProgress(View row, int progress) {
        if (row.getTag() instanceof android.widget.SeekBar bar) bar.setProgress(progress);
    }

    private void confirmResetControlCenter() {
        utilitySheets().confirm(getString(R.string.ui_main_f0b955a680), getString(R.string.ui_main_fa89314af4),
                getString(R.string.backup_restore), () -> { restoreControlCenter(false); return true; });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmResetControlCenter$10(android.content.DialogInterface dialog, int which) {
        restoreControlCenter(false);
    }

    private void restoreControlCenter(boolean resetSystemTiles) {
        if (this.controlCenterActualPreview != null) {
            this.controlCenterActualPreview.clearPreview();
            previewLoader.clear();
        }
        this.controlCenterCapturedSpecs.clear();
        this.controlCenterNativeCatalog.clear();
        previewLoader.clearRemote();
        com.xtjm.fusionstatusbar.ControlCenterConfig cleared = controlCenterSettings().clearCustomization();
        updateControlCenterDraft(cleared);
        commitControlCenterDraft(cleared, getString(R.string.ui_main_4e6ae50756));
        if (this.controlCenterActualSummary != null) {
            this.controlCenterActualSummary.setText(getString(R.string.ui_main_676c2ba1b3));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showControlCenterTilesDialog() {
        if (controlCenterAppTilesLoading) {
            controlCenterAppTilesReady = this::showControlCenterTilesDialog;
            Toast.makeText(this, getString(R.string.ui_main_04a189e0d0), Toast.LENGTH_SHORT).show();
            return;
        }
        java.util.ArrayList<String> specs = knownControlGridSpecs();
        specs.sort(java.util.Comparator.comparingInt(spec -> spec.startsWith("custom(") ? 1 : 0));
        showSettingsDialog(getString(R.string.ui_main_7f859d93c4), content -> {
            addHint(content, getString(R.string.ui_main_5d75da382f));
            String section = "";
            for (String spec : specs) {
                String nextSection = spec.startsWith("custom(") ? getString(R.string.ui_main_03038853a8) : getString(R.string.ui_main_7dceb1f7f9);
                if (!section.equals(nextSection)) { addSectionLabel(content, nextSection); section = nextSection; }
                String title = tileLabel(spec);
                String hint = spec.startsWith("custom(") && ControlCenterAppTiles.find(controlCenterAppTiles, spec) == null
                        ? getString(R.string.ui_main_9d5e6a41e6) : getString(R.string.ui_main_69b1b1b09f);
                android.widget.Switch toggle = addSwitch(content, title, hint,
                        !controlCenterSettings().isHidden(spec), enabled ->
                                updateControlCenterDraft(updateHiddenTile(controlCenterSettings(), spec, !enabled)));
                toggle.setContentDescription(getString(R.string.ui_main_c513c6b4d7) + title);
                LinearLayout row = (LinearLayout) toggle.getParent();
                row.setPadding(0, dp(8), 0, dp(8));
                LinearLayout texts = (LinearLayout) row.getChildAt(0);
                texts.getLayoutParams().height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
                android.widget.TextView label = (android.widget.TextView) texts.getChildAt(0);
                label.setMaxLines(2);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                label.setCompoundDrawablePadding(dp(10));
                label.setCompoundDrawablesRelative(addControlItemIcon(spec), null, null, null);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public com.xtjm.fusionstatusbar.ControlCenterConfig updateHiddenTile(com.xtjm.fusionstatusbar.ControlCenterConfig settings, java.lang.String spec, boolean hidden) {
        spec = ControlCenterConfig.canonicalSpec(spec);
        java.util.LinkedHashSet<java.lang.String> values = new java.util.LinkedHashSet<>();
        if (!settings.hidden.isEmpty()) {
            values.addAll(java.util.Arrays.asList(settings.hidden.split(",")));
        }
        if (hidden) {
            values.add(spec);
        } else {
            values.remove(spec);
        }
        return settings.withHidden(java.lang.String.join(",", values));
    }

    private void setControlCenterAppTilesLoading(boolean loading) {
        controlCenterAppTilesLoading = loading;
        ControlCenterGroupEditor editor = controlCenterGroupEditor.get();
        if (editor != null) editor.setAppTilesLoading(loading);
    }

    private void refreshControlCenterAppTiles() {
        if (controlCenterAppTilesLoading) return;
        setControlCenterAppTilesLoading(true);
        android.content.Context app = getApplicationContext();
        new Thread(() -> {
            java.util.List<ControlCenterAppTiles.Entry> tiles;
            try { tiles = ControlCenterAppTiles.query(app, true); }
            catch (RuntimeException error) {
                ModuleLog.w("FusionStatusBar", "Application tile discovery failed", error);
                tiles = java.util.Collections.emptyList();
            }
            java.util.List<ControlCenterAppTiles.Entry> result = tiles;
            saveHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                controlCenterAppTiles = result;
                setControlCenterAppTilesLoading(false);
                refreshControlCenterGridEditor();
                Runnable ready = controlCenterAppTilesReady;
                controlCenterAppTilesReady = null;
                if (ready != null) ready.run();
            });
        }, "fusion-app-tiles").start();
    }

    private LinearLayout addBlurSlider(LinearLayout content, String title, int value, IntegerUpdate update) {
        LinearLayout row = (LinearLayout) addSlider(content, title, "", 0, 100, value, "%", update);
        row.getChildAt(1).setVisibility(View.GONE);
        LinearLayout endpoints = new LinearLayout(this);
        android.widget.TextView transparent = labelView(getString(R.string.ui_control_surface_clear), 12f, false);
        android.widget.TextView blurred = labelView(getString(R.string.ui_main_8d7f1e739e), 12f, false);
        transparent.setTextColor(textSecondaryColor()); blurred.setTextColor(textSecondaryColor());
        blurred.setGravity(android.view.Gravity.END);
        endpoints.addView(transparent, new LinearLayout.LayoutParams(0, -2, 1));
        endpoints.addView(blurred, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(endpoints, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private void setControlCenterSliderEnabled(LinearLayout row, boolean enabled) {
        row.setAlpha(enabled ? 1f : 0.45f);
        if (row.getChildAt(2) instanceof android.widget.SeekBar seek) seek.setEnabled(enabled);
    }

    private ControlCenterCapturedStyle controlTileStyle(String spec) {
        if (ShortcutTileConfig.isCustom(spec)) {
            var shortcut = ShortcutTileConfig.read(controlCenterSettings().shortcutActions).get(spec);
            if (shortcut != null) return new ControlCenterCapturedStyle(shortcut);
        }
        ControlCenterCapturedStyle captured = controlCenterActualPreview == null ? null : controlCenterActualPreview.capturedStyle(spec);
        ControlCenterAppTiles.Entry entry = ControlCenterAppTiles.find(controlCenterAppTiles, spec);
        if (captured != null) return entry == null ? captured : captured.withFallbackIcon(entry.icon);
        return entry == null ? null : new ControlCenterCapturedStyle(ControlCenterLayoutPlan.Shape.CIRCLE, 0,
                -1, entry.label, getString(R.string.ui_main_58c6737aa3), -1, entry.icon);
    }

    private java.util.ArrayList<java.lang.String> knownControlGridSpecs() {
        java.util.LinkedHashSet<java.lang.String> specs = new java.util.LinkedHashSet<>(editableControlCenterOrder());
        for (String spec : CONTROL_TILE_SPECS) specs.add(ControlCenterConfig.canonicalSpec(
                spec.toLowerCase(java.util.Locale.ROOT)));
        for (String spec : this.controlCenterCapturedSpecs) specs.add(ControlCenterConfig.canonicalSpec(
                spec.toLowerCase(java.util.Locale.ROOT)));
        specs.addAll(this.controlCenterNativeCatalog);
        if (this.controlCenterActualPreview != null) {
            for (String spec : this.controlCenterActualPreview.capturedSpecs())
                specs.add(ControlCenterConfig.canonicalSpec(spec.toLowerCase(java.util.Locale.ROOT)));
            specs.addAll(this.controlCenterActualPreview.capturedComponents());
        }
        for (ControlCenterAppTiles.Entry tile : controlCenterAppTiles) {
            if (specs.stream().noneMatch(spec -> ControlCenterAppTiles.find(java.util.Collections.singletonList(tile), spec) != null)) specs.add(tile.key);
        }
        ControlCenterConfig settings = controlCenterSettings();
        specs.addAll(settings.orderedSpecs());
        specs.addAll(java.util.Arrays.asList(settings.hidden.split(",")));
        specs.add(ControlCenterComponentSpec.FIVE_G);
        ControlCenterLayoutPlan stored = ControlCenterLayoutPlan.decode(settings.planFor(controlCenterSettingsPage.landscape()));
        if (stored != null) {
            for (ControlCenterLayoutPlan.Mode mode : new ControlCenterLayoutPlan.Mode[] {stored.regular, stored.compact}) {
                for (ControlCenterLayoutPlan.Item item : mode.items) specs.addAll(item.specs());
            }
        }
        java.util.LinkedHashSet<String> canonical = new java.util.LinkedHashSet<>();
        for (String spec : specs) {
            String key = ControlCenterConfig.canonicalSpec(spec);
            if (!key.isEmpty() && (!ControlCenterComponentSpec.isSpecial(key)
                    || ControlCenterComponentSpec.FIVE_G.equals(key))) canonical.add(key);
        }
        return new java.util.ArrayList<>(canonical);
    }

    private java.util.ArrayList<java.lang.String> availableControlGridSpecs() {
        ControlCenterConfig settings = controlCenterSettings();
        java.util.ArrayList<String> specs = knownControlGridSpecs();
        specs.removeIf(settings::isHidden);
        for (String spec : new String[] {
                ControlCenterComponentSpec.MEDIA,
                ControlCenterComponentSpec.BRIGHTNESS,
                ControlCenterComponentSpec.VOLUME,
                ControlCenterComponentSpec.DEVICE_CENTER,
                ControlCenterComponentSpec.DEVICE_CONTROLS,
                ControlCenterComponentSpec.FIVE_G,
                ControlCenterComponentSpec.QS_CARD}) {
            if (!settings.isHidden(spec) && !specs.contains(spec)) specs.add(spec);
        }
        return new java.util.ArrayList<>(specs);
    }

    private void addTileToBlankGrid(java.lang.String spec) {
        com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item item;
        if (spec == null || spec.isEmpty()) {
            return;
        }
        controlCenterSettings();
        com.xtjm.fusionstatusbar.ControlCenterLayoutPlan plan = currentControlGridPlan();
        com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode mode = plan.mode(this.isCompactControlCenter());
        for (com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item item2 : mode.items) {
            if (item2.containsSpec(spec)) {
                return;
            }
        }
        if (com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(spec)) {
            item = com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item.component(spec, -1, -1, java.lang.Math.min(mode.columns, com.xtjm.fusionstatusbar.ControlCenterComponentSpec.defaultSpan(spec)), com.xtjm.fusionstatusbar.ControlCenterComponentSpec.defaultRows(spec));
            item = item.withShape(com.xtjm.fusionstatusbar.ControlCenterComponentSpec
                    .defaultShape(spec), 0);
        } else {
            item = com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item.tile(spec, -1, -1, 1, 1);
        }
        applyControlGridPlan(plan.withItem(this.isCompactControlCenter(), item));
    }

    private com.xtjm.fusionstatusbar.ControlCenterLayoutPlan currentControlGridPlan() {
        return com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.fromConfig(
                controlCenterSettings(), availableControlGridSpecs(), controlCenterSettingsPage.landscape());
    }

    private void refreshControlCenterGridEditor() {
        if (this.controlCenterGridEditor == null) {
            return;
        }
        if (this.controlCenterRegularModeButton != null) {
            styleControlCenterButton(this.controlCenterRegularModeButton, !this.isCompactControlCenter());
            this.controlCenterRegularModeButton.setSelected(!this.isCompactControlCenter());
        }
        if (this.controlCenterCompactModeButton != null) {
            styleControlCenterButton(this.controlCenterCompactModeButton, this.isCompactControlCenter());
            this.controlCenterCompactModeButton.setSelected(this.isCompactControlCenter());
        }
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings();
        boolean landscape = controlCenterSettingsPage.landscape();
        controlOrientationBar.setVisibility(settings.landscapePlan.isEmpty() ? View.GONE : View.VISIBLE);
        styleControlCenterButton(portraitCanvasButton, !landscape);
        styleControlCenterButton(landscapeCanvasButton, landscape);
        portraitCanvasButton.setSelected(!landscape);
        landscapeCanvasButton.setSelected(landscape);
        this.controlCenterGridEditor.setSnapGuides(settings.snapGuides);
        this.controlCenterGridEditor.setGeometry(settings.spacing, settings.cornerRadius);
        this.controlCenterGridEditor.setMaterialStrength(settings.cardBlur, settings.tileBlur);
        this.controlCenterGridEditor.setRefractionPercent(settings.refractionPercent());
        this.controlCenterGridEditor.setSurface(settings.surface);
        this.controlCenterGridEditor.setGlassOptions(settings);
        this.controlCenterGridEditor.setGlobalBorder(settings.borderEnabled, settings.borderWidthDp);
        if (controlCenterWallpaperWorkspace != null) controlCenterWallpaperWorkspace.setBackgroundStrength(settings.backgroundBlur);
        com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Resolved resolved = currentControlGridPlan().resolve(this.isCompactControlCenter(), availableControlGridSpecs());
        this.controlCenterGridEditor.setLandscapePanels(landscape ? settings : null, resolved.mode, isCompactControlCenter());
        MiuixControls.buttonVisibility(landscapePreviewButton, landscape ? View.VISIBLE : View.GONE);
        MiuixControls.buttonVisibility(mediaPreviewButton, settings.collapseMedia && resolved.items.stream()
                .anyMatch(item -> !item.hidden && ControlCenterComponentSpec.MEDIA.equals(item.firstSpec))
                ? View.VISIBLE : View.GONE);
        String selection = controlCenterSettingsPage.selection();
        this.controlCenterGridEditor.setCells(resolved.mode.columns, controlGridCells(settings, resolved.mode));
        this.controlCenterGridEditor.restoreSelection(selection);
    }

    private void showControlCanvasPreview(boolean folded) {
        ControlCenterConfig settings = controlCenterSettings();
        ControlCenterLayoutPlan.Mode mode = currentControlGridPlan().resolveVisible(
                isCompactControlCenter(), availableControlGridSpecs()).mode;
        showPageDialog(getString(folded ? R.string.cc_media_preview : R.string.cc_landscape_preview), content -> {
            boolean landscape = controlCenterSettingsPage.landscape();
            if (landscape) {
                for (boolean right : new boolean[]{false, true}) {
                    addPageSectionLabel(content, getString(right ? R.string.cc_side_right : R.string.cc_side_left));
                    var panel = ControlCenterLandscapeLayout.forPanel(settings, mode, right,
                            java.util.Collections.emptySet(), java.util.Collections.emptyMap(), isCompactControlCenter());
                    new CanvasPreview(panel, landscape).addTo(content, folded);
                }
            } else new CanvasPreview(mode, landscape).addTo(content, folded);
        });
    }

    private final class CanvasPreview implements ControlCenterGridEditor.Listener {
        private final ControlCenterLayoutPlan.Mode source;
        private final boolean landscape;
        private final boolean compact = isCompactControlCenter();
        private final ControlCenterGridEditor editor = new ControlCenterGridEditor(MainActivity.this, this);
        private ControlCenterLayoutPlan.Mode shown;
        private android.widget.Button reset;

        CanvasPreview(ControlCenterLayoutPlan.Mode source, boolean landscape) {
            this.source = source;
            this.landscape = landscape;
        }

        void addTo(LinearLayout content, boolean folded) {
            ControlCenterConfig settings = controlCenterSettings();
            boolean editable = folded && ControlCenterFoldedLayout.containsMedia(source);
            editor.setEnabled(editable);
            editor.setGeometry(settings.spacing, settings.cornerRadius);
            editor.setMaterialStrength(settings.cardBlur, settings.tileBlur);
            editor.setRefractionPercent(settings.refractionPercent());
            editor.setSurface(settings.surface);
            editor.setGlassOptions(settings);
            editor.setGlobalBorder(settings.borderEnabled, settings.borderWidthDp);
            if (editable) {
                editor.setMoveOnly();
                editor.setSnapGuides(settings.snapGuides);
                addPageHint(content, getString(source.items.size() == 1
                        ? R.string.cc_media_empty : R.string.cc_media_edit_hint));
            }
            if (!editable || source.items.size() > 1) {
                content.addView(new ControlCenterScaleViewport(MainActivity.this, editor, editor::scalePercent), matchWrap());
            }
            if (editable) {
                reset = addPageButton(content, getString(R.string.cc_media_auto), true, () -> {
                    editor.finishEditing();
                    updateControlCenterDraft(ControlCenterFoldedLayout.reset(controlCenterSettings(), landscape, compact));
                    refresh();
                });
            }
            refresh();
        }

        private void refresh() {
            ControlCenterConfig settings = controlCenterSettings();
            shown = editor.isEnabled()
                    ? ControlCenterFoldedLayout.resolve(source, settings, landscape, compact) : source;
            editor.setCells(shown.columns, controlGridCells(settings, shown));
            if (reset != null) {
                var positions = ControlCenterFoldedLayout.customPositions(settings, landscape, compact, source.columns);
                MiuixControls.buttonVisibility(reset, positions == null ? View.GONE : View.VISIBLE);
            }
        }

        @Override public void onItemClicked(String id) { }

        @Override public void onItemMoved(String id, int x, int y) {
            var next = ControlCenterFoldedLayout.move(shown, id, x, y);
            if (next == null) {
                rejectPageEdit(getString(R.string.ui_control_page_placement_error));
                return;
            }
            updateControlCenterDraft(ControlCenterFoldedLayout.save(controlCenterSettings(), landscape, compact, next));
            refresh();
        }
    }

    private java.util.ArrayList<ControlCenterGridEditor.Cell> controlGridCells(
            ControlCenterConfig settings, ControlCenterLayoutPlan.Mode resolved) {
        java.util.ArrayList<com.xtjm.fusionstatusbar.ControlCenterGridEditor.Cell> cells = new java.util.ArrayList<>();
        for (com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item item : resolved.items) {
        if (item.type == ControlCenterLayoutPlan.Type.GROUP) {
            java.util.Map<String, ControlCenterCapturedStyle> styles = new java.util.HashMap<>();
            java.util.Map<String, String> labels = new java.util.HashMap<>();
            for (String spec : item.specs()) {
                labels.put(spec, tileLabel(spec));
                styles.put(spec, controlTileStyle(spec));
            }
            cells.add(new ControlCenterGridEditor.Cell(item.id, "", "", getString(R.string.ui_control_page_group_card), null, item.x, item.y,
                    item.width, item.height, false, null, null, item.shape, item.cornerRadius,
                    item.locked, item.hidden, item.zIndex, settings.tileScale).withGroup(item, styles, labels));
            continue;
        }
        java.lang.String first = com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(item.firstSpec)
                ? com.xtjm.fusionstatusbar.ControlCenterComponentSpec.label(this, item.firstSpec)
                : tileLabel(item.firstSpec);
        java.lang.String second = item.type == com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Type.PAIR ? tileLabel(item.secondSpec) : null;
        // Captures remain in the reference panel; editable cards must re-render their shape.
        cells.add(new com.xtjm.fusionstatusbar.ControlCenterGridEditor.Cell(item.id,
                item.firstSpec, item.secondSpec, first, second,
                item.x, item.y, item.width, item.height,
                item.direction == com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Direction.HORIZONTAL,
                null, null, item.shape, item.cornerRadius,
                item.locked, item.hidden, item.zIndex, settings.tileScale).withCapturedStyles(
                        controlTileStyle(item.firstSpec), controlTileStyle(item.secondSpec)));
        }
        cells.sort(java.util.Comparator.comparingInt(
                (com.xtjm.fusionstatusbar.ControlCenterGridEditor.Cell cell) -> cell.zIndex));
        return cells;
    }

    private void syncGridFromActualLayout() {
        if (this.controlCenterActualPreview == null || !this.controlCenterActualPreview.hasTileLayout()) {
            return;
        }
        java.util.ArrayList<java.lang.String> captured = new java.util.ArrayList<>(this.controlCenterActualPreview.capturedSpecs());
        if (captured.isEmpty()) {
            return;
        }
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings();
        com.xtjm.fusionstatusbar.ControlCenterLayoutPlan plan = com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.fromConfig(
                settings, captured, controlCenterSettingsPage.landscape());
        updateControlCenterDraft(controlCenterSettingsPage.withCanvasPlan(settings, plan.encode()));
    }

    private void importActualControlCenterDraft() {
        if (this.controlCenterActualPreview == null
                || !this.controlCenterActualPreview.hasTileLayout()) {
            Toast.makeText(this, getString(R.string.ui_main_c0b7548660), Toast.LENGTH_SHORT).show();
            return;
        }
        java.util.ArrayList<String> captured = new java.util.ArrayList<>(
                this.controlCenterActualPreview.capturedSpecs());
        captured.addAll(this.controlCenterActualPreview.capturedComponents());
        if (captured.isEmpty() && this.controlCenterActualPreview.capturedLayout().editableMode == null) {
            Toast.makeText(this, getString(R.string.ui_main_a773c162e2), Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            ControlCenterCaptureImport imported = ControlCenterCaptureImport.from(
                    controlCenterActualPreview.capturedLayout(), currentControlGridPlan().mode(isCompactControlCenter()).columns,
                    getResources().getDisplayMetrics().density);
            applyControlGridPlan(currentControlGridPlan().withMode(isCompactControlCenter(), imported.mode), imported.spacingDp);
            ModuleLog.i("FusionStatusBar", "control-center imported geometry columns=" + imported.mode.columns
                    + " spacingDp=" + imported.spacingDp + " items=" + imported.mode.items.size());
        } catch (IllegalArgumentException error) {
            ModuleLog.w("FusionStatusBar", "Native layout import rejected", error);
            Toast.makeText(this, getString(R.string.ui_main_be36c07ac8), Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, getString(R.string.ui_main_4650ff1bf5), Toast.LENGTH_SHORT).show();
    }

    private void applyControlGridPlan(com.xtjm.fusionstatusbar.ControlCenterLayoutPlan next) {
        applyControlGridPlan(next, null);
    }

    private void applyControlGridPlan(ControlCenterLayoutPlan next, Integer spacing) {
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings();
        java.lang.String encoded = next.encode();
        if (encoded.equals(settings.planFor(controlCenterSettingsPage.landscape()))
                && (spacing == null || spacing == settings.spacing)) {
            return;
        }
        updateControlCenterDraft(controlCenterSettingsPage.withCanvasPlan(
                spacing == null ? settings : settings.withSpacing(spacing), encoded));
    }

    private void undoControlGridChange() {
        if (configRestoring) return;
        if (!controlCenterSettingsPage.undoCanvas(this))
            Toast.makeText(this, R.string.editor_nothing_to_undo, Toast.LENGTH_SHORT).show();
    }

    private void redoControlGridChange() {
        if (configRestoring) return;
        if (!controlCenterSettingsPage.redoCanvas(this))
            Toast.makeText(this, R.string.editor_nothing_to_redo, Toast.LENGTH_SHORT).show();
    }

    private void renderEditorSession() {
        persistEditorSession();
        updateSettingsSummaries();
    }

    private void clearControlGridMode() {
        if (!controlCenterSettingsPage.clearCanvas(this)) {
            Toast.makeText(this, getString(R.string.ui_main_36b147975c), Toast.LENGTH_SHORT).show();
        }
    }

    private com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item findControlGridItem(java.lang.String id) {
        com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Resolved resolved = currentControlGridPlan().resolve(this.isCompactControlCenter(), availableControlGridSpecs());
        for (com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item item : resolved.items) {
            if (item.id.equals(id)) {
                return item;
            }
        }
        return null;
    }

    private void changeControlGridItem(java.lang.String id, java.util.function.UnaryOperator<com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item> change) {
        changeControlGridItem(id, change, false);
    }

    private void changeControlGridItem(java.lang.String id,
            java.util.function.UnaryOperator<com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item> change,
            boolean allowLocked) {
        controlCenterSettingsPage.editGridItem(id, change, allowLocked, this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item lambda$moveControlGridItem$12(int x, int y, com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item item) {
        return item.withPosition(java.lang.Math.max(0, java.lang.Math.min(x, currentControlGridPlan().mode(this.isCompactControlCenter()).columns - item.width)), java.lang.Math.max(0, java.lang.Math.min(y, 128 - item.height)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveControlGridItem(java.lang.String id, final int x, final int y) {
        changeControlGridItem(id, new java.util.function.UnaryOperator() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda28
            @Override // java.util.function.Function
            public final java.lang.Object apply(java.lang.Object obj) {
                return MainActivity.this.lambda$moveControlGridItem$12(x, y, (com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item) obj);
            }
        });
    }

    /** A completed gesture is one validated, undoable draft transaction, never a save. */
    private void commitControlGridGesture(String id, int x, int y, int width, int height) {
        controlCenterSettingsPage.commitGridGesture(id, x, y, width, height, this);
    }

    private void applyControlGridOverlayAction(String id, ControlCenterGridEditor.EditAction action) {
        controlCenterSettingsPage.applyGridAction(id, action, this);
    }

    private void applyValidatedControlGridEdit(ControlCenterLayoutPlan next) {
        if (!next.mode(isCompactControlCenter()).validate().isEmpty()) {
            Toast.makeText(this, getString(R.string.ui_control_page_space_error), Toast.LENGTH_SHORT).show();
            return;
        }
        applyControlGridPlan(next);
    }

    private void resizeControlGridItem(java.lang.String id, final int width, final int height) {
        changeControlGridItem(id, new java.util.function.UnaryOperator() {
            @Override
            public java.lang.Object apply(java.lang.Object value) {
                com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item item =
                        (com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item) value;
                int columns = currentControlGridPlan().mode(isCompactControlCenter()).columns;
                int nextWidth = Math.max(1, Math.min(width, columns - item.x));
                int nextHeight = Math.max(1, Math.min(
                        com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.MAX_HEIGHT, height));
                if (item.type == com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Type.PAIR) {
                    if (item.direction
                            == com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Direction.HORIZONTAL) {
                        nextWidth = Math.max(2, nextWidth);
                    } else {
                        nextHeight = Math.max(2, nextHeight);
                    }
                }
                return item.withSize(nextWidth, nextHeight);
            }
        });
    }

    private void changeControlGroup(String id, ControlCenterGroupData data) {
        ControlCenterLayoutPlan.Item current = findControlGridItem(id);
        if (current == null || current.locked || current.type != ControlCenterLayoutPlan.Type.GROUP) return;
        ControlCenterLayoutPlan plan = currentControlGridPlan();
        for (String spec : current.withGroup(data).specs()) {
            for (ControlCenterLayoutPlan.Item other : plan.mode(isCompactControlCenter()).items) {
                if (!other.id.equals(id) && other.containsSpec(spec) && !other.canMoveIntoGroup()) return;
            }
        }
        applyValidatedControlGridEdit(plan.withItem(isCompactControlCenter(), current.withGroup(data)));
    }

    private void showAddControlPairDialog() {
        java.util.ArrayList<String> specs = availableControlGridSpecs();
        specs.removeIf(ControlCenterComponentSpec::isSpecial);
        if (specs.size() < 2) {
            Toast.makeText(this, getString(R.string.ui_main_28c081a127), Toast.LENGTH_SHORT).show();
            return;
        }
        showControlTileChoiceSheet(getString(R.string.ui_main_d91658def6), specs, firstIndex -> {
            String first = specs.get(firstIndex);
            java.util.ArrayList<String> others = new java.util.ArrayList<>(specs);
            others.remove(first);
            showControlTileChoiceSheet(getString(R.string.ui_main_bbfbe54c91), others, secondIndex ->
                    applyControlGridPlan(currentControlGridPlan().withPair(isCompactControlCenter(),
                            first, others.get(secondIndex), ControlCenterLayoutPlan.Direction.HORIZONTAL,
                            -1, -1, 2, 1)));
        });
    }

    private void showAddControlItemDialog() {
        if (controlCenterAppTilesLoading) {
            controlCenterAppTilesReady = this::showAddControlItemDialog;
            Toast.makeText(this, getString(R.string.ui_main_cd832cba04), Toast.LENGTH_SHORT).show();
            return;
        }
        java.util.ArrayList<String> specs = availableControlGridSpecs();
        ControlCenterLayoutPlan.Mode mode = currentControlGridPlan().mode(isCompactControlCenter());
        specs.removeIf(spec -> mode.items.stream().anyMatch(item -> item.containsSpec(spec)));
        specs.sort(java.util.Comparator.comparingInt(spec ->
                ControlCenterComponentSpec.isSpecial(spec) ? 2 : spec.startsWith("custom(") ? 1 : 0));
        String[] labels = new String[specs.size() + 3];
        boolean hasCapture = controlCenterActualPreview != null && controlCenterActualPreview.hasTileLayout();
        java.util.List<String> capturedComponents = hasCapture ? controlCenterActualPreview.capturedComponents()
                : java.util.Collections.emptyList();
        labels[0] = getString(R.string.ui_main_11a77556d9);
        labels[1] = getString(R.string.ui_main_75c60a4d4b);
        labels[2] = getString(R.string.shortcut_tile_add);
        for (int index = 0; index < specs.size(); index++) {
            labels[index + 3] = addControlItemLabel(specs.get(index), capturedComponents, hasCapture);
        }
        showControlChoiceSheet(getString(R.string.ui_main_96f9752b2d), labels,
                index -> addControlItemIcon(index < 3 ? "" : specs.get(index - 3)), index -> {
            if (index == 0) showAddControlPairDialog();
            else if (index == 1) {
                String id = "group:" + java.util.UUID.randomUUID();
                applyControlGridPlan(currentControlGridPlan().withItem(isCompactControlCenter(),
                        ControlCenterLayoutPlan.Item.group(id, ControlCenterGroupData.empty(), -1, -1, 2, 2)));
                if (controlCenterSettingsPage != null) controlCenterSettingsPage.showItemProperties(id, MainActivity.this);
            } else if (index == 2) editTileAction(null, null, false);
            else addTileToBlankGrid(specs.get(index - 3));
        });
    }

    private void showControlTileChoiceSheet(String title, java.util.List<String> specs,
            java.util.function.IntConsumer selected) {
        showControlChoiceSheet(title, specs.stream().map(this::tileLabel).toArray(String[]::new),
                index -> addControlItemIcon(specs.get(index)), selected);
    }

    private android.app.Dialog showControlChoiceSheet(String title, String[] labels,
            java.util.function.IntFunction<android.graphics.drawable.Drawable> icons,
            java.util.function.IntConsumer selected) {
        if (settingsDialogs == null) settingsDialogs = new SettingsDialogController(this);
        return settingsDialogs.showList(title, new SettingsListAdapter(this, labels, surfaceColor(),
                textPrimaryColor(), accentColor(), icons), selected, surfaceColor(), textPrimaryColor(), accentColor());
    }

    private String addControlItemLabel(String spec, java.util.List<String> capturedComponents, boolean hasCapture) {
        if (!ControlCenterComponentSpec.isSpecial(spec)) return tileLabel(spec);
        String label = ControlCenterComponentSpec.label(this, spec);
        if (ControlCenterComponentSpec.FIVE_G.equals(spec)) return getString(R.string.ui_main_4594a416f9) + label;
        return getString(R.string.ui_main_4594a416f9) + label + (capturedComponents.contains(spec) ? "" : hasCapture ? getString(R.string.ui_main_385948af8e) : getString(R.string.ui_main_00fe42e992));
    }

    private android.graphics.drawable.Drawable addControlItemIcon(String spec) {
        int size = dp(28);
        android.graphics.drawable.Drawable icon;
        if (spec == null || spec.isEmpty()) {
            icon = getDrawable(android.R.drawable.ic_menu_add).mutate();
            icon.setTint(textPrimaryColor());
        } else {
            ControlCenterCapturedStyle style = controlTileStyle(spec);
            ControlCenterIcons.Artwork artwork = new ControlCenterIcons.Artwork(this, spec, false,
                    style == null ? null : style.icon);
            artwork.setBackdrop(surfaceColor());
            icon = artwork.drawable;
            if (!artwork.captured) icon.setTint(textPrimaryColor());
        }
        icon.setBounds(0, 0, size, size);
        return icon;
    }

    private void refreshControlCenterPreview() {
        if (this.config == null) {
            return;
        }
        refreshControlCenterGridEditor();
    }

    private void applyControlCenterPreviewVisibility() {
        boolean visible = this.config != null && controlCenterSettings().enabled;
        int visibility = visible ? View.VISIBLE : View.GONE;
        if (this.controlCenterPreviewTitle != null) {
            this.controlCenterPreviewTitle.setVisibility(visibility);
        }
        if (this.controlCenterActualPanel != null) {
            this.controlCenterActualPanel.setVisibility(visibility);
        }
        if (this.controlCenterGridPanel != null) {
            this.controlCenterGridPanel.setVisibility(visibility);
        }
        if (this.controlCenterPreview != null) {
            this.controlCenterPreview.setVisibility(View.GONE);
        }
        if (!visible && this.controlCenterActualPreview != null) {
            this.controlCenterActualPreview.setVisibility(View.GONE);
        }
    }

    private void addActualControlCenterPreview(android.widget.LinearLayout linearLayout, java.util.List<java.lang.String> active) {
        linearLayout.removeAllViews();
        this.previewSliderIndex = 0;
        linearLayout.setPadding(dp(4), dp(4), dp(4), dp(8));
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings();
        java.lang.String wifi = firstActive(active, "wifi");
        java.lang.String mobile = firstActive(active, "cell", "internet");
        if (wifi != null || mobile != null) {
            android.widget.LinearLayout network = new android.widget.LinearLayout(this);
            network.setOrientation(LinearLayout.HORIZONTAL);
            int networkRows = wifi != null ? java.lang.Math.max(1, settings.tileHeight(wifi)) : 1;
            if (mobile != null) {
                networkRows = java.lang.Math.max(networkRows, settings.tileHeight(mobile));
            }
            int networkHeight = dp(networkRows * 78);
            if (wifi != null) {
                com.xtjm.fusionstatusbar.ControlCenterPreviewTile wifiTile = actualTile(wifi, "ble-5-1-503", getString(R.string.ui_main_65fe35c45e), true);
                android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(0, networkHeight, settings.tileWidth(wifi));
                params.setMargins(0, 0, dp(4), dp(5));
                network.addView(wifiTile, params);
            }
            if (mobile != null) {
                com.xtjm.fusionstatusbar.ControlCenterPreviewTile mobileTile = actualTile(mobile, getString(R.string.ui_main_34026cfe7c), getString(R.string.ui_main_beff4a1cd1), false);
                android.widget.LinearLayout.LayoutParams params2 = new android.widget.LinearLayout.LayoutParams(0, networkHeight, settings.tileWidth(mobile));
                params2.setMargins(dp(4), 0, 0, dp(5));
                network.addView(mobileTile, params2);
            }
            linearLayout.addView(network, matchWrap());
        }
        android.widget.LinearLayout controls = new android.widget.LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.addView(mediaPreview(), new android.widget.LinearLayout.LayoutParams(0, dp(142), 2.0f));
        controls.addView(verticalSlider("☼", android.graphics.Color.rgb(255, 168, 0)), new android.widget.LinearLayout.LayoutParams(0, dp(142), 0.82f));
        controls.addView(verticalSlider("≋", android.graphics.Color.rgb(215, 216, 218)), new android.widget.LinearLayout.LayoutParams(0, dp(142), 0.82f));
        linearLayout.addView(controls, matchWrap());
        android.widget.LinearLayout linearLayout2 = new android.widget.LinearLayout(this);
        linearLayout2.setOrientation(LinearLayout.HORIZONTAL);
        linearLayout2.setGravity(17);
        linearLayout2.setPadding(dp(8), dp(5), dp(8), dp(5));
        linearLayout2.setBackground(rounded(android.graphics.Color.rgb(36, 39, 43), dp(24)));
        android.widget.LinearLayout deviceDots = new android.widget.LinearLayout(this);
        deviceDots.setGravity(16);
        int[] deviceColors = {android.graphics.Color.rgb(151, 113, 255), android.graphics.Color.rgb(108, 222, 136), android.graphics.Color.rgb(255, 139, 147)};
        int length = deviceColors.length;
        int i = 0;
        while (i < length) {
            int color = deviceColors[i];
            android.view.View dot = new android.view.View(this);
            dot.setBackground(rounded(color, dp(100)));
            android.widget.LinearLayout.LayoutParams dotParams = new android.widget.LinearLayout.LayoutParams(dp(18), dp(18));
            dotParams.setMargins(dp(2), 0, dp(2), 0);
            deviceDots.addView(dot, dotParams);
            i++;
            deviceColors = deviceColors;
            controls = controls;
        }
        linearLayout2.addView(deviceDots, new android.widget.LinearLayout.LayoutParams(-2, dp(48)));
        android.widget.TextView deviceTitle = labelView(getString(R.string.ui_control_component_device_center), 16.0f, true);
        deviceTitle.setTextColor(android.graphics.Color.rgb(225, 226, 228));
        android.widget.LinearLayout.LayoutParams deviceTitleParams = new android.widget.LinearLayout.LayoutParams(-2, dp(48));
        deviceTitleParams.leftMargin = dp(10);
        linearLayout2.addView(deviceTitle, deviceTitleParams);
        bindControlTileDrag(linearLayout2, "control:device-center");
        android.widget.LinearLayout.LayoutParams deviceParams = matchWrap();
        deviceParams.topMargin = dp(5);
        linearLayout.addView(linearLayout2, deviceParams);
        java.util.ArrayList<java.lang.String> grid = new java.util.ArrayList<>(active);
        if (wifi != null) {
            grid.remove(wifi);
        }
        if (mobile != null) {
            grid.remove(mobile);
        }
        addCircularTileGrid(linearLayout, grid, settings);
        android.widget.TextView edit = labelView(getString(R.string.ui_main_a7f814c0a4), 13.0f, false);
        edit.setTextColor(-1);
        edit.setGravity(17);
        edit.setBackground(rounded(android.graphics.Color.rgb(145, 146, 148), dp(22)));
        android.widget.LinearLayout.LayoutParams editParams = new android.widget.LinearLayout.LayoutParams(dp(72), dp(38));
        editParams.gravity = 1;
        editParams.topMargin = dp(6);
        linearLayout.addView(edit, editParams);
    }

    private java.lang.String firstActive(java.util.List<java.lang.String> active, java.lang.String... candidates) {
        for (java.lang.String candidate : candidates) {
            for (java.lang.String spec : active) {
                if (candidate.equalsIgnoreCase(spec)) {
                    return spec;
                }
            }
        }
        return null;
    }

    private com.xtjm.fusionstatusbar.ControlCenterPreviewTile actualTile(java.lang.String spec, java.lang.String title, java.lang.String subtitle, boolean on) {
        com.xtjm.fusionstatusbar.ControlCenterPreviewTile tile = new com.xtjm.fusionstatusbar.ControlCenterPreviewTile(this, spec, title, subtitle, 2, on, controlCenterSettings().cornerRadius, controlCenterSettings().tileScale);
        bindControlTileDrag(tile, spec);
        return tile;
    }

    private void addCircularTileGrid(android.widget.LinearLayout container, java.util.List<java.lang.String> specs, com.xtjm.fusionstatusbar.ControlCenterConfig settings) {
        android.widget.LinearLayout row;
        int used;
        int mode;
        int used2 = 0;
        android.widget.LinearLayout row2 = null;
        int index = 0;
        while (index < index) {
            java.lang.String spec = specs.get(index);
            int span = settings.tileWidth(spec);
            int rows = settings.tileHeight(spec);
            if (row2 == null || used2 + span > settings.columns) {
                android.widget.LinearLayout row3 = new android.widget.LinearLayout(this);
                row3.setGravity(16);
                container.addView(row3, matchWrap());
                row = row3;
                used = 0;
            } else {
                used = used2;
                row = row2;
            }
            if (span > 1) {
                mode = 2;
            } else {
                mode = 0;
            }
            android.widget.LinearLayout row4 = row;
            com.xtjm.fusionstatusbar.ControlCenterPreviewTile tile = new com.xtjm.fusionstatusbar.ControlCenterPreviewTile(this, spec, tileLabel(spec), "", mode, previewTileOn(spec), settings.cornerRadius, settings.tileScale);
            bindControlTileDrag(tile, spec);
            android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(0, dp(rows * 66), span);
            int margin = dp(java.lang.Math.max(1, settings.spacing / 2));
            params.setMargins(margin, dp(4), margin, dp(4));
            row4.addView(tile, params);
            index++;
            row2 = row4;
            used2 = used + span;
        }
    }

    private boolean previewTileOn(java.lang.String spec) {
        return "wifi".equalsIgnoreCase(spec) || "bt".equalsIgnoreCase(spec) || "gps".equalsIgnoreCase(spec) || "location".equalsIgnoreCase(spec) || "mute".equalsIgnoreCase(spec) || "batterysaver".equalsIgnoreCase(spec);
    }

    private android.view.View mediaPreview() {
        android.widget.LinearLayout media = new android.widget.LinearLayout(this);
        media.setOrientation(LinearLayout.VERTICAL);
        media.setGravity(1);
        media.setPadding(dp(8), dp(8), dp(8), dp(4));
        media.setBackground(rounded(android.graphics.Color.rgb(30, 33, 37), dp(24)));
        android.widget.TextView cast = labelView("⌁", 20.0f, false);
        cast.setTextColor(-3355444);
        cast.setGravity(8388613);
        media.addView(cast, new android.widget.LinearLayout.LayoutParams(-1, dp(28)));
        android.widget.TextView empty = labelView(getString(R.string.ui_control_card_no_media), 16.0f, true);
        empty.setTextColor(android.graphics.Color.rgb(170, 171, 173));
        empty.setGravity(17);
        media.addView(empty, new android.widget.LinearLayout.LayoutParams(-1, 0, 1.0f));
        android.widget.TextView controls = labelView("|◀        ▶        ▶|", 19.0f, false);
        controls.setTextColor(android.graphics.Color.rgb(225, 226, 228));
        controls.setGravity(17);
        media.addView(controls, new android.widget.LinearLayout.LayoutParams(-1, dp(34)));
        bindControlTileDrag(media, "control:media");
        return media;
    }

    private android.view.View verticalSlider(java.lang.String symbol, int symbolColor) {
        int i = this.previewSliderIndex;
        this.previewSliderIndex = i + 1;
        java.lang.String spec = i == 0 ? "control:brightness" : "control:volume";
        android.widget.FrameLayout slider = new android.widget.FrameLayout(this);
        slider.setPadding(dp(4), dp(4), dp(4), dp(4));
        slider.setBackground(rounded(android.graphics.Color.rgb(36, 39, 43), dp(24)));
        android.widget.TextView icon = labelView(symbol, 24.0f, true);
        icon.setTextColor(symbolColor);
        icon.setGravity(17);
        slider.addView(icon, new android.widget.FrameLayout.LayoutParams(-1, dp(42), 80));
        bindControlTileDrag(slider, spec);
        return slider;
    }

    private android.view.View deviceCircle(java.lang.String spec) {
        com.xtjm.fusionstatusbar.ControlCenterPreviewTile tile = new com.xtjm.fusionstatusbar.ControlCenterPreviewTile(this, spec, "", "", 0, false, controlCenterSettings().cornerRadius, controlCenterSettings().tileScale);
        return tile;
    }

    private void addControlTileGrid(android.widget.LinearLayout linearLayout, java.util.List<java.lang.String> specs, boolean active) {
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings();
        int i = 0;
        if (specs.isEmpty()) {
            android.widget.TextView empty = labelView(active ? getString(R.string.ui_main_7addf666d5) : getString(R.string.ui_control_group_no_candidates), 13.0f, false);
            empty.setTextColor(textSecondaryColor());
            empty.setGravity(17);
            linearLayout.addView(empty, new android.widget.LinearLayout.LayoutParams(-1, dp(48)));
            return;
        }
        int index = 0;
        int used = 0;
        android.widget.LinearLayout row = null;
        while (index < specs.size()) {
            java.lang.String spec = specs.get(index);
            int span = settings.tileWidth(spec);
            int rows = settings.tileHeight(spec);
            if (row == null || used + span > settings.columns) {
                row = new android.widget.LinearLayout(this);
                row.setGravity(16);
                linearLayout.addView(row, matchWrap());
                used = 0;
            }
            com.xtjm.fusionstatusbar.ControlCenterPreviewTile tile = createControlTilePreview(spec, active);
            android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(i, dp(rows * 46), span);
            int margin = dp(java.lang.Math.max(1, settings.spacing / 2));
            params.setMargins(margin, dp(3), margin, dp(3));
            row.addView(tile, params);
            used += span;
            index++;
            i = 0;
        }
    }

    private com.xtjm.fusionstatusbar.ControlCenterPreviewTile createControlTilePreview(java.lang.String spec, boolean active) {
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings();
        ControlCenterAppTiles.Entry app = ControlCenterAppTiles.find(controlCenterAppTiles, spec);
        com.xtjm.fusionstatusbar.ControlCenterPreviewTile tile = new com.xtjm.fusionstatusbar.ControlCenterPreviewTile(this, spec, tileLabel(spec), "", 1, active && previewTileOn(spec), settings.cornerRadius, settings.tileScale, true, app == null ? null : app.icon);
        bindControlTileDrag(tile, spec);
        return tile;
    }

    @Override public java.lang.String tileLabel(java.lang.String spec) {
        if (ShortcutTileConfig.isCustom(spec)) {
            var shortcut = ShortcutTileConfig.read(controlCenterSettings().shortcutActions).get(spec);
            return shortcut == null ? getString(R.string.shortcut_tile_title) : shortcut.name();
        }
        String key = ControlCenterConfig.canonicalSpec(spec);
        ControlCenterAppTiles.Entry applicationTile = ControlCenterAppTiles.find(controlCenterAppTiles, key);
        if (applicationTile != null && ControlCenterTileTitles.isTitle(key, applicationTile.label)) {
            String app = applicationTile.application;
            return applicationTile.label + (app.equals(applicationTile.label) || !ControlCenterTileTitles.isTitle(key, app)
                    ? "" : " · " + app);
        }
        java.lang.String componentLabel = com.xtjm.fusionstatusbar.ControlCenterComponentSpec.label(this, spec);
        if (!componentLabel.isEmpty()) {
            return componentLabel;
        }
        int index = tileIndex(key);
        if (index >= 0) return getString(CONTROL_TILE_LABELS[index]);
        ControlCenterCapturedStyle captured = controlCenterActualPreview == null ? null
                : controlCenterActualPreview.capturedStyle(key);
        if (captured != null && ControlCenterTileTitles.isTitle(key, captured.label)) return captured.label;
        int title = ControlCenterTileTitles.resource(this, key);
        if (title != 0) return getString(title);
        if (applicationTile != null && ControlCenterTileTitles.isTitle(key, applicationTile.application))
            return applicationTile.application;
        return spec;
    }

    private void bindControlTileDrag(android.view.View tile, final java.lang.String spec) {
        tile.setTag(spec);
        tile.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda22
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                MainActivity.this.lambda$bindControlTileDrag$30(spec, view);
            }
        });
        tile.setOnLongClickListener(new android.view.View.OnLongClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda33
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(android.view.View view) {
                return com.xtjm.fusionstatusbar.MainActivity.lambda$bindControlTileDrag$31(spec, view);
            }
        });
        tile.setOnDragListener(new android.view.View.OnDragListener() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda37
            @Override // android.view.View.OnDragListener
            public final boolean onDrag(android.view.View view, android.view.DragEvent dragEvent) {
                return MainActivity.this.onControlCenterTileDrag(view, dragEvent);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bindControlTileDrag$30(java.lang.String spec, android.view.View view) {
        showControlTileShapeDialog(spec);
    }

    static /* synthetic */ boolean lambda$bindControlTileDrag$31(java.lang.String spec, android.view.View view) {
        android.content.ClipData data = android.content.ClipData.newPlainText("control_tile", spec);
        return view.startDragAndDrop(data, new android.view.View.DragShadowBuilder(view), view, 768);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showControlTileShapeDialog(final java.lang.String spec) {
        if (spec == null || this.config == null) {
            return;
        }
        if (com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(spec)) {
            showControlComponentShapeDialog(spec);
        } else {
            showSettingsDialog(getString(R.string.ui_main_e53f09ac90) + tileLabel(spec), new com.xtjm.fusionstatusbar.MainActivity.DialogBuilder() { // from class: com.xtjm.fusionstatusbar.MainActivity.36
                @Override // com.xtjm.fusionstatusbar.MainActivity.DialogBuilder
                public void build(android.widget.LinearLayout linearLayout) {
                    final com.xtjm.fusionstatusbar.ControlCenterConfig settings = com.xtjm.fusionstatusbar.MainActivity.this.controlCenterSettings();
                    com.xtjm.fusionstatusbar.MainActivity.this.addHint(linearLayout, getString(R.string.ui_main_e3b3386d71));
                    java.lang.String[] options = {getString(R.string.ui_main_477bf50991), getString(R.string.ui_main_c59f42390a), getString(R.string.ui_main_d80f5d10d8), getString(R.string.ui_main_59e23b09ad) + settings.columns + "×1", getString(R.string.ui_main_353e6b73fd)};
                    int selected = com.xtjm.fusionstatusbar.MainActivity.this.shapeIndex(settings, spec);
                    com.xtjm.fusionstatusbar.SettingsChoiceSelector shape = new com.xtjm.fusionstatusbar.SettingsChoiceSelector(
                            com.xtjm.fusionstatusbar.MainActivity.this, getString(R.string.ui_main_84fbaa22a0), options, selected,
                            com.xtjm.fusionstatusbar.MainActivity.this.inputColor(),
                            com.xtjm.fusionstatusbar.MainActivity.this.textPrimaryColor(),
                            com.xtjm.fusionstatusbar.MainActivity.this.textSecondaryColor(),
                            com.xtjm.fusionstatusbar.MainActivity.this.accentColor(), position -> {
                            int width;
                            if (position == 0) {
                                width = 1;
                            } else if (position == 1) {
                                width = 2;
                            } else {
                                width = 3;
                                if (position != 2) {
                                    width = position == 3 ? settings.columns : 2;
                                }
                            }
                            int height = position == 4 ? 2 : 1;
                            com.xtjm.fusionstatusbar.MainActivity.this.updateControlCenterDraft(com.xtjm.fusionstatusbar.MainActivity.this.controlCenterSettings().withTileShape(spec, width, height));
                        });
                    linearLayout.addView(shape, com.xtjm.fusionstatusbar.MainActivity.this.matchWrap());
                }
            });
        }
    }

    private void showControlComponentShapeDialog(final java.lang.String spec) {
        showSettingsDialog(getString(R.string.ui_main_6f65927fa3) + tileLabel(spec), new com.xtjm.fusionstatusbar.MainActivity.DialogBuilder() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda4
            @Override // com.xtjm.fusionstatusbar.MainActivity.DialogBuilder
            public final void build(android.widget.LinearLayout linearLayout) {
                MainActivity.this.lambda$showControlComponentShapeDialog$39(spec, linearLayout);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControlComponentShapeDialog$39(final java.lang.String spec, android.widget.LinearLayout linearLayout) {
        int iCapturedComponentSpan;
        int iCapturedComponentRows;
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings();
        android.widget.LinearLayout placement = new android.widget.LinearLayout(this);
        placement.setOrientation(LinearLayout.HORIZONTAL);
        final android.widget.Button left = new MiuixControls.Command(this);
        left.setText(getString(R.string.side_left));
        left.setAllCaps(false);
        left.setAlpha("left".equals(settings.componentSide(spec)) ? 1.0f : 0.56f);
        MiuixControls.attachButton(placement, left, false, new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
        final android.widget.Button right = new MiuixControls.Command(this);
        right.setText(getString(R.string.side_right));
        right.setAllCaps(false);
        right.setAlpha("right".equals(settings.componentSide(spec)) ? 1.0f : 0.56f);
        left.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda38
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                MainActivity.this.lambda$showControlComponentShapeDialog$32(spec, left, right, view);
            }
        });
        right.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda39
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                MainActivity.this.lambda$showControlComponentShapeDialog$33(spec, right, left, view);
            }
        });
        MiuixControls.attachButton(placement, right, false, new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(placement, matchWrap());
        android.widget.LinearLayout ordering = new android.widget.LinearLayout(this);
        ordering.setOrientation(LinearLayout.HORIZONTAL);
        android.widget.Button earlier = new MiuixControls.Command(this);
        earlier.setText(getString(R.string.ui_main_8a0c839791));
        earlier.setAllCaps(false);
        earlier.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda40
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                MainActivity.this.lambda$showControlComponentShapeDialog$34(spec, view);
            }
        });
        MiuixControls.attachButton(ordering, earlier, false, new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
        android.widget.Button later = new MiuixControls.Command(this);
        later.setText(getString(R.string.ui_main_05c46fa3b7));
        later.setAllCaps(false);
        later.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda41
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                MainActivity.this.lambda$showControlComponentShapeDialog$35(spec, view);
            }
        });
        MiuixControls.attachButton(ordering, later, false, new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(ordering, matchWrap());
        boolean customized = com.xtjm.fusionstatusbar.ControlCenterTileLayout.hasShape(settings.layout, spec);
        int i = settings.columns;
        if (this.controlCenterActualPreview == null) {
            iCapturedComponentSpan = com.xtjm.fusionstatusbar.ControlCenterComponentSpec.defaultSpan(spec);
        } else {
            iCapturedComponentSpan = this.controlCenterActualPreview.capturedComponentSpan(spec);
        }
        final int nativeWidth = java.lang.Math.max(1, java.lang.Math.min(i, iCapturedComponentSpan));
        if (this.controlCenterActualPreview == null) {
            iCapturedComponentRows = com.xtjm.fusionstatusbar.ControlCenterComponentSpec.defaultRows(spec);
        } else {
            iCapturedComponentRows = this.controlCenterActualPreview.capturedComponentRows(spec);
        }
        int nativeRows = iCapturedComponentRows;
        int width = customized ? settings.tileWidth(spec) : nativeWidth;
        int height = customized ? settings.tileHeight(spec) : nativeRows;
        addHint(linearLayout, getString(R.string.ui_main_eb377415af));
        addSlider(linearLayout, getString(R.string.ui_main_a875081e2b), getString(R.string.ui_main_90630ac933), 1, settings.columns, width, getString(R.string.ui_main_c05426b904), new com.xtjm.fusionstatusbar.MainActivity.IntegerUpdate() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda42
            @Override // com.xtjm.fusionstatusbar.MainActivity.IntegerUpdate
            public final void apply(int i2) {
                MainActivity.this.lambda$showControlComponentShapeDialog$36(spec, i2);
            }
        });
        addSlider(linearLayout, getString(R.string.ui_main_ebe00384f0), getString(R.string.ui_main_4d18f3e7b1), 1, 4, height, getString(R.string.ui_main_0a4e6bb96b), new com.xtjm.fusionstatusbar.MainActivity.IntegerUpdate() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda1
            @Override // com.xtjm.fusionstatusbar.MainActivity.IntegerUpdate
            public final void apply(int i2) {
                MainActivity.this.lambda$showControlComponentShapeDialog$37(spec, nativeWidth, i2);
            }
        });
        android.widget.Button reset = new MiuixControls.Command(this);
        reset.setText(getString(R.string.ui_main_b6161f4bd6));
        reset.setAllCaps(false);
        reset.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                MainActivity.this.lambda$showControlComponentShapeDialog$38(spec, view);
            }
        });
        android.widget.LinearLayout.LayoutParams resetParams = new android.widget.LinearLayout.LayoutParams(-1, dp(46));
        resetParams.topMargin = dp(8);
        MiuixControls.attachButton(linearLayout, reset, false, resetParams);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControlComponentShapeDialog$32(java.lang.String spec, android.widget.Button left, android.widget.Button right, android.view.View view) {
        updateControlCenterDraft(controlCenterSettings().withComponentSide(spec, "left"));
        left.setAlpha(1.0f);
        right.setAlpha(0.56f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControlComponentShapeDialog$33(java.lang.String spec, android.widget.Button right, android.widget.Button left, android.view.View view) {
        updateControlCenterDraft(controlCenterSettings().withComponentSide(spec, "right"));
        right.setAlpha(1.0f);
        left.setAlpha(0.56f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControlComponentShapeDialog$34(java.lang.String spec, android.view.View view) {
        moveControlComponentInOrder(spec, -1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControlComponentShapeDialog$35(java.lang.String spec, android.view.View view) {
        moveControlComponentInOrder(spec, 1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControlComponentShapeDialog$36(java.lang.String spec, int value) {
        com.xtjm.fusionstatusbar.ControlCenterConfig current = controlCenterSettings();
        int currentHeight = current.tileHeight(spec);
        updateControlCenterDraft(current.withTileShape(spec, value, currentHeight));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControlComponentShapeDialog$37(java.lang.String spec, int nativeWidth, int value) {
        com.xtjm.fusionstatusbar.ControlCenterConfig current = controlCenterSettings();
        int currentWidth = current.tileWidth(spec);
        if (!com.xtjm.fusionstatusbar.ControlCenterTileLayout.hasShape(current.layout, spec)) {
            currentWidth = nativeWidth;
        }
        updateControlCenterDraft(current.withTileShape(spec, currentWidth, value));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControlComponentShapeDialog$38(java.lang.String spec, android.view.View view) {
        updateControlCenterDraft(controlCenterSettings().withoutTileShape(spec));
    }

    private void moveControlComponentInOrder(java.lang.String spec, int delta) {
        java.util.LinkedHashSet<java.lang.String> known = new java.util.LinkedHashSet<>();
        java.lang.String configured = controlCenterSettings().componentOrder;
        if (!configured.isEmpty()) {
            known.addAll(java.util.Arrays.asList(configured.split(",")));
        }
        if (this.controlCenterActualPreview != null) {
            known.addAll(this.controlCenterActualPreview.capturedComponents());
        }
        known.add(spec);
        java.util.ArrayList<java.lang.String> order = new java.util.ArrayList<>(known);
        int index = order.indexOf(spec);
        int target = index + delta;
        if (index < 0 || target < 0 || target >= order.size()) {
            return;
        }
        java.util.Collections.swap(order, index, target);
        updateControlCenterDraft(controlCenterSettings().withComponentOrder(java.lang.String.join(",", order)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int shapeIndex(com.xtjm.fusionstatusbar.ControlCenterConfig settings, java.lang.String spec) {
        int width = settings.tileWidth(spec);
        int height = settings.tileHeight(spec);
        if (height == 2 && width == 2) {
            return 4;
        }
        if (width == settings.columns) {
            return 3;
        }
        if (width == 3) {
            return 2;
        }
        return width == 2 ? 1 : 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean onControlCenterTileDrag(android.view.View target, android.view.DragEvent event) {
        switch (event.getAction()) {
            case com.xtjm.fusionstatusbar.FusionConfig.SIDE_RIGHT /* 1 */:
                return event.getClipDescription() != null && event.getClipDescription().hasMimeType("text/plain");
            case 2:
            default:
                return true;
            case 3:
                target.setAlpha(1.0f);
                java.lang.String source = controlTileSpec(event);
                java.lang.String destination = target.getTag() instanceof java.lang.String ? (java.lang.String) target.getTag() : null;
                if (source == null || destination == null || source.equals(destination)) {
                    return false;
                }
                if (com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(source) || com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(destination)) {
                    if (com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(source) && com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(destination)) {
                        moveControlComponent(source, destination);
                    }
                    return true;
                }
                if (isControlTileActive(destination)) {
                    if (isControlTileActive(source)) {
                        moveControlTile(source, destination);
                    } else {
                        addControlTileBefore(source, destination);
                    }
                } else if (isControlTileActive(source)) {
                    hideControlTile(source);
                }
                return true;
            case 4:
            case 6:
                target.setAlpha(1.0f);
                return true;
            case 5:
                target.setAlpha(0.55f);
                return true;
        }
    }

    private boolean onControlCenterAreaDrag(android.view.View target, android.view.DragEvent event) {
        switch (event.getAction()) {
            case com.xtjm.fusionstatusbar.FusionConfig.SIDE_RIGHT /* 1 */:
                return event.getClipDescription() != null && event.getClipDescription().hasMimeType("text/plain");
            case 2:
            default:
                return true;
            case 3:
                java.lang.String source = controlTileSpec(event);
                if (source == null) {
                    return false;
                }
                if (target == this.controlCenterActivePreview) {
                    if (isControlTileActive(source)) {
                        moveControlTileToEnd(source);
                    } else {
                        addControlTileBefore(source, null);
                    }
                } else if (target == this.controlCenterAvailablePreview && isControlTileActive(source)) {
                    hideControlTile(source);
                }
                return true;
        }
    }

    private java.lang.String controlTileSpec(android.view.DragEvent event) {
        java.lang.Object localState = event.getLocalState();
        if (localState instanceof android.view.View) {
            android.view.View view = (android.view.View) localState;
            if (view.getTag() instanceof java.lang.String) {
                return (java.lang.String) view.getTag();
            }
        }
        android.content.ClipData data = event.getClipData();
        if (data != null && data.getItemCount() > 0) {
            return data.getItemAt(0).coerceToText(this).toString();
        }
        return null;
    }

    private boolean isControlTileActive(java.lang.String spec) {
        return (spec == null || !editableControlCenterOrder().contains(spec.toLowerCase(java.util.Locale.ROOT)) || controlCenterSettings().isHidden(spec)) ? false : true;
    }

    private java.util.ArrayList<java.lang.String> editableControlCenterOrder() {
        java.util.ArrayList<java.lang.String> configured;
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings();
        java.util.ArrayList<java.lang.String> captured = new java.util.ArrayList<>(this.controlCenterCapturedSpecs);
        if (settings.order.isEmpty()) {
            configured = new java.util.ArrayList<>();
        } else {
            configured = new java.util.ArrayList<>(settings.orderedSpecs());
        }
        return new java.util.ArrayList<>(com.xtjm.fusionstatusbar.ControlCenterPreviewDraft.visibleSpecs(captured, configured, settings));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveControlTile(java.lang.String source, java.lang.String destination) {
        if (source == null || destination == null || source.equals(destination)) {
            return;
        }
        java.lang.String source2 = source.toLowerCase(java.util.Locale.ROOT);
        java.lang.String destination2 = destination.toLowerCase(java.util.Locale.ROOT);
        java.util.ArrayList<java.lang.String> order = editableControlCenterOrder();
        if (!order.contains(source2)) {
            order.add(source2);
        }
        order.remove(source2);
        int targetIndex = order.indexOf(destination2);
        if (targetIndex < 0) {
            order.add(source2);
        } else {
            order.add(targetIndex, source2);
        }
        updateControlCenterDraft(controlCenterSettings().withOrder(java.lang.String.join(",", order)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveControlComponent(java.lang.String source, java.lang.String destination) {
        if (!com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(source) || source.equals(destination) || this.controlCenterActualPreview == null) {
            return;
        }
        boolean right = destination != null && this.controlCenterActualPreview.isRightOf(destination);
        java.lang.String target = com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(destination) ? destination : null;
        moveControlComponent(source, target, right);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveControlComponentToPosition(java.lang.String source, float x, float y) {
        if (!com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(source) || this.controlCenterActualPreview == null) {
            return;
        }
        java.lang.String destination = this.controlCenterActualPreview.componentDropTarget(source, x, y);
        boolean right = this.controlCenterActualPreview.isRightPosition(x);
        if (destination != null) {
            right = this.controlCenterActualPreview.isRightOf(destination);
        }
        moveControlComponent(source, destination, right);
    }

    private void moveControlComponent(java.lang.String source, java.lang.String destination, boolean right) {
        if (!com.xtjm.fusionstatusbar.ControlCenterComponentSpec.isSpecial(source) || source.equals(destination) || this.controlCenterActualPreview == null) {
            return;
        }
        java.util.LinkedHashSet<java.lang.String> components = new java.util.LinkedHashSet<>();
        java.lang.String configured = controlCenterSettings().componentOrder;
        if (!configured.isEmpty()) {
            components.addAll(java.util.Arrays.asList(configured.split(",")));
        }
        components.addAll(this.controlCenterActualPreview.capturedComponents());
        java.util.ArrayList<java.lang.String> order = new java.util.ArrayList<>(components);
        java.lang.String source2 = source.toLowerCase(java.util.Locale.ROOT);
        if (destination != null) {
            destination = destination.toLowerCase(java.util.Locale.ROOT);
        }
        order.remove(source2);
        int destinationIndex = destination == null ? -1 : order.indexOf(destination);
        if (destinationIndex < 0) {
            order.add(source2);
        } else {
            order.add(destinationIndex, source2);
        }
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = controlCenterSettings().withComponentOrder(java.lang.String.join(",", order)).withComponentSide(source2, right ? "right" : "left");
        updateControlCenterDraft(settings);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveControlTileToEnd(java.lang.String source) {
        if (source == null) {
            return;
        }
        java.lang.String source2 = source.toLowerCase(java.util.Locale.ROOT);
        java.util.ArrayList<java.lang.String> order = editableControlCenterOrder();
        if (order.remove(source2)) {
            order.add(source2);
            updateControlCenterDraft(controlCenterSettings().withOrder(java.lang.String.join(",", order)));
        }
    }

    private void addControlTileBefore(java.lang.String source, java.lang.String destination) {
        int targetIndex;
        if (source == null) {
            return;
        }
        java.lang.String source2 = source.toLowerCase(java.util.Locale.ROOT);
        if (destination != null) {
            destination = destination.toLowerCase(java.util.Locale.ROOT);
        }
        com.xtjm.fusionstatusbar.ControlCenterConfig settings = updateHiddenTile(controlCenterSettings(), source2, false);
        java.util.ArrayList<java.lang.String> order = editableControlCenterOrder();
        order.remove(source2);
        if (destination != null && (targetIndex = order.indexOf(destination)) >= 0) {
            order.add(targetIndex, source2);
        } else {
            order.add(source2);
        }
        updateControlCenterDraft(settings.withOrder(java.lang.String.join(",", order)));
    }

    private void hideControlTile(java.lang.String source) {
        updateControlCenterDraft(updateHiddenTile(controlCenterSettings(), source, true));
    }

    private void focusControlCenterPreview() {
        if (this.controlCenterGridPanel == null) {
            return;
        }
        this.controlCenterGridPanel.setFocusable(true);
        this.controlCenterGridPanel.requestFocus();
        if (this.pageScroll != null) {
            this.pageScroll.post(new java.lang.Runnable() { // from class: com.xtjm.fusionstatusbar.MainActivity$$ExternalSyntheticLambda27
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$focusControlCenterPreview$40();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$focusControlCenterPreview$40() {
        this.pageScroll.smoothScrollTo(0, this.controlCenterGridPanel.getTop());
    }

    private int tileIndex(java.lang.String spec) {
        for (int i = 0; i < CONTROL_TILE_SPECS.length; i++) {
            if (CONTROL_TILE_SPECS[i].equalsIgnoreCase(spec)) {
                return i;
            }
        }
        return -1;
    }

    private android.widget.TextView addDetail(android.widget.LinearLayout container, java.lang.String title, java.lang.String description) {
        return MiuixControls.detail(container, title, description);
    }

    private android.widget.TextView addLegacyDetail(android.widget.LinearLayout container, java.lang.String title, java.lang.String description) {
        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(18), dp(14), dp(18), dp(14));
        row.addView(labelView(title, 14.0f, true), matchWrap());
        android.widget.TextView value = labelView(description, 13.0f, false);
        value.setTextColor(textSecondaryColor());
        row.addView(value, matchWrap());
        container.addView(row, matchWrap());
        return value;
    }

    private void selectPage(int index) {
        android.graphics.drawable.GradientDrawable gradientDrawable;
        if (index < 0 || index >= this.pages.length || this.pages[index] == null) {
            return;
        }
        this.selectedPage = index;
        if (miuixNavigation != null) miuixNavigation.select(index);
        desktopSettingsPage.setVisible(index == 0);
        pageScroll.setVisibility(index == 0 ? View.GONE : View.VISIBLE);
        if (miuixNavigation != null) miuixNavigation.setBackdropSource(index == 0
                ? findViewById(R.id.desktop_miuix_page) : pageScroll);
        int i = 0;
        while (i < this.pages.length) {
            this.pages[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            this.navigationItems[i].setSelected(i == index);
            android.widget.ImageView icon = (android.widget.ImageView) this.navigationItems[i].getChildAt(0);
            android.widget.TextView label = (android.widget.TextView) this.navigationItems[i].getChildAt(1);
            int color = i == index ? accentColor() : textSecondaryColor();
            icon.setColorFilter(color);
            label.setTextColor(color);
            android.widget.LinearLayout linearLayout = this.navigationItems[i];
            if (i == index) {
                gradientDrawable = rounded(android.graphics.Color.parseColor(isNightMode() ? "#FF263343" : "#FFEAF2FF"), dp(28));
            } else {
                gradientDrawable = null;
            }
            linearLayout.setBackground(gradientDrawable);
            i++;
        }
        this.pageScroll.post(new java.lang.Runnable() { // from class: com.xtjm.fusionstatusbar.MainActivity.37
            @Override // java.lang.Runnable
            public final void run() {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$selectPage$24();
            }
        });
        if (index == 5) {
            refreshOverview();
        }
    }

    public void lambda$selectPage$24() {
        this.pageScroll.scrollTo(0, 0);
    }

    public void refreshOverview() {
        java.lang.String str;
        if (this.activationSummary != null) {
            boolean loaded = com.xtjm.fusionstatusbar.FusionActivationStatus.isLoadedThisBoot(this);
            this.activationTitle.setText(loaded ? getString(R.string.ui_main_b1eea7b855) : getString(R.string.ui_main_cee01af794));
            long reportedAt = com.xtjm.fusionstatusbar.FusionActivationStatus.lastReportTime(this);
            android.widget.TextView textView = this.activationSummary;
            if (loaded) {
                str = getString(R.string.ui_main_bd69fb8241) + (reportedAt > 0 ? " · " + new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(new java.util.Date(reportedAt)) : "");
            } else {
                str = getString(R.string.ui_main_3285a90ceb);
            }
            textView.setText(str);
            this.activationIndicator.setBackground(rounded(android.graphics.Color.parseColor(loaded ? "#FF228663" : "#FFC48733"), dp(6)));
        }
    }

    private void openRepositoryUrl(String url) {
        try {
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, R.string.about_link_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private SettingsPageController settingsPages() {
        if (settingsDialogs == null) settingsDialogs = new SettingsDialogController(this);
        if (settingsPages == null) settingsPages = new SettingsPageController(this,
                new SettingsPageController.Model() {
                    @Override public FusionConfig current() { return config; }
                    @Override public void update(FusionConfig next) { MainActivity.this.update(next); }
                }, settingsDialogs);
        return settingsPages;
    }

    private void showFusionDialog() { settingsPages().showFusion(); }
    private void showClockDialog() { settingsPages().showClock(); }
    private void showNotificationClockDialog() { settingsPages().showNotificationClock(); }
    private void showNotificationDateDialog() { settingsPages().showNotificationDate(); }
    private void showNotificationListDialog() { settingsPages().showNotificationList(); }

    private void showTelemetryDialog() { settingsPages().showTelemetry(); }
    private void showLayoutDialog() { settingsPages().showLayout(); }
    private void showIconVisibilityDialog() { settingsPages().showIconVisibility(); }

    private void showSettingsDialog(java.lang.String title, com.xtjm.fusionstatusbar.MainActivity.DialogBuilder builder) {
        settingsDialogController().show(title, builder::build, surfaceColor(), textPrimaryColor(), accentColor());
    }

    private SettingsDialogController settingsDialogController() {
        if (settingsDialogs == null) settingsDialogs = new SettingsDialogController(this);
        return settingsDialogs;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public android.widget.Switch addSwitch(android.widget.LinearLayout linearLayout, java.lang.String title, java.lang.String summary, boolean checked, final com.xtjm.fusionstatusbar.MainActivity.BooleanUpdate update) {
        return MiuixControls.toggle(linearLayout, title, summary, checked,
                value -> lambda$addSwitch$80(update, null, value));
    }

    private android.widget.Switch addLegacySwitch(android.widget.LinearLayout linearLayout, java.lang.String title, java.lang.String summary, boolean checked, final com.xtjm.fusionstatusbar.MainActivity.BooleanUpdate update) {
        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setGravity(16);
        row.setMinimumHeight(dp(58));
        android.widget.LinearLayout texts = new android.widget.LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(16);
        texts.addView(labelView(title, 16.0f, false), matchWrap());
        android.widget.TextView hint = labelView(summary, 12.0f, false);
        hint.setTextColor(textSecondaryColor());
        texts.addView(hint, matchWrap());
        row.addView(texts, new android.widget.LinearLayout.LayoutParams(0, dp(58), 1.0f));
        android.widget.Switch toggle = new android.widget.Switch(this);
        toggle.setContentDescription(title);
        toggle.setChecked(checked);
        row.addView(toggle, new android.widget.LinearLayout.LayoutParams(-2, -2));
        linearLayout.addView(row, matchWrap());
        toggle.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.103
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$addSwitch$80(update, compoundButton, z);
            }
        });
        return toggle;
    }

    public void lambda$addSwitch$80(com.xtjm.fusionstatusbar.MainActivity.BooleanUpdate update, android.widget.CompoundButton button, boolean value) {
        if (!this.updating) {
            update.apply(value);
        }
    }

    private void setLauncherIconHidden(boolean hidden) {
        try {
            LauncherIconVisibility.setHidden(this, hidden);
        } catch (RuntimeException failure) {
            boolean previousUpdating = updating;
            updating = true;
            try {
                hideLauncherIconSwitch.setChecked(!hidden);
            } finally {
                updating = previousUpdating;
            }
            Toast.makeText(this, R.string.hide_launcher_icon_failed, Toast.LENGTH_LONG).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public android.view.View addSlider(android.widget.LinearLayout linearLayout, java.lang.String title, java.lang.String summary, final int minimum, int maximum, int value, final java.lang.String suffix, final com.xtjm.fusionstatusbar.MainActivity.IntegerUpdate update) {
        return MiuixControls.slider(linearLayout, title, summary, minimum, maximum, value, suffix,
                selected -> { if (!updating) update.apply(selected); });
    }

    private android.view.View addLegacySlider(android.widget.LinearLayout linearLayout, java.lang.String title, java.lang.String summary, final int minimum, int maximum, int value, final java.lang.String suffix, final com.xtjm.fusionstatusbar.MainActivity.IntegerUpdate update) {
        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(8), 0, dp(4));
        android.widget.LinearLayout heading = new android.widget.LinearLayout(this);
        heading.setGravity(16);
        heading.addView(labelView(title, 16.0f, false), new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
        final android.widget.TextView valueLabel = labelView(getString(R.string.format_value_unit, value, suffix), 13.0f, false);
        valueLabel.setTextColor(accentColor());
        heading.addView(valueLabel, new android.widget.LinearLayout.LayoutParams(-2, -2));
        row.addView(heading, matchWrap());
        android.widget.TextView hint = labelView(summary, 12.0f, false);
        hint.setTextColor(textSecondaryColor());
        row.addView(hint, matchWrap());
        android.widget.SeekBar seek = new android.widget.SeekBar(this);
        seek.setMax(java.lang.Math.max(1, maximum - minimum));
        seek.setProgress(java.lang.Math.max(0, java.lang.Math.min(seek.getMax(), value - minimum)));
        android.widget.LinearLayout.LayoutParams seekParams = matchWrap();
        seekParams.topMargin = dp(2);
        row.addView(seek, seekParams);
        linearLayout.addView(row, matchWrap());
        seek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.104
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                int selected = minimum + progress;
                valueLabel.setText(getString(R.string.format_value_unit, selected, suffix));
                if (fromUser && !com.xtjm.fusionstatusbar.MainActivity.this.updating) {
                    update.apply(selected);
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(android.widget.SeekBar bar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(android.widget.SeekBar bar) {
                com.xtjm.fusionstatusbar.MainActivity.this.flushSettingsSave();
            }
        });
        return row;
    }


    /* JADX INFO: Access modifiers changed from: private */
    public void addSectionLabel(android.widget.LinearLayout content, java.lang.String title) {
        android.widget.TextView label = labelView(title, 13.0f, true);
        label.setTextColor(accentColor());
        android.widget.LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(18);
        params.bottomMargin = dp(4);
        content.addView(label, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addHint(android.widget.LinearLayout content, java.lang.String text) {
        android.widget.TextView hint = hintView(text);
        android.widget.LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(8);
        content.addView(hint, params);
    }

    private android.widget.TextView hintView(java.lang.String text) {
        android.widget.TextView view = labelView(text, 12.0f, false);
        view.setTextColor(textSecondaryColor());
        view.setLineSpacing(dp(2), 1.0f);
        return view;
    }

    private android.widget.TextView labelView(java.lang.String str, float f, boolean z) {
        android.widget.TextView textView = new android.widget.TextView(this);
        textView.setText(str);
        textView.setTextSize(f);
        textView.setTextColor(textPrimaryColor());
        textView.setTypeface(android.graphics.Typeface.DEFAULT, z ? Typeface.BOLD : Typeface.NORMAL);
        return textView;
    }

    private android.widget.LinearLayout card() {
        android.widget.LinearLayout card = new android.widget.LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(surfaceColor(), dp(18)));
        card.setElevation(dp(1));
        return card;
    }

    private android.widget.LinearLayout addPreference(android.widget.LinearLayout linearLayout, java.lang.String title, java.lang.String summary, android.view.View.OnClickListener listener) {
        LinearLayout row = MiuixControls.preference(this, title, summary, listener);
        linearLayout.addView(row, matchWrap());
        return row;
    }

    private android.widget.LinearLayout addLegacyPreference(android.widget.LinearLayout linearLayout, java.lang.String title, java.lang.String summary, android.view.View.OnClickListener listener) {
        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setGravity(16);
        row.setMinimumHeight(dp(70));
        row.setPaddingRelative(dp(18), dp(8), dp(12), dp(8));
        android.widget.LinearLayout texts = new android.widget.LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(16);
        texts.addView(labelView(title, 16.0f, false), matchWrap());
        android.widget.TextView summaryView = labelView(summary, 12.0f, false);
        summaryView.setTextColor(textSecondaryColor());
        texts.addView(summaryView, matchWrap());
        row.addView(texts, new android.widget.LinearLayout.LayoutParams(0, dp(54), 1.0f));
        android.widget.TextView arrow = labelView("›", 28.0f, false);
        arrow.setTextColor(textSecondaryColor());
        arrow.setGravity(17);
        row.addView(arrow, new android.widget.LinearLayout.LayoutParams(dp(28), dp(54)));
        row.setContentDescription(title);
        row.setOnClickListener(listener);
        row.setTag(summaryView);
        linearLayout.addView(row, matchWrap());
        return row;
    }

    private void addDivider(android.widget.LinearLayout card) {
        android.view.View divider = new android.view.View(this);
        divider.setBackgroundColor(android.graphics.Color.parseColor(isNightMode() ? "#303034" : "#E9E9ED"));
        android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(-1, 1);
        params.leftMargin = dp(18);
        params.rightMargin = dp(18);
        card.addView(divider, params);
    }

    private android.view.View sectionTitle(java.lang.String text) {
        return MiuixControls.section(this, text);
    }

    private android.widget.TextView legacySectionTitle(java.lang.String text) {
        android.widget.TextView title = labelView(text, 14.0f, true);
        title.setTextColor(textSecondaryColor());
        title.setAllCaps(false);
        android.widget.LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(26);
        params.bottomMargin = dp(8);
        title.setLayoutParams(params);
        return title;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public android.widget.LinearLayout.LayoutParams matchWrap() {
        return new android.widget.LinearLayout.LayoutParams(-1, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public android.graphics.drawable.GradientDrawable rounded(int color, int radius) {
        android.graphics.drawable.GradientDrawable drawable = new android.graphics.drawable.GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private int pageColor() {
        if (isNightMode()) {
            return -16777216;
        }
        return android.graphics.Color.parseColor("#FFF5F5F7");
    }

    private int surfaceColor() {
        if (isNightMode()) {
            return android.graphics.Color.parseColor("#FF1C1C1E");
        }
        return -1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int inputColor() {
        return android.graphics.Color.parseColor(isNightMode() ? "#FF2C2C2E" : "#FFF0F0F2");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int textPrimaryColor() {
        return android.graphics.Color.parseColor(isNightMode() ? "#FFF5F5F7" : "#FF202124");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int textSecondaryColor() {
        return android.graphics.Color.parseColor(isNightMode() ? "#FFA7A7AD" : "#FF77777D");
    }

    private int accentColor() {
        return android.graphics.Color.parseColor(isNightMode() ? "#FF72A7FF" : "#FF3482FF");
    }

    private boolean isNightMode() {
        return (getResources().getConfiguration().uiMode & 48) == 32;
    }

    private String controlCenterApplicationSummary() {
        return getString(editorPage.applicationMessage(FusionActivationStatus.read(this)));
    }

    private void updateSettingsSummaries() {
        java.lang.String value;
        java.lang.String summary;
        if (this.fusionSettingsSummary == null || this.config == null) {
            return;
        }
        this.fusionSettingsSummary.setText(getString(R.string.language_fusion_summary, config.iconScale, config.strokeScale, config.wifiIcon ? getString(R.string.ui_main_bd598c6d89) : getString(R.string.ui_main_b07eaccec9)));
        this.layoutSettingsSummary.setText(getString(R.string.language_layout_summary, config.doubleRow ? getString(R.string.ui_main_d90efbc7b3) : getString(R.string.ui_main_2ae991695d), shortPosition(config.fusionSide, config.fusionRow), shortPosition(config.systemSide, config.systemRow), config.statusBarHeight));
        this.clockSettingsSummary.setText(getString(R.string.format_clock_summary,
                getString(this.config.customClock ? R.string.ui_main_471daad874 : R.string.ui_main_03e973a353),
                this.config.showWeather ? getString(R.string.ui_main_7eb2141d59) : ""));
        int enabled = 0;
        for (int metric = 0; metric < 3; metric++) {
            if (this.config.telemetry.enabled(metric)) {
                enabled++;
            }
        }
        this.telemetrySettingsSummary.setText(getResources().getQuantityString(
                R.plurals.language_telemetry_summary, enabled, enabled));
        if (this.controlCenterSummary != null) {
            ControlCenterConfig control = controlCenterSettings();
            ControlCenterLayoutPlan.Mode mode = currentControlGridPlan().mode(isCompactControlCenter());
            String modeName = isCompactControlCenter() ? getString(R.string.ui_control_page_compact_mode) : getString(R.string.ui_control_page_regular_mode);
            int hidden = 0;
            for (ControlCenterLayoutPlan.Item item : mode.items) {
                if (item.hidden || control.isHidden(item.firstSpec)) hidden++;
            }
            boolean pending = hasPendingControlCenterDraft();
            String applicationSummary = controlCenterApplicationSummary();
            boolean retryApplication = !pending && editorPage.canRetryApplication();
            controlCenterSummary.setText(getResources().getQuantityString(R.plurals.language_control_summary,
                    mode.columns, mode.columns, control.tileScale, control.cornerRadius, control.spacing));
            controlCenterCanvasSummary.setText(hidden > 0
                    ? getResources().getQuantityString(R.plurals.language_canvas_summary_hidden,
                            mode.columns, modeName, mode.columns, mode.items.size() - hidden, hidden)
                    : getResources().getQuantityString(R.plurals.language_canvas_summary,
                            mode.columns, modeName, mode.columns, mode.items.size()));
            controlCenterPublishHint.setText(controlCenterSaving ? getString(R.string.editor_saving)
                    : controlCenterSaveFailed ? getString(R.string.editor_save_failed)
                    : pending && !control.enabled
                    ? getString(R.string.ui_main_0e9fb13a08)
                    : pending ? getString(R.string.language_pending_mode, modeName)
                            : controlCenterSavedRevision > 0 ? applicationSummary
                            : getString(R.string.ui_main_f24b9091d8));
            controlCenterDraftHint.setVisibility(editorPage.draftFailed() ? View.VISIBLE : View.GONE);
            controlCenterDraftHint.setText(editorPage.draftRetrying()
                    ? R.string.editor_draft_retrying : R.string.editor_draft_failed);
            MiuixControls.buttonVisibility(controlCenterDraftRetryButton,
                    editorPage.draftFailed() && !editorPage.draftRetrying() ? View.VISIBLE : View.GONE);
            boolean previousUpdating = updating;
            updating = true;
            controlCenterEnabledSwitch.setChecked(control.enabled);
            updating = previousUpdating;
            controlCenterUndoButton.setEnabled(controlCenterSettingsPage.canUndo());
            controlCenterUndoButton.setAlpha(controlCenterUndoButton.isEnabled() ? 1f : 0.45f);
            controlCenterRedoButton.setEnabled(controlCenterSettingsPage.canRedo());
            controlCenterRedoButton.setAlpha(controlCenterRedoButton.isEnabled() ? 1f : 0.45f);
            if (this.controlCenterPushButton != null) {
                this.controlCenterPushButton.setText(controlCenterSaving ? getString(R.string.editor_saving)
                        : pending ? getString(R.string.ui_main_d22d87b4bd) : retryApplication ? getString(R.string.editor_apply_retry) : getString(R.string.ui_main_70870457f5));
                this.controlCenterPushButton.setEnabled((pending || retryApplication) && !controlCenterSaving);
                this.controlCenterPushButton.setAlpha((pending || retryApplication) && !controlCenterSaving ? 1f : 0.5f);
            }
        }
        refreshControlCenterPreview();
        if (this.notificationClockSummary != null) {
            this.notificationClockSummary.setText(this.config.notificationClock.enabled ? getString(R.string.language_notification_pattern, config.notificationClock.combinedPattern().replace('\n', ' ')) : getString(R.string.ui_main_a42059d828));
        }
        if (this.notificationListSummary != null) {
            this.notificationListSummary.setText(getString(R.string.language_notification_offset, config.notificationClock.listOffsetYDp));
        }
        if (this.notificationTimePreview != null) {
            com.xtjm.fusionstatusbar.NotificationClockConfig setting = this.config.notificationClock;
            int previewTimeSp = (!setting.enabled || setting.sizeSp == 0) ? 52 : setting.sizeSp;
            java.lang.String pattern = setting.combinedPattern();
            if (setting.enabled) {
                java.util.Date now = new java.util.Date();
                com.xtjm.fusionstatusbar.ClockTextFormatter.LunarFields lunar = com.xtjm.fusionstatusbar.ClockTextFormatter.needsLunar(pattern) ? com.xtjm.fusionstatusbar.ChineseClockFields.forDate(now) : com.xtjm.fusionstatusbar.ClockTextFormatter.LunarFields.EMPTY;
                value = com.xtjm.fusionstatusbar.ClockTextFormatter.format(now, java.util.Locale.getDefault(), pattern, false, "", lunar);
            } else {
                value = new java.text.SimpleDateFormat("HH:mm\nMM/dd E", java.util.Locale.CHINA).format(new java.util.Date());
            }
            java.lang.String previewText = value == null ? "--:--" : value;
            this.notificationTimePreview.setText(styleNotificationPreview(previewText, setting.dateSizeSp, setting.timeCentered, setting.dateCentered));
            this.notificationTimePreview.setSingleLine(false);
            this.notificationTimePreview.setMaxLines(2);
            this.notificationTimePreview.setGravity(17);
            this.notificationTimePreview.setAutoSizeTextTypeUniformWithConfiguration(18, previewTimeSp, 1, 2);
            this.notificationTimePreview.setTranslationY(dp(setting.enabled ? setting.offsetYDp : 0));
            int timeOffset = setting.enabled ? java.lang.Math.max(0, setting.offsetYDp) : 0;
            android.view.ViewGroup.LayoutParams previewParams = this.notificationPreview.getLayoutParams();
            android.widget.LinearLayout.LayoutParams listParams = (android.widget.LinearLayout.LayoutParams) this.notificationListPreview.getLayoutParams();
            int listMargin = dp(setting.listOffsetYDp);
            if (listParams.topMargin != listMargin) {
                listParams.topMargin = listMargin;
                this.notificationListPreview.setLayoutParams(listParams);
            }
            int lines = pattern.indexOf(10) < 0 ? 1 : 2;
            int textHeight = java.lang.Math.round(previewTimeSp * getResources().getDisplayMetrics().scaledDensity * 1.35f * lines);
            int height2 = java.lang.Math.max(dp(212), dp((timeOffset * 2) + 60) + textHeight) + listMargin;
            if (previewParams.height != height2) {
                previewParams.height = height2;
                this.notificationPreview.setLayoutParams(previewParams);
            }
        }
    }

    private java.lang.String shortPosition(int side, int row) {
        return getString(side == 0
                ? row == 0 ? R.string.language_position_left_top : R.string.language_position_left_bottom
                : row == 0 ? R.string.language_position_right_top : R.string.language_position_right_bottom);
    }

    private java.lang.CharSequence styleNotificationPreview(java.lang.String text, int dateSizeSp, boolean timeCentered, boolean dateCentered) {
        int newline = text.indexOf(10);
        android.text.SpannableString styled = new android.text.SpannableString(text);
        int firstEnd = newline < 0 ? text.length() : newline + 1;
        styled.setSpan(new android.text.style.AlignmentSpan.Standard(timeCentered ? android.text.Layout.Alignment.ALIGN_CENTER : android.text.Layout.Alignment.ALIGN_NORMAL), 0, firstEnd, 33);
        if (newline >= 0 && newline + 1 < text.length()) {
            styled.setSpan(new android.text.style.AlignmentSpan.Standard(dateCentered ? android.text.Layout.Alignment.ALIGN_CENTER : android.text.Layout.Alignment.ALIGN_NORMAL), newline + 1, text.length(), 33);
            int size = dateSizeSp > 0 ? dateSizeSp : 16;
            int pixels = java.lang.Math.max(1, java.lang.Math.round(size * getResources().getDisplayMetrics().scaledDensity));
            styled.setSpan(new android.text.style.AbsoluteSizeSpan(pixels, false), newline + 1, text.length(), 33);
        }
        return styled;
    }

    private void chooseLogDestination() {
        boolean[] selected = {false, false, false};
        utilitySheets().options(getString(R.string.export_logs_options_title),
                getString(R.string.export_logs_options_summary), new String[] {
                    getString(R.string.export_logs_full_logcat), getString(R.string.export_logs_dmesg),
                    getString(R.string.export_logs_lsposed)
                }, selected, getString(R.string.export_logs), () -> {
                    pendingDiagnosticOptions = new DiagnosticLogExporter.ExportOptions(
                            selected[0], selected[1], selected[2]);
                    openLogDestinationPicker();
                    return true;
                });
    }

    private void openLogDestinationPicker() {
        android.content.Intent intent = new android.content.Intent("android.intent.action.CREATE_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("application/zip");
        java.lang.String timestamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(new java.util.Date());
        intent.putExtra("android.intent.extra.TITLE", "fusion-statusbar-logs-" + timestamp + ".zip");
        try {
            startActivityForResult(intent, REQUEST_EXPORT_LOGS);
        } catch (java.lang.RuntimeException error) {
            ModuleLog.e("FusionStatusBar", "Could not open log export picker", error);
            android.widget.Toast.makeText(this, com.xtjm.fusionstatusbar.R.string.export_logs_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (!settingsLoaded && requestCode != REQUEST_EXPORT_LOGS && startupCoordinator != null
                && startupCoordinator.deferActivityResult(requestCode, resultCode, data)) return;
        if (backupController().onActivityResult(requestCode, resultCode, data)) return;
        if (requestCode != REQUEST_EXPORT_LOGS || resultCode != -1 || data == null || data.getData() == null) {
            return;
        }
        final android.net.Uri destination = data.getData();
        final android.widget.Button button = (android.widget.Button) findViewById(com.xtjm.fusionstatusbar.R.id.export_logs_button);
        final DiagnosticLogExporter.ExportOptions options = pendingDiagnosticOptions;
        final java.util.concurrent.atomic.AtomicBoolean cancellation =
                new java.util.concurrent.atomic.AtomicBoolean();
        diagnosticExportCancellation = cancellation;
        button.setEnabled(false);
        button.setText(com.xtjm.fusionstatusbar.R.string.exporting_logs);
        diagnosticExportDialog = utilitySheets().progress(getString(R.string.exporting_logs),
                getString(R.string.export_logs_cancel_note), getString(R.string.export_logs_cancel),
                () -> cancellation.set(true));
        new java.lang.Thread(new java.lang.Runnable() { // from class: com.xtjm.fusionstatusbar.MainActivity.107
            @Override // java.lang.Runnable
            public final void run() {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onActivityResult$82(
                        destination, button, options, cancellation);
            }
        }, "fusion-export-logs").start();
    }

    public void lambda$onActivityResult$82(android.net.Uri destination, final android.widget.Button button,
            DiagnosticLogExporter.ExportOptions options,
            java.util.concurrent.atomic.AtomicBoolean cancellation) {
        int result = com.xtjm.fusionstatusbar.R.string.export_logs_success;
        try {
            com.xtjm.fusionstatusbar.DiagnosticLogExporter.export(getApplicationContext(), destination,
                    options, cancellation::get);
        } catch (com.xtjm.fusionstatusbar.DiagnosticLogExporter.ExportCancelledException error) {
            result = com.xtjm.fusionstatusbar.R.string.export_logs_cancelled;
        } catch (com.xtjm.fusionstatusbar.DiagnosticLogExporter.NoLogsException error) {
            result = com.xtjm.fusionstatusbar.R.string.export_logs_empty;
            ModuleLog.w("FusionStatusBar", "No matching logs to export", error);
        } catch (com.xtjm.fusionstatusbar.DiagnosticLogExporter.RootUnavailableException error2) {
            result = com.xtjm.fusionstatusbar.R.string.export_logs_root_failed;
            ModuleLog.e("FusionStatusBar", "Root log export failed", error2);
        } catch (java.io.IOException | java.lang.SecurityException error3) {
            result = com.xtjm.fusionstatusbar.R.string.export_logs_save_failed;
            ModuleLog.e("FusionStatusBar", "Could not save diagnostic logs", error3);
        }
        if (result != com.xtjm.fusionstatusbar.R.string.export_logs_success) {
            try {
                android.provider.DocumentsContract.deleteDocument(getContentResolver(), destination);
            } catch (java.lang.Exception e) {
            }
        }
        final int message = result;
        runOnUiThread(new java.lang.Runnable() { // from class: com.xtjm.fusionstatusbar.MainActivity.108
            @Override // java.lang.Runnable
            public final void run() {
                if (diagnosticExportDialog != null && diagnosticExportDialog.isShowing())
                    diagnosticExportDialog.dismiss();
                diagnosticExportDialog = null;
                diagnosticExportCancellation = null;
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$onActivityResult$81(button, message);
            }
        });
    }

    public void lambda$onActivityResult$81(android.widget.Button button, int message) {
        button.setEnabled(true);
        button.setText(com.xtjm.fusionstatusbar.R.string.export_logs);
        android.widget.Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void bindScale(int seekId, int valueId, final com.xtjm.fusionstatusbar.MainActivity.ScaleUpdate update) {
        android.widget.SeekBar seek = (android.widget.SeekBar) findViewById(seekId);
        final android.widget.TextView value = (android.widget.TextView) findViewById(valueId);
        seek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.109
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                int scale = progress + 50;
                value.setText(getString(R.string.format_percent, scale));
                if (fromUser && !com.xtjm.fusionstatusbar.MainActivity.this.updating) {
                    com.xtjm.fusionstatusbar.MainActivity.this.update(update.apply(scale));
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(android.widget.SeekBar bar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(android.widget.SeekBar bar) {
            }
        });
    }

    private void bindSpanOffset(int seekId, int valueId, final boolean horizontal) {
        android.widget.SeekBar seek = (android.widget.SeekBar) findViewById(seekId);
        final android.widget.TextView value = (android.widget.TextView) findViewById(valueId);
        seek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.110
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                int offset = progress - (bar.getMax() / 2);
                value.setText(com.xtjm.fusionstatusbar.MainActivity.this.spanOffsetLabel(horizontal, offset));
                if (fromUser && !com.xtjm.fusionstatusbar.MainActivity.this.updating) {
                    com.xtjm.fusionstatusbar.MainActivity.this.config = horizontal ? com.xtjm.fusionstatusbar.MainActivity.this.config.withSpanOffsetX(offset) : com.xtjm.fusionstatusbar.MainActivity.this.config.withSpanOffsetY(offset);
                    com.xtjm.fusionstatusbar.MainActivity.this.updatePreviewLayout();
                    com.xtjm.fusionstatusbar.MainActivity.this.scheduleSettingsSave();
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(android.widget.SeekBar bar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(android.widget.SeekBar bar) {
                com.xtjm.fusionstatusbar.MainActivity.this.flushSettingsSave();
            }
        });
    }

    private void bindTelemetryControls() {
        android.widget.LinearLayout linearLayout = (android.widget.LinearLayout) findViewById(com.xtjm.fusionstatusbar.R.id.telemetry_controls);
        java.lang.String[] positions = getResources().getStringArray(com.xtjm.fusionstatusbar.R.array.telemetry_positions);
        for (int metric = 0; metric < 3; metric++) {
            final int index = metric;
            android.widget.LinearLayout row = new android.widget.LinearLayout(this);
            row.setGravity(16);
            row.setMinimumHeight(dp(48));
            android.widget.Switch toggle = new android.widget.Switch(this);
            toggle.setText(TELEMETRY_TITLES[metric]);
            row.addView(toggle, new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
            final SettingsChoiceSelector position = new SettingsChoiceSelector(this,
                    getString(com.xtjm.fusionstatusbar.R.string.telemetry_position_description,
                            new java.lang.Object[]{getString(TELEMETRY_TITLES[metric])}), positions,
                    config.telemetry.position(metric), inputColor(), textPrimaryColor(), textSecondaryColor(),
                    accentColor(), selected -> {
                        if (!MainActivity.this.updating && selected != MainActivity.this.config.telemetry.position(index)) {
                            MainActivity.this.update(MainActivity.this.config.withTelemetry(
                                    MainActivity.this.config.telemetry.withPosition(index, selected)));
                        }
                    });
            row.addView(position, new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout.addView(row);
            this.telemetrySwitches[metric] = toggle;
            this.telemetryPositions[metric] = position;
            toggle.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.111
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                    com.xtjm.fusionstatusbar.MainActivity.this.lambda$bindTelemetryControls$83(index, compoundButton, z);
                }
            });
        }
        int metric2 = com.xtjm.fusionstatusbar.R.id.dual_speed_switch;
        ((android.widget.Switch) findViewById(metric2)).setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.113
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$bindTelemetryControls$84(compoundButton, z);
            }
        });
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.current_ma_switch)).setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.114
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$bindTelemetryControls$85(compoundButton, z);
            }
        });
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.current_positive_switch)).setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.115
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.CompoundButton compoundButton, boolean z) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$bindTelemetryControls$86(compoundButton, z);
            }
        });
        android.widget.SeekBar textSize = (android.widget.SeekBar) findViewById(com.xtjm.fusionstatusbar.R.id.telemetry_size_seek);
        textSize.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.116
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                int size = progress + 5;
                ((android.widget.TextView) com.xtjm.fusionstatusbar.MainActivity.this.findViewById(com.xtjm.fusionstatusbar.R.id.telemetry_size_label)).setText(com.xtjm.fusionstatusbar.MainActivity.this.getString(com.xtjm.fusionstatusbar.R.string.telemetry_size_value, new java.lang.Object[]{java.lang.Integer.valueOf(size)}));
                if (fromUser && !com.xtjm.fusionstatusbar.MainActivity.this.updating) {
                    com.xtjm.fusionstatusbar.MainActivity.this.update(com.xtjm.fusionstatusbar.MainActivity.this.config.withTelemetry(com.xtjm.fusionstatusbar.MainActivity.this.config.telemetry.withTextSize(size)));
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(android.widget.SeekBar bar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(android.widget.SeekBar bar) {
            }
        });
    }

    public void lambda$bindTelemetryControls$83(int index, android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withTelemetry(this.config.telemetry.withEnabled(index, checked)));
        }
    }

    public void lambda$bindTelemetryControls$84(android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withTelemetry(this.config.telemetry.withDualSpeed(checked)));
        }
    }

    public void lambda$bindTelemetryControls$85(android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withTelemetry(this.config.telemetry.withCurrentInMilliamps(checked)));
        }
    }

    public void lambda$bindTelemetryControls$86(android.widget.CompoundButton button, boolean checked) {
        if (!this.updating) {
            update(this.config.withTelemetry(this.config.telemetry.withCurrentPositive(checked)));
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        resumed = false;
        controlCenterAppTilesReady = null;
        persistEditorSession();
        suppressEditorSelection = true;
        if (controlCenterWallpaperWorkspace != null) controlCenterWallpaperWorkspace.close();
        flushSettingsSave();
        this.saveHandler.removeCallbacks(this.controlCenterPreviewPoll);
        if (this.activationObserver != null) {
            getContentResolver().unregisterContentObserver(this.activationObserver);
            this.activationObserver = null;
        }
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (runtimeConfigExchange != null) {
            try { runtimeConfigExchange.close(); }
            catch (Exception error) {
                ModuleLog.w("FusionStatusBar", "settings config exchange release failed", error);
            }
            runtimeConfigExchange = null;
        }
        if (utilitySheets != null) utilitySheets.close();
        if (desktopSettingsPage != null) desktopSettingsPage.close();
        if (diagnosticExportCancellation != null) diagnosticExportCancellation.set(true);
        if (diagnosticExportDialog != null && diagnosticExportDialog.isShowing())
            diagnosticExportDialog.dismiss();
        diagnosticExportDialog = null;
        cancelPendingSystemUiRestart();
        suppressEditorSelection = true;
        if (settingsDialogs != null) settingsDialogs.close();
        if (backupController != null) backupController.close();
        if (presetController != null) presetController.close();
        if (startupCoordinator != null) startupCoordinator.close();
        persistEditorSession();
        if (configSession != null) configSession.close();
        if (editorPage != null) editorPage.close();
        if (controlCenterActualPreview != null) controlCenterActualPreview.clearPreview();
        if (previewLoader != null) previewLoader.close();
        saveHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (controlCenterWallpaperWorkspace != null && controlCenterWallpaperWorkspace.close()) return;
        super.onBackPressed();
    }

    public void scheduleSettingsSave() {
        this.pendingSettingsSave = true;
        this.saveHandler.removeCallbacks(this.saveSettings);
        this.saveHandler.postDelayed(this.saveSettings, 350L);
    }

    public void flushSettingsSave() {
        if (this.pendingSettingsSave) {
            this.saveHandler.removeCallbacks(this.saveSettings);
            this.saveSettings.run();
        }
    }

    public java.lang.String spanOffsetLabel(boolean horizontal, int offset) {
        int direction;
        if (offset == 0) {
            return getString(com.xtjm.fusionstatusbar.R.string.span_offset_center);
        }
        if (horizontal) {
            direction = offset < 0 ? com.xtjm.fusionstatusbar.R.string.span_offset_left : com.xtjm.fusionstatusbar.R.string.span_offset_right;
        } else {
            direction = offset < 0 ? com.xtjm.fusionstatusbar.R.string.span_offset_up : com.xtjm.fusionstatusbar.R.string.span_offset_down;
        }
        return getString(direction, new java.lang.Object[]{java.lang.Integer.valueOf(java.lang.Math.abs(offset))});
    }

    private void bindPosition(int sideGroupId, int rowGroupId, final int element) {
        android.widget.RadioGroup side = (android.widget.RadioGroup) findViewById(sideGroupId);
        android.widget.RadioGroup row = (android.widget.RadioGroup) findViewById(rowGroupId);
        side.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.117
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.RadioGroup radioGroup, int i) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$bindPosition$87(element, radioGroup, i);
            }
        });
        row.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() { // from class: com.xtjm.fusionstatusbar.MainActivity.118
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public final void onCheckedChanged(android.widget.RadioGroup radioGroup, int i) {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$bindPosition$88(element, radioGroup, i);
            }
        });
    }

    public void lambda$bindPosition$87(int element, android.widget.RadioGroup group, int checkedId) {
        if (!this.updating) {
            com.xtjm.fusionstatusbar.FusionConfig next = this.config.withElementPosition(element, checkedId == leftId(element) ? 0 : 1, getPositionRow(this.config, element));
            update(next);
        }
    }

    public void lambda$bindPosition$88(int element, android.widget.RadioGroup group, int checkedId) {
        if (!this.updating) {
            com.xtjm.fusionstatusbar.FusionConfig next = this.config.withElementPosition(element, getPositionSide(this.config, element), checkedId == topId(element) ? 0 : 1);
            update(next);
        }
    }

    FusionConfig sceneBase() { return config; }

    private void showSceneRules(View anchor) { SceneEditor.rules(this); }
    private void showStatusGestures(View anchor) { SceneEditor.gestures(this); }

    public void update(com.xtjm.fusionstatusbar.FusionConfig next) {
        if (configRestoring) return;
        this.saveHandler.removeCallbacks(this.saveSettings);
        this.pendingSettingsSave = false;
        this.config = next;
        scheduleSettingsSave();
        this.preview.setPreviewConfig(this.config);
        if (this.previewBackdrop != null) {
            this.previewBackdrop.setDisplayConfig(this.config);
        }
        applyControls();
    }

    private void confirmResetSettings() {
        utilitySheets().confirm(getString(R.string.reset_settings), getString(R.string.ui_main_bfb8c272a5),
                getString(R.string.backup_restore), () -> { lambda$confirmResetSettings$89(null, 0); return true; });
    }

    MiuixSheetHost utilitySheets() {
        if (utilitySheets == null) utilitySheets = new MiuixSheetHost(this);
        return utilitySheets;
    }

    public void lambda$confirmResetSettings$89(android.content.DialogInterface dialog, int which) {
        com.xtjm.fusionstatusbar.FusionConfig defaults = com.xtjm.fusionstatusbar.FusionConfig.defaults();
        update(defaults.withControlCenter(config.controlCenter));
    }

    private void refreshPreview() {
        if (this.preview == null) {
            return;
        }
        this.preview.showSample(91, this.previewWifi, this.previewWifi ? "" : "5G", 4, 3, -1);
        if (this.config != null) {
            this.preview.setPreviewConfig(this.config);
        }
    }

    private void applyControls() {
        this.updating = true;
        setScale(com.xtjm.fusionstatusbar.R.id.icon_size_seek, com.xtjm.fusionstatusbar.R.id.icon_size_value, this.config.iconScale);
        setScale(com.xtjm.fusionstatusbar.R.id.stroke_size_seek, com.xtjm.fusionstatusbar.R.id.stroke_size_value, this.config.strokeScale);
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.custom_clock_switch)).setChecked(this.config.customClock);
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.show_weather_switch)).setChecked(this.config.showWeather);
        hideGestureLineSwitch.setChecked(config.hideGestureLine);
        android.widget.EditText clockFormatInput = (android.widget.EditText) findViewById(com.xtjm.fusionstatusbar.R.id.clock_format_input);
        if (!clockFormatInput.getText().toString().equals(this.config.clockPattern)) {
            clockFormatInput.setText(this.config.clockPattern);
        }
        clockFormatInput.setEnabled(this.config.customClock);
        findViewById(com.xtjm.fusionstatusbar.R.id.clock_format_label).setEnabled(this.config.customClock);
        findViewById(com.xtjm.fusionstatusbar.R.id.clock_format_error).setVisibility(View.GONE);
        for (int metric = 0; metric < 3; metric++) {
            this.telemetrySwitches[metric].setChecked(this.config.telemetry.enabled(metric));
            this.telemetryPositions[metric].setSelection(this.config.telemetry.position(metric));
            this.telemetryPositions[metric].setEnabled(this.config.telemetry.enabled(metric));
        }
        int metric2 = com.xtjm.fusionstatusbar.R.id.dual_speed_switch;
        ((android.widget.Switch) findViewById(metric2)).setChecked(this.config.telemetry.dualSpeed);
        findViewById(com.xtjm.fusionstatusbar.R.id.dual_speed_switch).setEnabled(this.config.telemetry.enabled(2));
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.current_ma_switch)).setChecked(this.config.telemetry.currentInMilliamps);
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.current_positive_switch)).setChecked(this.config.telemetry.currentPositive);
        findViewById(com.xtjm.fusionstatusbar.R.id.current_ma_switch).setEnabled(this.config.telemetry.enabled(1));
        findViewById(com.xtjm.fusionstatusbar.R.id.current_positive_switch).setEnabled(this.config.telemetry.enabled(1));
        ((android.widget.SeekBar) findViewById(com.xtjm.fusionstatusbar.R.id.telemetry_size_seek)).setProgress(this.config.telemetry.textSizeSp - 5);
        ((android.widget.TextView) findViewById(com.xtjm.fusionstatusbar.R.id.telemetry_size_label)).setText(getString(com.xtjm.fusionstatusbar.R.string.telemetry_size_value, new java.lang.Object[]{java.lang.Integer.valueOf(this.config.telemetry.textSizeSp)}));
        setSpanOffset(com.xtjm.fusionstatusbar.R.id.span_horizontal_seek, com.xtjm.fusionstatusbar.R.id.span_horizontal_value, this.config.spanOffsetX, 24, true);
        setSpanOffset(com.xtjm.fusionstatusbar.R.id.span_vertical_seek, com.xtjm.fusionstatusbar.R.id.span_vertical_value, this.config.spanOffsetY, 24, false);
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.double_row_switch)).setChecked(this.config.doubleRow);
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.span_rows_switch)).setChecked(this.config.spanRows);
        ((android.widget.Switch) findViewById(com.xtjm.fusionstatusbar.R.id.wifi_icon_switch)).setChecked(this.config.wifiIcon);
        findViewById(com.xtjm.fusionstatusbar.R.id.span_rows_switch).setEnabled(this.config.doubleRow);
        setChildrenEnabled((android.view.ViewGroup) findViewById(com.xtjm.fusionstatusbar.R.id.span_position_controls), this.config.doubleRow && this.config.spanRows);
        findViewById(com.xtjm.fusionstatusbar.R.id.wifi_icon_switch).setEnabled(true);
        ((android.widget.RadioGroup) findViewById(com.xtjm.fusionstatusbar.R.id.clock_side)).check(this.config.clockSide == 0 ? com.xtjm.fusionstatusbar.R.id.clock_left : com.xtjm.fusionstatusbar.R.id.clock_right);
        ((android.widget.RadioGroup) findViewById(com.xtjm.fusionstatusbar.R.id.clock_row)).check(this.config.clockRow == 0 ? com.xtjm.fusionstatusbar.R.id.clock_row_top : com.xtjm.fusionstatusbar.R.id.clock_row_bottom);
        ((android.widget.RadioGroup) findViewById(com.xtjm.fusionstatusbar.R.id.notification_side)).check(this.config.notificationSide == 0 ? com.xtjm.fusionstatusbar.R.id.notification_left : com.xtjm.fusionstatusbar.R.id.notification_right);
        ((android.widget.RadioGroup) findViewById(com.xtjm.fusionstatusbar.R.id.notification_row)).check(this.config.notificationRow == 0 ? com.xtjm.fusionstatusbar.R.id.notification_row_top : com.xtjm.fusionstatusbar.R.id.notification_row_bottom);
        ((android.widget.RadioGroup) findViewById(com.xtjm.fusionstatusbar.R.id.system_side)).check(this.config.systemSide == 0 ? com.xtjm.fusionstatusbar.R.id.system_left : com.xtjm.fusionstatusbar.R.id.system_right);
        ((android.widget.RadioGroup) findViewById(com.xtjm.fusionstatusbar.R.id.system_row)).check(this.config.systemRow == 0 ? com.xtjm.fusionstatusbar.R.id.system_row_top : com.xtjm.fusionstatusbar.R.id.system_row_bottom);
        ((android.widget.SeekBar) findViewById(com.xtjm.fusionstatusbar.R.id.statusbar_height_seek)).setProgress(this.config.statusBarHeight - 32);
        ((android.widget.TextView) findViewById(com.xtjm.fusionstatusbar.R.id.statusbar_height_label)).setText(getString(com.xtjm.fusionstatusbar.R.string.statusbar_height_value, new java.lang.Object[]{java.lang.Integer.valueOf(this.config.statusBarHeight)}));
        findViewById(com.xtjm.fusionstatusbar.R.id.element_position_controls).setEnabled(this.config.doubleRow);
        setChildrenEnabled((android.view.ViewGroup) findViewById(com.xtjm.fusionstatusbar.R.id.element_position_controls), this.config.doubleRow);
        this.updating = false;
        if (this.previewBackdrop != null) {
            this.previewBackdrop.setDisplayConfig(this.config);
        }
        updatePreviewLayout();
        updatePreviewElements();
        updateSettingsSummaries();
    }

    private void setScale(int seekId, int valueId, int scale) {
        ((android.widget.SeekBar) findViewById(seekId)).setProgress(scale - 50);
        ((android.widget.TextView) findViewById(valueId)).setText(getString(R.string.format_percent, scale));
    }

    private void setSpanOffset(int seekId, int valueId, int offset, int limit, boolean horizontal) {
        android.widget.SeekBar seek = (android.widget.SeekBar) findViewById(seekId);
        seek.setMax(limit * 2);
        int shown = java.lang.Math.max(-limit, java.lang.Math.min(limit, offset));
        seek.setProgress(shown + limit);
        ((android.widget.TextView) findViewById(valueId)).setText(spanOffsetLabel(horizontal, shown));
    }

    public void updatePreviewLayout() {
        android.widget.FrameLayout.LayoutParams iconParams;
        int i;
        if (this.preview == null) {
            return;
        }
        com.xtjm.fusionstatusbar.StatusBarLayoutPlan plan = com.xtjm.fusionstatusbar.StatusBarLayoutPlan.from(this.config);
        android.view.View frame = findViewById(com.xtjm.fusionstatusbar.R.id.preview_frame);
        android.view.ViewGroup.LayoutParams frameParams = frame.getLayoutParams();
        int previewHeight = this.config.doubleRow ? java.lang.Math.max(180, java.lang.Math.min(this.config.statusBarHeight + 20, 280)) : 180;
        frameParams.height = dp(previewHeight);
        frame.setLayoutParams(frameParams);
        if (this.preview.getLayoutParams() instanceof android.widget.FrameLayout.LayoutParams) {
            iconParams = (android.widget.FrameLayout.LayoutParams) this.preview.getLayoutParams();
        } else {
            iconParams = new android.widget.FrameLayout.LayoutParams(-2, -2);
        }
        if (this.config.doubleRow) {
            int rowHeight = java.lang.Math.max(1, this.config.statusBarHeight / 2);
            int available = plan.spanFusion ? this.config.statusBarHeight : rowHeight;
            int iconHeight = com.xtjm.fusionstatusbar.FusionIconPlacement.iconHeight(available, this.config.iconScale);
            iconParams.height = dp(iconHeight);
            iconParams.gravity = (plan.fusionSide == 0 ? 8388611 : 8388613) | 48;
            if (plan.spanFusion) {
                i = (this.config.statusBarHeight - iconHeight) / 2;
            } else {
                int i2 = plan.fusionRow;
                i = (i2 * rowHeight) + ((rowHeight - iconHeight) / 2);
            }
            iconParams.topMargin = dp(i);
            iconParams.leftMargin = dp(8);
            iconParams.rightMargin = dp(8);
        } else {
            iconParams.height = dp(java.lang.Math.round((this.config.iconScale * 120.0f) / 100.0f));
            iconParams.gravity = 17;
            iconParams.topMargin = 0;
            iconParams.leftMargin = 0;
            iconParams.rightMargin = 0;
        }
        this.preview.setLayoutParams(iconParams);
        boolean spanning = plan.spanFusion;
        this.preview.setTranslationX(spanning ? dp(this.config.spanOffsetX) : 0.0f);
        this.preview.setTranslationY(spanning ? dp(this.config.spanOffsetY) : 0.0f);
    }

    public void updatePreviewElements() {
        android.view.View view;
        java.lang.String appendWeather;
        java.lang.String str;
        android.view.View view2;
        android.view.View view3;
        boolean z;
        int[][] iArr13;
        int[] iArr2;
        android.view.View view4;
        int[] iArr3;
        int i;
        int i15;
        int[] iArr4;
        java.lang.String str2;
        android.view.View view5;
        int dp4;
        java.lang.String str3;
        int i6;
        android.widget.FrameLayout frameLayout;
        int naturalWidth;
        int i2;
        com.xtjm.fusionstatusbar.MainActivity mainActivity = this;
        android.widget.FrameLayout frameLayout2 = (android.widget.FrameLayout) mainActivity.findViewById(com.xtjm.fusionstatusbar.R.id.preview_frame);
        if (frameLayout2 == null) {
            return;
        }
        com.xtjm.fusionstatusbar.StatusBarLayoutPlan from = com.xtjm.fusionstatusbar.StatusBarLayoutPlan.from(mainActivity.config);
        android.view.View findViewWithTag = frameLayout2.findViewWithTag("preview-clock");
        android.view.View findViewWithTag2 = frameLayout2.findViewWithTag("preview-notifications");
        android.view.View findViewWithTag3 = frameLayout2.findViewWithTag("preview-system");
        if (findViewWithTag == null) {
            android.widget.TextView textView = new android.widget.TextView(mainActivity);
            textView.setTag("preview-clock");
            textView.setTextColor(-1);
            textView.setTextSize(12.0f);
            frameLayout2.addView(textView);
            view = textView;
        } else {
            view = findViewWithTag;
        }
        java.util.Date date = new java.util.Date();
        java.lang.String format = android.text.format.DateFormat.getTimeFormat(this).format(date);
        java.lang.String string = mainActivity.getString(com.xtjm.fusionstatusbar.R.string.preview_weather_sample);
        com.xtjm.fusionstatusbar.ClockTextFormatter.LunarFields forDate = (mainActivity.config.customClock && com.xtjm.fusionstatusbar.ClockTextFormatter.needsLunar(mainActivity.config.clockPattern)) ? com.xtjm.fusionstatusbar.ChineseClockFields.forDate(date) : com.xtjm.fusionstatusbar.ClockTextFormatter.LunarFields.EMPTY;
        if (mainActivity.config.customClock) {
            java.lang.String appendWeather2 = com.xtjm.fusionstatusbar.ClockTextFormatter.format(date, java.util.Locale.getDefault(), mainActivity.config.clockPattern, mainActivity.config.showWeather, string, forDate);
            appendWeather = appendWeather2;
            str = string;
        } else {
            appendWeather = com.xtjm.fusionstatusbar.ClockTextFormatter.appendWeather(format, mainActivity.config.showWeather, string);
            str = string;
        }
        ((android.widget.TextView) view).setText(appendWeather == null ? format : appendWeather);
        if (findViewWithTag2 == null) {
            android.widget.TextView textView2 = new android.widget.TextView(mainActivity);
            textView2.setTag("preview-notifications");
            textView2.setText("●  ●  ●");
            textView2.setTextColor(-1);
            textView2.setTextSize(9.0f);
            frameLayout2.addView(textView2);
            view2 = textView2;
        } else {
            view2 = findViewWithTag2;
        }
        ((android.widget.TextView) view2).setTextSize((mainActivity.config.notificationIconScale * 9.0f) / 100.0f);
        if (findViewWithTag3 == null) {
            android.widget.TextView textView3 = new android.widget.TextView(mainActivity);
            textView3.setTag("preview-system");
            textView3.setText("◉  ◉");
            textView3.setTextColor(-1);
            textView3.setTextSize(10.0f);
            frameLayout2.addView(textView3);
            view3 = textView3;
        } else {
            view3 = findViewWithTag3;
        }
        ((android.widget.TextView) view3).setTextSize((mainActivity.config.systemIconScale * 10.0f) / 100.0f);
        int width = frameLayout2.getWidth() > 0 ? frameLayout2.getWidth() : getResources().getDisplayMetrics().widthPixels - mainActivity.dp(48);
        int max = java.lang.Math.max(mainActivity.dp(80), (width / 2) - mainActivity.dp(12));
        int[][] iArr5 = (int[][]) java.lang.reflect.Array.newInstance((java.lang.Class<?>) java.lang.Integer.TYPE, 2, 2);
        if (!from.doubleRow) {
            z = true;
        } else {
            if (from.spanFusion) {
                i2 = mainActivity.config.statusBarHeight;
            } else {
                i2 = mainActivity.config.statusBarHeight / 2;
            }
            int dp = mainActivity.dp(java.lang.Math.max(1, java.lang.Math.round((com.xtjm.fusionstatusbar.FusionIconPlacement.iconHeight(i2, mainActivity.config.iconScale) * 271.0f) / 282.0f)));
            int dp2 = from.spanFusion ? mainActivity.dp(mainActivity.config.spanOffsetX) : 0;
            int dp3 = dp + mainActivity.dp(8) + (from.fusionSide == 0 ? java.lang.Math.max(0, dp2) : java.lang.Math.max(0, -dp2));
            int[] iArr6 = iArr5[from.fusionSide];
            int i3 = from.spanFusion ? 0 : from.fusionRow;
            iArr6[i3] = iArr6[i3] + dp3;
            if (!from.spanFusion) {
                z = true;
            } else {
                int[] iArr7 = iArr5[from.fusionSide];
                z = true;
                iArr7[1] = iArr7[1] + dp3;
            }
        }
        java.lang.String str4 = format;
        applyPreviewPosition(view, from.clockSide, from.clockRow, max, iArr5, false);
        android.widget.TextView notificationPreview = (android.widget.TextView) view2;
        notificationPreview.setText(mainActivity.config.telemetry.adaptive.fold()
                ? StatusNotificationOverflow.preview(
                        max - iArr5[from.notificationSide][from.notificationRow] - mainActivity.dp(6),
                        notificationPreview.getPaint()) : "●  ●  ●");
        applyPreviewPosition(view2, from.notificationSide, from.notificationRow, max, iArr5, false);
        applyPreviewPosition(view3, from.systemSide, from.systemRow, max, iArr5, false);
        com.xtjm.fusionstatusbar.StatusPairView[] statusPairViewArr = new com.xtjm.fusionstatusbar.StatusPairView[3];
        int[] iArr8 = new int[3];
        int[] iArr9 = new int[3];
        int[] iArr10 = new int[3];
        int[] iArr11 = new int[3];
        int i4 = 0;
        android.widget.FrameLayout frameLayout3 = frameLayout2;
        int i5 = 3;
        while (i4 < i5) {
            android.widget.FrameLayout frameLayout4 = frameLayout2;
            java.lang.String str5 = "preview-telemetry-" + i4;
            com.xtjm.fusionstatusbar.StatusPairView statusPairView = (com.xtjm.fusionstatusbar.StatusPairView) frameLayout3.findViewWithTag(str5);
            java.lang.String str6 = appendWeather;
            android.view.View findViewWithTag4 = findViewWithTag2;
            if (!TelemetryReadings.SAMPLE.shouldShow(i4, mainActivity.config.telemetry, false)) {
                if (statusPairView != null) {
                    statusPairView.setVisibility(View.GONE);
                }
                frameLayout = frameLayout3;
            } else {
                if (statusPairView == null) {
                    statusPairView = new com.xtjm.fusionstatusbar.StatusPairView(mainActivity);
                    statusPairView.setTag(str5);
                    frameLayout3.addView(statusPairView);
                }
                android.widget.FrameLayout frameLayout5 = frameLayout3;
                frameLayout = frameLayout5;
                statusPairView.setLines(com.xtjm.fusionstatusbar.TelemetryReadings.SAMPLE.textFor(i4, mainActivity.config.telemetry, java.util.Locale.getDefault()));
                statusPairView.setTint(android.graphics.Color.WHITE, mainActivity.config.telemetry.adaptive.contrast());
                statusPairView.setSize(mainActivity.config.telemetry.textSizeFor(i4, mainActivity.config.statusBarHeight, mainActivity.config.doubleRow));
                statusPairView.setBold(mainActivity.config.telemetry.bold(i4));
                statusPairView.setLineSpacing(mainActivity.config.telemetry.lineSpacing(i4));
                int position = mainActivity.config.telemetry.position(i4);
                int side = com.xtjm.fusionstatusbar.TelemetryConfig.side(position);
                statusPairView.setAlignment(com.xtjm.fusionstatusbar.TelemetryConfig.resolvedAlignment(mainActivity.config.telemetry.alignment(i4), side));
                int telemetryRow = from.telemetryRow(position);
                if (mainActivity.config.telemetry.fixedWidth(i4) > 0) {
                    naturalWidth = mainActivity.dp(mainActivity.config.telemetry.fixedWidth(i4));
                } else {
                    naturalWidth = statusPairView.naturalWidth();
                }
                statusPairView.setPreferredWidth(naturalWidth);
                statusPairViewArr[i4] = statusPairView;
                iArr8[i4] = side;
                iArr9[i4] = telemetryRow;
                iArr10[i4] = mainActivity.dp(mainActivity.config.telemetry.leftMargin(i4)) + naturalWidth + mainActivity.dp(mainActivity.config.telemetry.rightMargin(i4));
            }
            i4++;
            appendWeather = str6;
            frameLayout3 = frameLayout;
            i5 = 3;
            frameLayout2 = frameLayout4;
            findViewWithTag2 = findViewWithTag4;
        }
        int dp5 = mainActivity.dp(6);
        int i7 = 0;
        android.view.View view6 = view2;
        while (i7 < 2) {
            int[] iArr12 = iArr8;
            int i8 = i4;
            int i9 = i7;
            android.view.View findViewWithTag5 = findViewWithTag3;
            android.view.View view7 = view;
            java.lang.String appendWeather3 = appendWeather;
            int i10 = 0;
            android.view.View view8 = view6;
            int i11 = 2;
            while (i10 < i11) {
                int i12 = 0;
                int i13 = 0;
                while (true) {
                    str2 = str;
                    if (i13 >= 3) {
                        break;
                    }
                    int dp6 = dp5;
                    int i14 = i11;
                    int i16 = i9;
                    if (statusPairViewArr[i13] != null && iArr12[i13] == i16 && iArr9[i13] == i10) {
                        i12++;
                    }
                    i13++;
                    str = str2;
                    i9 = i16;
                    dp5 = dp6;
                    i11 = i14;
                }
                if (i12 == 0) {
                    str3 = str4;
                    dp4 = dp5;
                    view5 = view8;
                } else {
                    int[] iArr14 = new int[i12];
                    int[] iArr15 = new int[i12];
                    int i17 = 0;
                    java.lang.String str7 = str4;
                    android.view.View view9 = view8;
                    int i18 = 0;
                    while (true) {
                        view5 = view9;
                        int i19 = i11;
                        if (i18 >= 3) {
                            break;
                        }
                        int dp7 = dp5;
                        if (statusPairViewArr[i18] != null) {
                            i6 = i9;
                            if (iArr12[i18] == i6 && iArr9[i18] == i10) {
                                iArr14[i17] = iArr10[i18];
                                iArr15[i17] = i18;
                                i17++;
                            }
                        } else {
                            i6 = i9;
                        }
                        i18++;
                        view9 = view5;
                        i9 = i6;
                        dp5 = dp7;
                        i11 = i19;
                    }
                    dp4 = dp5;
                    int[] allocate = StatusBarWidthAllocator.allocatePreview(
                            Math.max(0, (max - iArr5[i9][i10]) - dp5), iArr14, iArr15,
                            mainActivity.config.telemetry, mainActivity.getResources().getDisplayMetrics().density);
                    for (int i110 = 0; i110 < i12; i110++) {
                        iArr11[iArr15[i110]] = allocate[i110];
                    }
                    str3 = str7;
                }
                i10++;
                str = str2;
                str4 = str3;
                view8 = view5;
                i11 = 2;
                dp5 = dp4;
            }
            int i20 = i9;
            i7 = i20 + 1;
            view6 = view8;
            mainActivity = this;
            i4 = i8;
            findViewWithTag3 = findViewWithTag5;
            view = view7;
            appendWeather = appendWeather3;
            iArr8 = iArr12;
        }
        int[][] iArr16 = (int[][]) java.lang.reflect.Array.newInstance((java.lang.Class<?>) java.lang.Integer.TYPE, 2, 2);
        int i111 = 0;
        while (i111 < 3) {
            com.xtjm.fusionstatusbar.StatusPairView statusPairView2 = statusPairViewArr[i111];
            if (statusPairView2 == null) {
                i15 = dp5;
                iArr4 = iArr9;
                int[] iArr = iArr10;
                int[] iArr17 = iArr11;
                iArr8 = iArr8;
                iArr3 = iArr17;
                view4 = view3;
                iArr2 = iArr;
            } else {
                int i21 = iArr8[i111];
                int i112 = iArr9[i111];
                int i113 = iArr11[i111];
                iArr2 = iArr10;
                int[] fitMargins = mainActivity.fitMargins(i113, mainActivity.dp(mainActivity.config.telemetry.leftMargin(i111)), mainActivity.dp(mainActivity.config.telemetry.rightMargin(i111)));
                android.view.View view10 = view3;
                view4 = view10;
                int max2 = java.lang.Math.max(0, (i113 - fitMargins[0]) - fitMargins[1]);
                iArr3 = iArr11;
                int max3 = java.lang.Math.max(1, mainActivity.dp(mainActivity.config.statusBarHeight) / (mainActivity.config.doubleRow ? 2 : 1));
                int[] iArr18 = iArr9;
                android.widget.FrameLayout.LayoutParams layoutParams = new android.widget.FrameLayout.LayoutParams(max2, max3, (i21 == 0 ? 8388611 : 8388613) | (mainActivity.config.doubleRow ? 48 : 16));
                int i114 = iArr5[i21][i112] + dp5 + iArr16[i21][i112];
                if (i21 == 0) {
                    int max4 = i114 + fitMargins[0];
                    layoutParams.leftMargin = max4;
                    layoutParams.rightMargin = fitMargins[1];
                    i = dp5;
                } else {
                    i = dp5;
                    layoutParams.leftMargin = fitMargins[0];
                    layoutParams.rightMargin = fitMargins[1] + i114;
                }
                if (mainActivity.config.doubleRow) {
                    layoutParams.topMargin = i112 * max3;
                }
                statusPairView2.setVisibility(View.VISIBLE);
                statusPairView2.setLayoutParams(layoutParams);
                statusPairView2.setTranslationX(0.0f);
                statusPairView2.setTranslationY(mainActivity.dp(mainActivity.config.telemetry.verticalOffset(i111)));
                int[] iArr19 = iArr16[i21];
                iArr19[i112] = iArr19[i112] + i113;
                i15 = i;
                iArr4 = iArr18;
            }
            i111++;
            iArr10 = iArr2;
            iArr11 = iArr3;
            view3 = view4;
            iArr9 = iArr4;
            dp5 = i15;
            view = view;
            appendWeather = appendWeather;
            str = str;
            i7 = i7;
            view6 = view6;
            iArr8 = iArr8;
        }
        int[] iArr20 = iArr8;
        int[] iArr21 = iArr9;
        int[] iArr110 = iArr11;
        boolean nativeElementAt = from.nativeElementAt(1, 1);
        if (from.spanFusion && from.fusionSide == 1 && !nativeElementAt) {
            int i115 = -1;
            for (int i22 = 0; i22 < 3; i22++) {
                if (statusPairViewArr[i22] != null && iArr20[i22] == 1 && iArr21[i22] == 1 && iArr110[i22] > 0) {
                    i115 = java.lang.Math.max(i115, width - ((android.widget.FrameLayout.LayoutParams) statusPairViewArr[i22].getLayoutParams()).rightMargin);
                }
            }
            if (i115 >= 0) {
                int dp8 = mainActivity.dp(java.lang.Math.round((com.xtjm.fusionstatusbar.FusionIconPlacement.iconHeight(mainActivity.config.statusBarHeight, mainActivity.config.iconScale) * 271.0f) / 282.0f));
                int readoutShiftTowardFusion = com.xtjm.fusionstatusbar.DualRowStatusBarLayout.readoutShiftTowardFusion(((width - mainActivity.dp(8)) - dp8) + mainActivity.dp(mainActivity.config.spanOffsetX) + java.lang.Math.round(dp8 * 0.08f), i115, mainActivity.dp(4), mainActivity.dp(32));
                int i23 = 0;
                while (i23 < 3) {
                    if (statusPairViewArr[i23] != null) {
                        iArr13 = iArr16;
                        if (iArr20[i23] == 1 && iArr21[i23] == 1) {
                            statusPairViewArr[i23].setTranslationX(readoutShiftTowardFusion);
                        }
                    } else {
                        iArr13 = iArr16;
                    }
                    i23++;
                    iArr16 = iArr13;
                }
            }
        }
    }

    private void applyPreviewPosition(android.view.View view, int side, int row, int sideWidth, int[][] usedWidth, boolean multiline) {
        int actualSide = side == 0 ? 0 : 1;
        int actualRow = this.config.doubleRow ? row : 0;
        int remaining = java.lang.Math.max(1, sideWidth - usedWidth[actualSide][actualRow]);
        view.setVisibility(View.VISIBLE);
        if (view instanceof android.widget.TextView) {
            android.widget.TextView textView = (android.widget.TextView) view;
            textView.setSingleLine(!multiline);
            textView.setMaxLines(multiline ? 2 : 1);
            textView.setMaxWidth(remaining);
            textView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        view.measure(android.view.View.MeasureSpec.makeMeasureSpec(remaining,
                android.view.View.MeasureSpec.AT_MOST),
                android.view.View.MeasureSpec.makeMeasureSpec(0,
                        android.view.View.MeasureSpec.UNSPECIFIED));
        int measuredWidth = java.lang.Math.min(remaining, view.getMeasuredWidth());
        android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(measuredWidth, -2);
        int horizontal = actualSide == 0 ? 8388611 : 8388613;
        int vertical = this.config.doubleRow ? 48 : 16;
        params.gravity = horizontal | vertical;
        int sideMargin = dp(6) + usedWidth[actualSide][actualRow];
        params.leftMargin = actualSide == 0 ? sideMargin : 0;
        params.rightMargin = actualSide == 1 ? sideMargin : 0;
        if (this.config.doubleRow) {
            int rowHeight = dp(this.config.statusBarHeight) / 2;
            params.topMargin = (actualRow * rowHeight) + java.lang.Math.max(0, (rowHeight - view.getMeasuredHeight()) / 2);
        }
        view.setLayoutParams(params);
        int[] iArr = usedWidth[actualSide];
        iArr[actualRow] = iArr[actualRow] + dp(6) + measuredWidth;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int dp(int value) {
        return java.lang.Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int[] fitMargins(int allocated, int left, int right) {
        int available = java.lang.Math.max(0, allocated);
        int fittedLeft = java.lang.Math.min(java.lang.Math.max(0, left), available);
        int fittedRight = java.lang.Math.min(java.lang.Math.max(0, right), java.lang.Math.max(0, available - fittedLeft));
        return new int[]{fittedLeft, fittedRight};
    }

    private static int leftId(int element) {
        if (element == 0) {
            return com.xtjm.fusionstatusbar.R.id.clock_left;
        }
        return element == 1 ? com.xtjm.fusionstatusbar.R.id.notification_left : com.xtjm.fusionstatusbar.R.id.system_left;
    }

    private static int topId(int element) {
        if (element == 0) {
            return com.xtjm.fusionstatusbar.R.id.clock_row_top;
        }
        return element == 1 ? com.xtjm.fusionstatusbar.R.id.notification_row_top : com.xtjm.fusionstatusbar.R.id.system_row_top;
    }

    private static int getPositionSide(com.xtjm.fusionstatusbar.FusionConfig config, int element) {
        if (element == 0) {
            return config.clockSide;
        }
        return element == 1 ? config.notificationSide : config.systemSide;
    }

    private static int getPositionRow(com.xtjm.fusionstatusbar.FusionConfig config, int element) {
        if (element == 0) {
            return config.clockRow;
        }
        return element == 1 ? config.notificationRow : config.systemRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setChildrenEnabled(android.view.ViewGroup group, boolean enabled) {
        for (int i = 0; i < group.getChildCount(); i++) {
            android.view.View child = group.getChildAt(i);
            child.setEnabled(enabled);
            if (child instanceof android.view.ViewGroup) {
                android.view.ViewGroup nested = (android.view.ViewGroup) child;
                setChildrenEnabled(nested, enabled);
            }
        }
    }

    private void restartSystemUi(final android.widget.Button button) {
        restartSystemUi(button, () -> new java.lang.Thread(
                () -> lambda$restartSystemUi$91(button), "fusion-restart-systemui").start());
    }

    void restartSystemUi(android.widget.Button button, Runnable restart) {
        scheduleRestart(button, restart, R.string.restarting_systemui);
    }

    boolean restartDesktop(android.widget.Button button, Runnable restart) {
        return scheduleRestart(button, restart, R.string.restarting_desktop);
    }

    private boolean scheduleRestart(android.widget.Button button, Runnable restart, int progress) {
        if (restartingSystemUiButton != null || !settingsLoaded || isDestroyed() || isFinishing()) {
            Toast.makeText(this, R.string.restart_busy, Toast.LENGTH_SHORT).show();
            return false;
        }
        if (controlCenterSaveFailed && !controlCenterSaving) {
            Toast.makeText(this, R.string.editor_save_failed, Toast.LENGTH_LONG).show();
            return false;
        }
        restartingSystemUiButton = button;
        restartButtonLabel = button.getText();
        pendingSystemUiRestart = restart;
        button.setEnabled(false);
        button.setText(progress);
        continuePendingSystemUiRestart();
        return true;
    }

    private void showDesktopRestartConfirmation() {
        showDesktopRestartConfirmation(() -> new Thread(() -> {
            boolean stopped = runRootCommand("killall -9 com.miui.home");
            if (!stopped) stopped = runRootCommand("am force-stop com.miui.home");
            boolean success = stopped && runRootCommand(
                    "am start -a android.intent.action.MAIN -c android.intent.category.HOME -p com.miui.home");
            runOnUiThread(() -> {
                restartingSystemUiButton = null;
                restartButtonLabel = null;
                if (!isDestroyed() && !isFinishing()) {
                    Toast.makeText(this, success ? R.string.restart_desktop_success
                            : R.string.restart_desktop_failed, Toast.LENGTH_LONG).show();
                }
            });
        }, "fusion-restart-desktop").start());
    }

    void showDesktopRestartConfirmation(Runnable restart) {
        android.widget.Button button = new android.widget.Button(this);
        button.setText(R.string.restart_desktop);
        utilitySheets().confirm(getString(R.string.restart_desktop),
                getString(R.string.restart_desktop_confirmation), getString(R.string.restart_desktop_confirm),
                () -> restartDesktop(button, restart));
    }

    private void continuePendingSystemUiRestart() {
        continuePendingAppLanguage();
        if (pendingSystemUiRestart == null || controlCenterSaving || configRestoring
                || configWriteInFlight || isDestroyed() || isFinishing()) return;
        if (pendingSettingsSave) {
            flushSettingsSave();
            return;
        }
        Runnable restart = pendingSystemUiRestart;
        pendingSystemUiRestart = null;
        restart.run();
    }

    private void cancelPendingSystemUiRestart() {
        if (pendingSystemUiRestart == null) return;
        pendingSystemUiRestart = null;
        if (restartingSystemUiButton != null) {
            restartingSystemUiButton.setEnabled(true);
            restartingSystemUiButton.setText(restartButtonLabel);
            restartingSystemUiButton = null;
            restartButtonLabel = null;
        }
    }

    public void lambda$restartSystemUi$91(final android.widget.Button button) {
        boolean success = runRootCommand("killall -9 com.android.systemui");
        if (!success) {
            success = runRootCommand("am force-stop com.android.systemui");
        }
        final boolean result = success;
        runOnUiThread(new java.lang.Runnable() { // from class: com.xtjm.fusionstatusbar.MainActivity.121
            @Override // java.lang.Runnable
            public final void run() {
                com.xtjm.fusionstatusbar.MainActivity.this.lambda$restartSystemUi$90(button, result);
            }
        });
    }

    public void lambda$restartSystemUi$90(android.widget.Button button, boolean result) {
        restartingSystemUiButton = null;
        restartButtonLabel = null;
        button.setEnabled(true);
        button.setText(com.xtjm.fusionstatusbar.R.string.restart_systemui);
        android.widget.Toast.makeText(this, result ? com.xtjm.fusionstatusbar.R.string.restart_systemui_success : com.xtjm.fusionstatusbar.R.string.restart_systemui_failed, Toast.LENGTH_LONG).show();
    }

    static boolean runRootCommand(java.lang.String command) {
        try {
            java.lang.Process process2 = new java.lang.ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
            if (process2.waitFor(8L, java.util.concurrent.TimeUnit.SECONDS)) {
                return process2.exitValue() == 0;
            }
            process2.destroyForcibly();
            return false;
        } catch (java.lang.Throwable th) {
            return false;
        }
    }
}
