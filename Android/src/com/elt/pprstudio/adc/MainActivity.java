package com.elt.pprstudio.adc;

import static com.elt.pprstudio.adc.StudioDesign.Role.*;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.provider.OpenableColumns;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SuppressLint("MissingPermission") public final class MainActivity extends Activity
{
	private static final String BUTTON_HAPTICS = "button-haptics";
	private final Handler main = new Handler(Looper.getMainLooper());
	private final ExecutorService imports = Executors.newSingleThreadExecutor();
	private final Set<String> found = new HashSet<>();
	private BluetoothLeScanner scanner;
	private ScanCallback scan;
	private P2Session session;
	private LinearLayout devices;
	private TextView status;
	private TextView workStatus;
	private TextView document;
	private ImageView preview;
	private Button print;
	private Button disconnect;
	private Button refreshPrinter;
	private Button scanPrinter;
	private Button connectFromWorkspace;
	private ViewGroup paperTray;
	private Button printSettingsButton;
	private byte[] raster;
	private byte[] exporting;
	private int importGeneration;
	private Workspace workspace;
	private PrintHistory history;
	private MaterialLibrary materials;
	private PrintOptions settings = PrintOptions.DEFAULT;
	private Button feed;
	private Button inspect;
	private Button export;
	private LinearLayout historyPanel;
	private LinearLayout materialPanel;
	private java.util.function.IntConsumer openPage;
	private boolean preparingPrint;
	private int currentTab;
	private record Retained(Workspace.Retained workspace, PrintOptions print, int tab) {}
	private Runnable showPreview;
	private WorkspacePreset exportingPreset;
	private SharedPreferences appSettings;
	private StudioDesign design;

	StudioDesign design() { return design; }
	int color(StudioDesign.Role role) { return design.color(role); }

	@Override public void onCreate(Bundle state)
	{
		super.onCreate(state);
		design = new StudioDesign(this);
		appSettings = getSharedPreferences("app-settings", MODE_PRIVATE);
		history = new PrintHistory(getSharedPreferences("print-history", MODE_PRIVATE),
		                           new LocalRasters(getFilesDir(), "print-history"),
		                           new LocalRasters(getFilesDir(), "print-drafts", ".json"));
		materials = new MaterialLibrary(getSharedPreferences("drawing-library", MODE_PRIVATE),
		                                new LocalRasters(getFilesDir(), "drawing-library"));
		ScrollView scroll = new ScrollView(this);
		scroll.setBackgroundColor(color(CANVAS));
		LinearLayout page = column();
		page.setPadding(dp(StudioDesign.LG), dp(StudioDesign.LG), dp(StudioDesign.LG), dp(StudioDesign.XL));
		LinearLayout screen = column();
		screen.setBackgroundColor(color(CANVAS));
		screen.setOnApplyWindowInsetsListener((view, insets) -> {
			var bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() |
			                            android.view.WindowInsets.Type.displayCutout());
			int keyboard = insets.getInsets(android.view.WindowInsets.Type.ime()).bottom;
			view.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, keyboard));
			return insets;
		});
		getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		scroll.setFillViewport(true);
		scroll.setClipToPadding(false);
		screen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
		var content = new android.widget.FrameLayout(this);
		content.addView(page, new android.widget.FrameLayout.LayoutParams(-1, -2, android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL));
		content.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
		{
			int available = right - left;
			int width = Math.min(available, dp(available >= dp(960) ? 1120 : 720));
			var params = page.getLayoutParams();
			if (width > 0 && params.width != width)
			{
				params.width = width;
				page.setLayoutParams(params);
			}
		});
		scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
		setContentView(screen);
		LinearLayout heading = new LinearLayout(this);
		heading.setGravity(android.view.Gravity.CENTER_VERTICAL);
		ImageView mark = new ImageView(this);
		int icon = getApplicationInfo().icon;
		if (icon != 0)
			mark.setImageResource(icon);
		mark.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
		heading.addView(mark, new LinearLayout.LayoutParams(dp(44), dp(44)));
		LinearLayout titleGroup = column();
		titleGroup.setPadding(dp(12), 0, 0, 0);
		TextView title = label("Paperang Studio", 24);
		title.setTypeface(android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL));
		title.setAccessibilityHeading(true);
		titleGroup.addView(title);
		TextView subtitle = label("Paperang P2", 13);
		subtitle.setTextColor(color(MUTED));
		titleGroup.addView(subtitle);
		heading.addView(titleGroup, new LinearLayout.LayoutParams(0, -2, 1));
		Button preferences = button(string("preferences"), this::showAppSettings);
		var preferencesSize = new LinearLayout.LayoutParams(-2, -2);
		preferencesSize.setMarginStart(dp(StudioDesign.SM));
		heading.addView(preferences, preferencesSize);
		page.addView(heading);

		LinearLayout printerPanel = card(page, string("printer"));
		status = label(string("connect_to_print"), 16);
		status.setBackground(shape(color(CONTAINER), StudioDesign.CONTROL));
		status.setPadding(dp(StudioDesign.MD), dp(StudioDesign.MD), dp(StudioDesign.MD), dp(StudioDesign.MD));
		status.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
		printerPanel.addView(status);
		scanPrinter = button(string("scan"), this::startScan);
		printerPanel.addView(scanPrinter);
		devices = column();
		printerPanel.addView(devices);
		disconnect = button(string("disconnect"), () -> disconnect(string("ui_disconnected_data_already_received_may_still_print")));

		refreshPrinter = button(string("device_refresh"), () -> {
			if (session != null)
				session.refreshDevice();
		});
		printerPanel.addView(actionRow(refreshPrinter, disconnect));
		feed = button(string("feed_paper"), this::feedPaper);
		printerPanel.addView(actionRow(button(string("print_settings"), this::printSettings), feed));


		LinearLayout workspaceArea = column();
		page.addView(workspaceArea);
		LinearLayout work = card(workspaceArea, string("workspace"));
		workspace = new Workspace(this, work);
		LinearLayout previewPanel = card(workspaceArea, string("preview"));
		document = label(string("empty_preview"), 16);
		document.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
		previewPanel.addView(document);
		preview = new ImageView(this);
		preview.setAdjustViewBounds(true);
		preview.setContentDescription(string("preview"));
		setButtonAction(preview, this::inspectPreview);
		preview.setMaxHeight(dp(400));
		LinearLayout tray = column();
		paperTray = tray;
		tray.setPadding(dp(14), dp(14), dp(14), dp(16));
		tray.setBackground(shape(color(STAGE), StudioDesign.LARGE));
		LinearLayout paper = column();
		paper.setBackground(paperSurface());
		paper.setPadding(dp(8), dp(9), dp(8), dp(16));
		paper.addView(preview, new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
		tray.addView(paper);
		previewPanel.addView(tray);
		print = button(string("print_preview"), this::confirmPrint);
		design.button(print, StudioDesign.Action.PRIMARY);
		previewPanel.addView(print);
		inspect = button(string("raw_raster"), this::inspectPreview);
		workStatus = label(string("connect_to_print"), 16);
		workStatus.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
		previewPanel.addView(workStatus);
		connectFromWorkspace = button(string("connect_printer"), () -> {});
		printSettingsButton = button(string("print_settings"), this::printSettings);
		previewPanel.addView(actionRow(connectFromWorkspace, printSettingsButton));
		export = button(string("export_file"), this::exportPreview);
		previewPanel.addView(actionRow(inspect, export));
		showPreview = () -> scroll.smoothScrollTo(0, workspaceArea.getTop() + previewPanel.getTop());
		workspaceArea.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> {
			boolean split = r - l >= dp(900);
			int direction = split ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL;
			if (workspaceArea.getOrientation() != direction)
			{
				workspaceArea.setOrientation(direction);
				for (LinearLayout pane : new LinearLayout[]{work, previewPanel})
				{
					var size = new LinearLayout.LayoutParams(split ? 0 : -1, -2, split ? 1 : 0);
					size.topMargin = dp(StudioDesign.LG);
					if (split && pane == previewPanel) size.setMarginStart(dp(StudioDesign.LG));
					pane.setLayoutParams(size);
				}
			}
		});
		historyPanel = column();
		page.addView(historyPanel);
		materialPanel = column();
		page.addView(materialPanel);

		LinearLayout navigation = new LinearLayout(this);
		navigation.setPadding(dp(StudioDesign.SM), dp(StudioDesign.SM), dp(StudioDesign.SM), dp(StudioDesign.SM));
		navigation.setBackgroundColor(color(SURFACE));
		Button editorTab = button(string("nav_workspace"), () -> {});
		Button printerTab = button(string("printer"), () -> {});
		Button historyTab = button(string("history"), () -> {});
		Button[] tabs = {editorTab, printerTab, historyTab, button(string("materials"), () -> {})};
		for (Button tab : tabs)
		{
			var cell = new LinearLayout.LayoutParams(0, -2, 1);
			cell.setMargins(dp(4), 0, dp(4), 0);
			navigation.addView(tab, cell);
		}
		int[] currentPage = {-1};
		int[] savedScroll = new int[tabs.length];
		openPage = index ->
		{
			if (index == currentPage[0])
				return;
			boolean animate = currentPage[0] >= 0 && android.animation.ValueAnimator.areAnimatorsEnabled();
			if (currentPage[0] >= 0)
				savedScroll[currentPage[0]] = scroll.getScrollY();
			currentPage[0] = index;
			currentTab = index;
			printerPanel.setVisibility(index == 1 ? android.view.View.VISIBLE : android.view.View.GONE);
			workspaceArea.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
			historyPanel.setVisibility(index == 2 ? android.view.View.VISIBLE : android.view.View.GONE);
			if (index == 2)
				showHistory();
			materialPanel.setVisibility(index == 3 ? android.view.View.VISIBLE : android.view.View.GONE);
			if (index == 3)
				showMaterials();
			for (int i = 0; i < tabs.length; i++)
				styleTab(tabs[i], i == index, navigation.getOrientation() == LinearLayout.VERTICAL);
			scroll.post(() -> { if (currentPage[0] == index) scroll.scrollTo(0, savedScroll[index]); });
			page.animate().cancel();
			page.setAlpha(animate ? .72f : 1f);
			if (animate)
				page.animate().alpha(1f).setDuration(StudioDesign.FAST).start();
		};
		for (int i = 0; i < tabs.length; i++)
		{
			int index = i;
			setButtonAction(tabs[i], () -> openPage.accept(index));
		}
		setButtonAction(connectFromWorkspace, () -> openPage.accept(1));
		screen.addView(navigation);
        // The same navigation destinations and content instances survive window resizing.
        screen.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> {
            int width = r - l - screen.getPaddingLeft() - screen.getPaddingRight();
            boolean wide = width >= dp(600);
            int wanted = wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL;
            int rail = width >= dp(840) ? dp(200) : dp(112);
            if (screen.getOrientation() != wanted ||
                (wide && navigation.getLayoutParams().width != rail)) {
                screen.removeView(navigation);
                screen.setOrientation(wanted);
                scroll.setLayoutParams(wide ? new LinearLayout.LayoutParams(0, -1, 1) :
                        new LinearLayout.LayoutParams(-1, 0, 1));
                navigation.setOrientation(wide ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
                for (Button tab : tabs) {
                    LinearLayout.LayoutParams cell = wide ? new LinearLayout.LayoutParams(-1, -2) :
                            new LinearLayout.LayoutParams(0, -2, 1);
                    cell.setMargins(dp(StudioDesign.XS), dp(StudioDesign.XS),
                            dp(StudioDesign.XS), dp(StudioDesign.XS));
                    tab.setLayoutParams(cell);
                    styleTab(tab, tab.isSelected(), wide);
                }
                if (wide) screen.addView(navigation, 0, new LinearLayout.LayoutParams(rail, -1));
                else screen.addView(navigation, new LinearLayout.LayoutParams(-1, -2));
            }
        });
		if (getLastNonConfigurationInstance() instanceof Retained retained)
		{
			settings = retained.print();
			workspace.restore(retained.workspace());
			openPage.accept(retained.tab());
		}
		else
			openPage.accept(0);
		refreshButtons();
	}

	LinearLayout column()
	{
		LinearLayout layout = new LinearLayout(this);
		layout.setOrientation(LinearLayout.VERTICAL);
		return layout;
	}

	int dp(int value)
	{
		return Math.round(value * getResources().getDisplayMetrics().density);
	}

	String string(String key, Object... arguments)
	{
		int resource = getResources().getIdentifier(key, "string", getPackageName());
		return arguments.length == 0 ? getString(resource) : getString(resource, arguments);
	}

	TextView label(String text, int size)
	{
		TextView view = new TextView(this);
		view.setText(text);
		view.setTextSize(size);
		view.setTextColor(color(ON_SURFACE));
		view.setLineSpacing(0, 1.25f);
		view.setPadding(0, dp(StudioDesign.XS), 0, dp(StudioDesign.XS));
		return view;
	}

	Button button(String text, Runnable action)
	{
		Button button = new Button(this);
		button.setText(text);
		button.setStateListAnimator(null);
		design.button(button, StudioDesign.Action.NEUTRAL);
		LinearLayout.LayoutParams spacing = new LinearLayout.LayoutParams(-1, -2);
		spacing.setMargins(0, dp(4), 0, dp(4));
		button.setLayoutParams(spacing);
		setButtonAction(button, action);
		return button;
	}

	void setButtonAction(View control, Runnable action)
	{
		control.setOnClickListener(view ->
		{
			if (view.isEnabled() && buttonHapticsEnabled())
				view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
			action.run();
		});
	}

	LinearLayout actionRow(Button... buttons)
	{
		LinearLayout row = new LinearLayout(this);
		for (Button button : buttons)
		{
			var cell = new LinearLayout.LayoutParams(0, -2, 1);
			cell.setMargins(dp(StudioDesign.XS), dp(StudioDesign.XS), dp(StudioDesign.XS), dp(StudioDesign.XS));
			row.addView(button, cell);
		}
		return row;
	}

	void setSelectedStyle(Button button, boolean selected)
	{
		design.button(button, selected ? StudioDesign.Action.SELECTED : StudioDesign.Action.UNSELECTED);
	}

	private void styleTab(Button tab, boolean selected, boolean wide)
	{
		setSelectedStyle(tab, selected);
		int horizontal = dp(wide ? StudioDesign.MD : StudioDesign.XS);
		tab.setPadding(horizontal, dp(StudioDesign.SM), horizontal, dp(StudioDesign.SM));
	}

	String printSettingsLabel(int copies)
	{
		var resources = getResources();
		int resource = resources.getIdentifier("print_settings_copies", "plurals", getPackageName());
		return resources.getQuantityString(resource, copies, copies);
	}

	void jumpToPreview()
	{
		if (showPreview != null)
			showPreview.run();
	}

	private boolean buttonHapticsEnabled()
	{
		return appSettings.getBoolean(BUTTON_HAPTICS, true);
	}

	private void showAppSettings()
	{
		var settings = column();
		settings.addView(label(string("appearance"), 16));
		Button appearance = button(string("appearance_theme"), this::showAppearance);
		boolean mayChangeAppearance = session == null && !preparingPrint;
		appearance.setEnabled(mayChangeAppearance);
		settings.addView(appearance);
		Button language = button(string("language"), () ->
			startActivity(new Intent(android.provider.Settings.ACTION_APP_LOCALE_SETTINGS,
			                         android.net.Uri.fromParts("package", getPackageName(), null))));
		language.setEnabled(mayChangeAppearance);
		settings.addView(language);
		if (!mayChangeAppearance)
			settings.addView(label(string("change_after_disconnect"), 13));
		var feedback = new Switch(this);
		feedback.setText(string("haptic_feedback"));
		feedback.setTextSize(16);
		feedback.setMinHeight(dp(48));
		feedback.setHapticFeedbackEnabled(false);
		feedback.setChecked(buttonHapticsEnabled());
		feedback.setOnCheckedChangeListener((view, enabled) -> appSettings.edit().putBoolean(BUTTON_HAPTICS, enabled).apply());
		settings.addView(feedback);
		settings.addView(label(string("haptic_description"), 13));
		settings.addView(button(string("about"), this::showVersion));
		new StudioDialog(this).setTitle(string("preferences")).setView(settings).setPositiveButton(string("done"), null).show();
	}

	private void showAppearance()
	{
		var manager = getSystemService(android.app.UiModeManager.class);
		int[] modes = {android.app.UiModeManager.MODE_NIGHT_AUTO,
		               android.app.UiModeManager.MODE_NIGHT_NO,
		               android.app.UiModeManager.MODE_NIGHT_YES};
		String[] labels = {string("appearance_system"), string("appearance_light"), string("appearance_dark")};
		int selected = appSettings.getInt("appearance", modes[0]);
		for (int i = 0; i < modes.length; i++)
			if (modes[i] == selected) labels[i] += " ✓";
		new StudioDialog(this).setTitle(string("appearance_theme")).setItems(labels, (dialog, index) -> {
			if (session != null || preparingPrint || modes[index] == selected) return;
			appSettings.edit().putInt("appearance", modes[index]).apply();
			manager.setApplicationNightMode(modes[index]);
		}).setNegativeButton(string("cancel"), null).show();
	}

	@Override public Object onRetainNonConfigurationInstance()
	{
		return new Retained(workspace.retain(), settings, currentTab);
	}

	private void showVersion()
	{
		try (var source = getAssets().open("source-build.txt"))
		{
			var info = getPackageManager().getPackageInfo(getPackageName(), 0);
			String build = new String(source.readNBytes(32), java.nio.charset.StandardCharsets.US_ASCII).trim();
			var details = column();
			var mark = new ImageView(this);
			mark.setImageResource(getApplicationInfo().icon);
			mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
			var iconSize = new LinearLayout.LayoutParams(dp(60), dp(60));
			iconSize.bottomMargin = dp(10);
			details.addView(mark, iconSize);
			details.addView(label(string("about_intro"), 14));
			var metadata = column();
			metadata.setBackground(shape(color(CONTAINER), 18));
			metadata.setPadding(dp(14), dp(8), dp(14), dp(8));
			metadata.addView(label(string("version_format", info.versionName), 15));
			metadata.addView(label(string("build_format", info.getLongVersionCode()), 14));
			TextView fingerprint = label(string("source_format", build), 14);
			fingerprint.setTextIsSelectable(true);
			metadata.addView(fingerprint);
			details.addView(metadata);
			details.addView(button("GitHub", () -> startActivity(new Intent(Intent.ACTION_VIEW,
			        android.net.Uri.parse("https://github.com/ELT17604/Paperang-Studio")))));
			TextView copyright = label("© 2026 ELT Group", 13);
			copyright.setTextColor(color(MUTED));
			copyright.setPadding(0, dp(12), 0, 0);
			details.addView(copyright);
			details.addView(button("ELT Forma Design System", () -> startActivity(new Intent(Intent.ACTION_VIEW,
			    android.net.Uri.parse("https://github.com/ELT17604/EFDS")))));
			new StudioDialog(this)
			    .setTitle(string("about_app"))
			    .setView(details)
			    .setPositiveButton(string("done"), null)
			    .show();
		}
		catch (java.io.IOException | PackageManager.NameNotFoundException error)
		{
			show(string("ui_build_details_unavailable"));
		}
	}

	void show(String message)
	{
		status.setText(message);
		workStatus.setText(message);
		refreshButtons();
	}

	private void refreshButtons()
	{
		boolean printerReady = session != null && session.canPrint();
		print.setEnabled(!preparingPrint && raster != null && printerReady);
		// Disabled appearance is managed by the shared button state drawable.
		boolean connected = session != null && session.isOpen();
		scanPrinter.setEnabled(!connected && scan == null);
		scanPrinter.setText(scan == null ? string("scan") : string("scanning"));
		connectFromWorkspace.setVisibility(connected ? android.view.View.GONE : android.view.View.VISIBLE);
		disconnect.setEnabled(connected);
		printSettingsButton.setText(printSettingsLabel(settings.copies()));
		feed.setEnabled(printerReady);
		refreshPrinter.setEnabled(printerReady);
		inspect.setEnabled(raster != null);
		export.setEnabled(raster != null);
		paperTray.setVisibility(raster != null ? android.view.View.VISIBLE : android.view.View.GONE);
	}

	private void startScan()
	{
		if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED ||
		    checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)
		{
			requestPermissions(new String[] {Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT},
			                   1);
			return;
		}
		if (session != null && session.isOpen())
		{
			show(string("ui_disconnect_the_current_printer_first"));
			return;
		}
		BluetoothAdapter adapter = getSystemService(BluetoothManager.class).getAdapter();
		if (adapter == null || !adapter.isEnabled())
		{
			show(string("ui_turn_on_bluetooth_in_settings"));
			return;
		}
		stopScan();
		devices.removeAllViews();
		found.clear();
		scanner = adapter.getBluetoothLeScanner();
		if (scanner == null)
		{
			show(string("ui_bluetooth_scan_unavailable"));
			return;
		}
		scan = new ScanCallback() {
			@Override public void onScanResult(int callbackType, ScanResult result)
			{
				main.post(() -> {
					if (scan != this || result.getScanRecord() == null)
						return;
					var record = result.getScanRecord();
					String name = record.getDeviceName();
					var services = record.getServiceUuids();
					String normalized = name == null ? "" : name.toUpperCase(Locale.ROOT);
					if (!(normalized.contains("PAPERANG") || normalized.equals("P2") ||
					      (services != null && services.contains(new ParcelUuid(P2Session.SERVICE)))))
						return;
					var device = result.getDevice();
					String address = device.getAddress();
					if (found.add(address))
					{
						String label = (name == null ? string("ui_possible_paperang") : name) + " · " + address;
						devices.addView(button(label, () -> connect(device)));
					}
				});
			}

			@Override public void onScanFailed(int code)
			{
				main.post(() -> {
					if (scan != this)
						return;
					stopScan();
					show(string("ui_scan_failed", code));
				});
			}
		};
		ScanCallback active = scan;
		try
		{
			scanner.startScan(active);
		}
		catch (IllegalStateException | SecurityException error)
		{
			stopScan();
			show(string("ui_check_bluetooth_and_nearby_device_permissions_before"));
			return;
		}
		show(string("ui_scanning_for_printers"));
		main.postDelayed(() -> {
			if (scan != active)
				return;
			stopScan();
			show(found.isEmpty() ? string("ui_no_printer_found_check_that_the_p2_is_on_and_disconn") : string("ui_select_a_printer"));
		}, 12000);
	}

	private void stopScan()
	{
		if (scan == null)
			return;
		ScanCallback old = scan;
		scan = null;
		try
		{
			scanner.stopScan(old);
		}
		catch (IllegalStateException | SecurityException ignored)
		{
			// The adapter or permission can disappear while scanning.
		}
		scanner = null;
	}

	@Override public void onRequestPermissionsResult(int request, String[] permissions, int[] grants)
	{
		super.onRequestPermissionsResult(request, permissions, grants);
		if (request != 1)
			return;
		if (grants.length == 2 && grants[0] == PackageManager.PERMISSION_GRANTED &&
		    grants[1] == PackageManager.PERMISSION_GRANTED)
			startScan();
		else
			show(string("ui_allow_access_to_nearby_devices"));
	}

	private void connect(BluetoothDevice device)
	{
		if (session != null && session.isOpen())
			return;
		stopScan();
		devices.removeAllViews();
		try
		{
			session = new P2Session(this, device, this::show);
			show(string("ui_connecting_and_checking_p2"));
		}
		catch (IllegalStateException | SecurityException error)
		{
			show(string("ui_cannot_connect_check_bluetooth_and_nearby_device_per"));
		}
	}

	private void disconnect(String message)
	{
		if (session != null)
			session.close();
		session = null;
		show(message);
	}

	void openDocument()
	{
		Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		intent.setType("*/*");
		startActivityForResult(intent, 2);
	}

	@Override protected void onActivityResult(int request, int result, Intent data)
	{
		super.onActivityResult(request, result, data);
		if (result != RESULT_OK || data == null || data.getData() == null)
		{
			if (request == 5 || request == 6 || request == 9)
				exporting = null;
			if (request == 8)
				exportingPreset = null;
			return;
		}
		if (request == 3 || request == 4)
		{
			readImage(data.getData(), request == 4);
			return;
		}
		if (request == 5 || request == 6 || request == 9)
		{
			savePreview(data.getData(), request);
			return;
		}
		if (request == 7 || request == 8)
		{
			transferPreset(data.getData(), request == 8);
			return;
		}
		if (request == 2)
			importRaster(data.getData());
	}

	private void importRaster(android.net.Uri uri)
	{
		workspace.cancelPendingPreview();
		int generation = ++importGeneration;
		clearPreview(string("ui_reading_bitmap"));
		imports.execute(() -> {
			try
			{
				String name;
				try (var cursor =
				         getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null))
				{
					name = cursor != null && cursor.moveToFirst() ? cursor.getString(0) : null;
				}
				String filename = name == null ? string("editor_raster") : name;
				boolean raw = filename.toLowerCase(Locale.ROOT).endsWith(".raw");
				byte[] bytes;
				try (var input = getContentResolver().openInputStream(uri))
				{
					if (input == null)
						throw new IllegalArgumentException(string("ui_cannot_open_file"));
					bytes = Raster.read(input, raw);
				}
				main.post(() -> {
					if (!isDestroyed() && generation == importGeneration)
						workspace.setRaster(filename, bytes);
				});
			}
			catch (Exception error)
			{
				main.post(() -> {
					if (!isDestroyed() && generation == importGeneration)
					{
						document.setText(string("ui_choose_a_valid_raster1_json_or_raw_file"));
					}
				});
			}
		});
	}

	private void confirmPrint()
	{
		byte[] selected = raster;
		P2Session printer = session;
		if (selected == null || printer == null || !printer.canPrint())
			return;
		new StudioDialog(this)
		    .setTitle(string("ui_print_this_preview"))
		    .setMessage(string("ui_print_summary", settings.copies(), settings.density(), settings.before(), settings.after()))
		    .setNegativeButton(string("cancel"), null)
		    .setPositiveButton(
		        string("ui_print"),
		        (dialog, which) -> {
			        if (session != printer || raster != selected || !printer.canPrint())
				        return;
			        String detail = string("ui_print_summary", settings.copies(), settings.density(), settings.before(), settings.after()) +
					                " · " + string(settings.between() ? "ui_feed_each" : "ui_feed_batch");
			        String title = document.getText().toString();
			        PrintOptions options = settings;
			        PrintDraft draft = workspace.draft(options);
			        preparingPrint = true;
			        show(string("ui_saving_job"));
			        imports.execute(() -> {
				        try
				        {
					        byte[] source = draft.encode();
					        main.post(() -> sendSavedPrint(printer, selected, title, detail, options, source));
				        }
				        catch (Exception error)
				        {
					        main.post(() -> {
						        preparingPrint = false;
						        if (!isDestroyed())
							        show(string("ui_cannot_save_job_check_storage"));
					        });
				        }
			        });
		        })
		    .show();
	}

	private void sendSavedPrint(P2Session printer, byte[] bytes, String title, String detail, PrintOptions options,
	                            byte[] source)
	{
		preparingPrint = false;
		if (isDestroyed())
			return;
		if (session != printer || raster != bytes || !printer.canPrint())
		{
			show(string("ui_preview_or_connection_changed_confirm_again"));
			return;
		}
		try
		{
			String id = history.start(title, detail, bytes, source);
			printer.print(bytes, options, outcome -> finishHistory(id, outcome));
		}
		catch (java.io.IOException error)
		{
			show(string("ui_cannot_save_print_content_check_storage"));
		}
	}

	PaperSurface paperSurface()
	{
		return new PaperSurface(color(PAPER), color(PAPER_EDGE),
		                        getResources().getDisplayMetrics().density);
	}

	android.graphics.drawable.GradientDrawable shape(int color, int radius)
	{
		var shape = new android.graphics.drawable.GradientDrawable();
		shape.setColor(color);
		shape.setCornerRadius(dp(radius));
		return shape;
	}

	private LinearLayout card(LinearLayout parent, String title)
	{
		LinearLayout card = column();
		card.setBackground(design.surface(SURFACE, StudioDesign.CARD, DIVIDER, 1));
		card.setPadding(dp(StudioDesign.LG), dp(StudioDesign.LG), dp(StudioDesign.LG), dp(StudioDesign.LG));
		var params = new LinearLayout.LayoutParams(-1, -2);
		params.topMargin = dp(16);
		parent.addView(card, params);
		TextView heading = label(title, 21);
		heading.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
		heading.setAccessibilityHeading(true);
		card.addView(heading);
		return card;
	}

	void invalidatePreview()
	{
		if (preview == null)
			return;
		++importGeneration;
		clearPreview(string("ui_enter_or_import_content_to_preview"));
	}

	private void clearPreview(String message)
	{
		raster = null;
		workspace.updatePaperLength(0);
		preview.setImageDrawable(null);
		document.setText(message);
		refreshButtons();
	}

	void generate(String title, java.util.function.Supplier<byte[]> renderer)
	{
		int generation = ++importGeneration;
		clearPreview(string("ui_preparing_preview"));
		imports.execute(() -> {
			try
			{
				byte[] bytes = renderer.get();
				var image = Raster.preview(bytes);
				main.post(() -> {
					if (isDestroyed() || generation != importGeneration)
						return;
					raster = bytes;
					workspace.updatePaperLength(bytes.length / Raster.STRIDE);
					document.setText(title + " · 576 × " + (bytes.length / Raster.STRIDE));
					preview.setImageBitmap(image);
					refreshButtons();
				});
			}
			catch (IllegalArgumentException error)
			{
				main.post(() -> {
					if (!isDestroyed() && generation == importGeneration)
						document.setText(error.getMessage());
				});
			}
		});
	}

	void pickImage(boolean layer)
	{
		Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*");
		picker.addCategory(Intent.CATEGORY_OPENABLE);
		startActivityForResult(picker, layer ? 4 : 3);
	}

	private void readImage(android.net.Uri uri, boolean layer)
	{
		imports.execute(() -> {
			try
			{
				var source = android.graphics.ImageDecoder.createSource(getContentResolver(), uri);
				var bitmap = android.graphics.ImageDecoder.decodeBitmap(source, (decoder, info, input) -> {
					var size = info.getSize();
					if ((long)size.getWidth() * size.getHeight() > 40_000_000)
					{
						throw new IllegalArgumentException(string("ui_use_an_image_under_40_megapixels"));
					}
					int longest = Math.max(size.getWidth(), size.getHeight());
					if (longest > 2048)
					{
						double scale = 2048d / longest;
						decoder.setTargetSize(Math.max(1, (int)(size.getWidth() * scale)),
						                      Math.max(1, (int)(size.getHeight() * scale)));
					}
					decoder.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
				});
				main.post(() -> {
					if (!isDestroyed())
						workspace.setImage(bitmap, layer);
				});
			}
			catch (Exception error)
			{
				main.post(() -> {
					if (!isDestroyed())
						show(string("ui_image_unreadable_or_too_large"));
				});
			}
		});
	}

	private void inspectPreview()
	{
		byte[] bytes = raster;
		if (bytes == null)
		{
			show(string("ui_create_or_import_a_preview_first"));
			return;
		}
		inspectRaster(document.getText(), bytes);
	}

	private void inspectRaster(CharSequence title, byte[] bytes)
	{
		new StudioDialog(this).setTitle(title).setView(rasterView(bytes)).setPositiveButton(string("close"), null).show();
	}

	private ScrollView rasterView(byte[] bytes)
	{
		var sheet = new ImageView(this);
		sheet.setScaleType(ImageView.ScaleType.FIT_XY);
		sheet.setBackgroundColor(Color.WHITE);
		sheet.setContentDescription(string("ui_raw_bitmap_preview"));
		var drawable = new android.graphics.drawable.BitmapDrawable(getResources(), Raster.preview(bytes));
		drawable.setFilterBitmap(false);
		sheet.setImageDrawable(drawable);
		var horizontal = new android.widget.HorizontalScrollView(this);
		horizontal.addView(sheet,
		                   new android.widget.FrameLayout.LayoutParams(Raster.WIDTH, bytes.length / Raster.STRIDE));
		var paperScroll = new ScrollView(this);
		paperScroll.addView(horizontal, new ScrollView.LayoutParams(-1, -2));
		return paperScroll;
	}

	private void exportPreview()
	{
		if (raster == null)
		{
			show(string("ui_create_or_import_a_preview_first"));
			return;
		}
		byte[] selected = raster;
		new StudioDialog(this)
		    .setTitle(string("ui_export_preview"))
		    .setItems(new String[] {"PNG", "RAW", "raster1 JSON"},
			          (dialog, index) -> exportRaster(selected, new int[] {5, 6, 9}[index]))
		    .show();
	}

	void exportRaster(byte[] bytes, int format)
	{
		exporting = bytes;
		Intent output = new Intent(Intent.ACTION_CREATE_DOCUMENT);
		output.addCategory(Intent.CATEGORY_OPENABLE);
		output.setType(format == 5 ? "image/png" : format == 9 ? "application/json" : "application/octet-stream");
		output.putExtra(Intent.EXTRA_TITLE, format == 5   ? "Paperang.png"
		                                    : format == 9 ? "Paperang.raster1.json"
		                                                  : "Paperang.raw");
		startActivityForResult(output, format);
	}

	private void savePreview(android.net.Uri uri, int format)
	{
		byte[] bytes = exporting;
		exporting = null;
		if (bytes == null)
			return;
		imports.execute(() -> {
			String result = string("ui_preview_exported");
			try (var output = getContentResolver().openOutputStream(uri))
			{
				if (output == null)
					throw new java.io.IOException();
				if (format == 5)
				{
					if (!Raster.preview(bytes).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output))
					{
						throw new java.io.IOException();
					}
				}
				else
					output.write(format == 9 ? Raster.json(bytes) : bytes);
			}
			catch (Exception error)
			{
				result = string("ui_export_failed");
			}
			String message = result;
			main.post(() -> {
				if (!isDestroyed())
					show(message);
			});
		});
	}

	void saveMaterial(byte[] bytes)
	{
		LinearLayout fields = column();
		var name = new android.widget.EditText(this);
		name.setSingleLine(true);
		name.setHint(string("ui_asset_name"));
		design.input(name);
		name.setId(View.generateViewId());
		TextView nameLabel = label(string("ui_asset_name"), 14);
		nameLabel.setLabelFor(name.getId());
		fields.addView(nameLabel);
		name.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(60)});
		fields.addView(name);
		workspace.form(string("ui_save_to_library"), fields, () -> {
			String value = name.getText().toString().strip();
			if (value.isEmpty())
			{
				name.setError(string("ui_enter_an_asset_name"));
				throw new IllegalArgumentException(string("ui_enter_an_asset_name"));
			}
			try
			{
				materials.save(value, bytes);
				show(string("ui_saved_asset", value));
			}
			catch (java.io.IOException error)
			{
				throw new IllegalArgumentException(string("ui_cannot_save_asset_check_storage"), error);
			}
		});
	}

	void chooseMaterial(java.util.function.Consumer<byte[]> use)
	{
		var entries = materials.entries();
		if (entries.isEmpty())
		{
			new StudioDialog(this)
			    .setTitle(string("asset_library"))
			    .setMessage(string("ui_finish_drawing_then_tap_save_as_asset"))
			    .setPositiveButton(string("close"), null)
			    .show();
			return;
		}
		new StudioDialog(this)
		    .setTitle(string("asset_library"))
		    .setItems(entries.stream().map(MaterialLibrary.Entry::name).toArray(String[] ::new),
			          (dialog, index) -> {
			              var entry = entries.get(index);
			              new StudioDialog(this)
			                  .setTitle(entry.name())
			                  .setItems(new String[] {string("ui_use_asset"), string("ui_view_bitmap"), string("ui_export_raster1_json"), string("ui_delete_asset")},
							            (actions, choice) -> {
				                            if (choice == 3)
				                            {
					                            confirmDelete(string("ui_delete_asset_alt"),
												              () -> materials.delete(entry), () -> chooseMaterial(use));
					                            return;
				                            }
				                            try
				                            {
					                            byte[] bytes = materials.read(entry);
					                            if (choice == 0)
						                            use.accept(bytes);
					                            if (choice == 1)
						                            inspectRaster(entry.name(), bytes);
					                            if (choice == 2)
						                            exportRaster(bytes, 9);
				                            }
				                            catch (Exception error)
				                            {
					                            show(string("ui_cannot_read_asset"));
				                            }
			                            })
			                  .show();
		              })
		    .setNegativeButton(string("close"), null)
		    .show();
	}

	private void confirmDelete(String title, java.util.function.BooleanSupplier delete, Runnable done)
	{
		new StudioDialog(this)
		    .setTitle(title)
		    .setNegativeButton(string("cancel"), null)
		    .setPositiveButton(
		        string("ui_delete"),
		        (dialog, which) -> {
			        if (delete.getAsBoolean())
				        done.run();
			        else
				        new StudioDialog(this).setMessage(string("ui_deletion_failed_try_again")).setPositiveButton(string("close"), null).show();
		        })
		    .show();
	}

	void presets()
	{
		new StudioDialog(this)
		    .setTitle(string("ui_workspace_presets"))
		    .setItems(new String[] {string("ui_default"), string("ui_photo"), string("ui_label"), string("ui_line_art"), string("ui_import_preset"), string("ui_export_preset")},
			          (dialog, item) -> {
			              if (item >= 4)
			              {
				              Intent picker =
				                  new Intent(item == 4 ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT);
				              picker.addCategory(Intent.CATEGORY_OPENABLE);
				              picker.setType(item == 4 ? "*/*" : "application/json");
				              if (item == 5)
				              {
					              exportingPreset = workspace.preset(settings);
					              picker.putExtra(Intent.EXTRA_TITLE, "Paperang-preset.json");
				              }
				              startActivityForResult(picker, item == 4 ? 7 : 8);
				              return;
			              }
			              var layout = switch (item)
			              {
				              case 2 ->
					              new PaperRenderer.LayoutOptions(0, 0, Raster.WIDTH, 1, 42, 4, "sans-serif", true, 0, 0, 400);
				              default -> PaperRenderer.LayoutOptions.DEFAULT;
			              };
			              var tone = switch (item)
			              {
				              case 1 -> new PaperRenderer.Tone(1, 128, 0, 1.1, 1, false);
				              case 3 -> new PaperRenderer.Tone(0, 160, 0, 1, 1, false);
				              default -> PaperRenderer.Tone.DEFAULT;
			              };
			              applyPreset(new WorkspacePreset(layout, tone, PrintOptions.DEFAULT));
		              })
		    .show();
	}

	private void applyPreset(WorkspacePreset preset)
	{
		settings = preset.print();
		workspace.apply(preset);
		show(string("ui_preset_applied"));
	}

	private void transferPreset(android.net.Uri uri, boolean save)
	{
		WorkspacePreset exported = exportingPreset;
		exportingPreset = null;
		imports.execute(() -> {
			try
			{
				if (save)
				{
					if (exported == null)
						return;
					try (var stream = getContentResolver().openOutputStream(uri))
					{
						if (stream == null)
							throw new java.io.IOException();
						stream.write(exported.json().toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));
					}
					main.post(() -> {
						if (!isDestroyed())
							show(string("ui_preset_exported"));
					});
				}
				else
				{
					WorkspacePreset preset;
					try (var stream = getContentResolver().openInputStream(uri))
					{
						if (stream == null)
							throw new java.io.IOException();
						byte[] bytes = stream.readNBytes(128000);
						if (bytes.length == 128000)
							throw new IllegalArgumentException(string("ui_preset_too_large"));
						preset = WorkspacePreset.read(
						    new org.json.JSONObject(new String(bytes, java.nio.charset.StandardCharsets.UTF_8)));
					}
					main.post(() -> {
						if (!isDestroyed())
							applyPreset(preset);
					});
				}
			}
			catch (Exception error)
			{
				main.post(() -> {
					if (!isDestroyed())
						show(save ? string("ui_cannot_export_preset") : string("ui_cannot_read_preset"));
				});
			}
		});
	}

	private void printSettings()
	{
		LinearLayout form = column();
		var copies = workspace.field(form, string("ui_copies"), settings.copies());
		var density = workspace.field(form, string("ui_density"), settings.density());
		var before = workspace.field(form, string("ui_feed_before_lines"), settings.before());
		var after = workspace.field(form, string("ui_feed_after_lines"), settings.after());
		var between = workspace.check(string("ui_feed_between_copies"), settings.between());
		form.addView(between);
		Button applyDensity = button(string("ui_apply_and_verify_density"), () -> {
			if (session == null || !session.canPrint())
				return;
			int value;
			try
			{
				value = workspace.number(density, 0, 100);
			}
			catch (IllegalArgumentException error)
			{
				return;
			}
			P2Session printer = session;
			new StudioDialog(this)
			    .setTitle(string("ui_set_density", value))
			    .setNegativeButton(string("cancel"), null)
			    .setPositiveButton(string("ui_apply"),
				                   (dialog, which) -> {
				                       if (session == printer)
					                       printer.applyDensity(value);
			                       })
			    .show();
		});
		applyDensity.setEnabled(session != null && session.canPrint());
		form.addView(applyDensity);
		workspace.form(string("ui_print_settings"), form, () -> {
			settings = new PrintOptions(workspace.number(copies, 1, 20), workspace.number(density, 0, 100),
			                            workspace.number(before, 0, 2000), workspace.number(after, 0, 2000),
			                            between.isChecked());
			refreshButtons();
		});
	}

	private void feedPaper()
	{
		P2Session printer = session;
		if (printer == null || !printer.canPrint())
			return;
		LinearLayout form = column();
		var lines = workspace.field(form, string("ui_feed_lines"), Math.max(1, settings.after()));
		workspace.form(string("ui_confirm_feed"), form, () -> {
			int count = workspace.number(lines, 1, 2000);
			if (session != printer || !printer.canPrint())
				return;
			String id = history.start(string("ui_manual_feed"), string("ui_feed_lines") + " · " + count);
			printer.feedPaper(count, outcome -> finishHistory(id, outcome));
		});
	}

	private void finishHistory(String id, String outcome)
	{
		history.finish(id, outcome);
		if (historyPanel.getVisibility() == android.view.View.VISIBLE)
			showHistory();
	}

	private void showMaterials()
	{
		materialPanel.removeAllViews();
		var header = card(materialPanel, string("saved_assets"));
		var entries = materials.entries();
		header.addView(
		    label(entries.isEmpty() ? string("ui_finish_a_drawing_and_tap_save_as_asset") : string("ui_asset_count", entries.size()), 14));
		for (var entry : entries)
		{
			var row = card(materialPanel, entry.name());
			row.addView(actionRow(button(string("ui_view_asset"), () -> openMaterial(entry)),
			                      button(string("ui_add_to_layout"), () -> useMaterial(entry, bytes -> {
				                             openPage.accept(0);
				                             workspace.insertIllustration(bytes);
			                             }))));
		}
	}

	private void openMaterial(MaterialLibrary.Entry entry)
	{
		useMaterial(
		    entry,
		    bytes
		    -> new StudioDialog(this)
		           .setTitle(entry.name())
		           .setView(rasterView(bytes))
		           .setNegativeButton(
		               string("ui_delete"),
		               (dialog,
					    which) -> confirmDelete(string("ui_delete_this_asset"), () -> materials.delete(entry), this::showMaterials))
		           .setPositiveButton(string("export_json"), (dialog, which) -> exportRaster(bytes, 9))
		           .show());
	}

	private void useMaterial(MaterialLibrary.Entry entry, java.util.function.Consumer<byte[]> use)
	{
		try
		{
			use.accept(materials.read(entry));
		}
		catch (Exception error)
		{
			new StudioDialog(this).setMessage(string("ui_cannot_read_asset")).setPositiveButton(string("close"), null).show();
		}
	}

	private void showPrintedContent(String title, String id) throws Exception
	{
		byte[] bytes = history.raster(id);
		var body = column();
		body.addView(rasterView(bytes), new LinearLayout.LayoutParams(-1, 0, 1));
		var popup = new android.app.Dialog[1];
		body.addView(button(string("ui_restore_and_edit"), () -> {
			popup[0].dismiss();
			new StudioDialog(this)
			    .setTitle(string("ui_restore_print_job"))
			    .setMessage(string("ui_this_replaces_the_current_content_in_that_mode"))
			    .setNegativeButton(string("cancel"), null)
			    .setPositiveButton(string("ui_restore"), (dialog, which) -> restorePrint(id, bytes))
			    .show();
		}));
		body.addView(button(string("ui_insert_as_illustration"), () -> {
			popup[0].dismiss();
			openPage.accept(0);
			workspace.insertIllustration(bytes);
		}));
		popup[0] = new StudioDialog(this).setTitle(title).setView(body).setPositiveButton(string("close"), null).show();
	}

	private void restorePrint(String id, byte[] bytes)
	{
		imports.execute(() -> {
			try
			{
				PrintDraft draft = history.draft(id);
				main.post(() -> {
					if (isDestroyed())
						return;
					if (draft != null)
						settings = draft.preset().print();
					openPage.accept(0);
					workspace.restore(draft, bytes);
				});
			}
			catch (Exception error)
			{
				main.post(() -> {
					if (!isDestroyed())
						new StudioDialog(this).setMessage(string("ui_cannot_open_editable_job")).setPositiveButton(string("close"), null).show();
				});
			}
		});
	}

	private void showHistory()
	{
		historyPanel.removeAllViews();
		var rows = history.rows();
		var heading = card(historyPanel, string("local_history"));
		heading.addView(label(rows.length() == 0 ? string("ui_print_and_feed_history_appears_here") : string("ui_history_count", rows.length()), 14));
		var date = java.text.DateFormat.getDateTimeInstance();
		for (int i = 0; i < rows.length(); i++)
		{
			var row = rows.optJSONObject(i);
			if (row == null)
				continue;
			var entry = card(historyPanel, row.optString("title"));
			entry.setBackground(new PaperSurface(color(SURFACE), color(DIVIDER),
			        getResources().getDisplayMetrics().density));
			entry.setPadding(dp(16), dp(12), dp(16), dp(21));
			entry.addView(label(row.optString("detail"), 14));
			String outcome = switch (row.optString("status"))
			{
			case "发送中" -> string("history_sending");
			case "应用退出，发送结果未知" -> string("history_interrupted");
			case "已发送，请核对纸面" -> string("ble_sent");
			default -> row.optString("status");
			};
			entry.addView(label(outcome, 15));
			TextView time = label(date.format(new java.util.Date(row.optLong("time"))), 12);
			time.setTextColor(color(MUTED));
			entry.addView(time);
			String id = row.optString("id");
			Button delete =
			    button(string("ui_delete_record"),
				       () -> confirmDelete(string("ui_delete_this_record_and_its_content"), () -> history.delete(id), this::showHistory));
			design.button(delete, StudioDesign.Action.DESTRUCTIVE);
			delete.setEnabled(!"发送中".equals(row.optString("status")));
			if (history.hasRaster(id))
			{
				Button content = button(string("ui_view_print_content"), () -> {
					try
					{
						showPrintedContent(row.optString("title"), id);
					}
					catch (Exception error)
					{
						new StudioDialog(this).setMessage(string("ui_cannot_load_print_content")).setPositiveButton(string("close"), null).show();
					}
				});
				entry.addView(actionRow(content, delete));
			}
			else
				entry.addView(delete);
		}
	}

	@Override protected void onDestroy()
	{
		stopScan();
		if (session != null)
			session.close();
		workspace.cancelPendingPreview();
		imports.shutdownNow();
		main.removeCallbacksAndMessages(null);
		super.onDestroy();
	}
}
