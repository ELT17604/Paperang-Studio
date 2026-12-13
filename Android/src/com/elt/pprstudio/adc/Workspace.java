package com.elt.pprstudio.adc;

import static com.elt.pprstudio.adc.StudioDesign.Role.*;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

final class Workspace
{
	private final MainActivity app;
	private final PaperComposition composition = new PaperComposition();
	private PaperRenderer.LayoutOptions layout = PaperRenderer.LayoutOptions.DEFAULT;
	private PaperRenderer.Tone tone = PaperRenderer.Tone.DEFAULT;
	private final EditText text;
	private final LinearLayout tools;
	private final PaperView paper;
	private int mode;
	private final android.widget.Button[] modes = new android.widget.Button[5];
	private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
	private final Runnable renderLater = () -> render(false);
	private Bitmap image;
	private byte[] imported;
	private String importedName;
	private PaperComposition.Layer selected;
	private android.widget.Button editButton;
	private android.widget.Button duplicateButton;
	private boolean snap = true;
	private int printedRows;
	private android.widget.TextView lengthLabel;
	private View lengthGauge;
	private byte[] drawing;

	Workspace(MainActivity app, LinearLayout page)
	{
		this.app = app;
		String[] names = {app.string("editor_text"), app.string("editor_image"),
		                  app.string("editor_layout"), app.string("editor_raster"), app.string("editor_drawing")};
		for (int i = 0; i < modes.length; i++)
		{
			int index = i;
			modes[i] = app.button(names[i], () -> selectMode(index));
			modes[i].setPadding(app.dp(4), 0, app.dp(4), 0);
			app.setSelectedStyle(modes[i], i == mode);
		}
		page.addView(app.actionRow(modes));
		tools = app.column();
		page.addView(tools);
		text = new EditText(app);
		text.setHint(app.string("text_hint"));
		text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
		text.setMinLines(4);
		text.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
		app.design().input(text);
		text.setId(View.generateViewId());
		text.addTextChangedListener(new android.text.TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after)
			{
			}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count)
			{
				changed();
			}
			@Override public void afterTextChanged(android.text.Editable editable)
			{
			}
		});
		paper = new PaperView();
		showMode();
	}

	private void selectMode(int index)
	{
		if (index == mode)
			return;
		mode = index;
		for (int i = 0; i < modes.length; i++)
			app.setSelectedStyle(modes[i], i == mode);
		showMode();
		changed();
	}

	WorkspacePreset preset(PrintOptions print)
	{
		return new WorkspacePreset(layout, tone, print);
	}

	void apply(WorkspacePreset preset)
	{
		layout = preset.layout();
		tone = preset.tone();
		if (mode != 3)
			changed();
	}

	private void showMode()
	{
		tools.removeAllViews();
		lengthLabel = null;
		lengthGauge = null;
		switch (mode)
		{
		case 0 ->
		{
			var textLabel = app.label(app.string("print_content"), 14);
			textLabel.setLabelFor(text.getId());
			tools.addView(textLabel);
			tools.addView(withRuler(text));
			tools.addView(app.button(app.string("text_layout"), this::layoutSettings));
		}
		case 1 ->
		{
			var thumbnail = new android.widget.ImageView(app);
			thumbnail.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
			thumbnail.setImageBitmap(image);
			thumbnail.setContentDescription(image == null ? app.string("no_image") : app.string("ui_original"));
			thumbnail.setMinimumHeight(app.dp(140));
			if (image == null) tools.addView(app.label(app.string("no_image"), 14));
			thumbnail.setMaxHeight(app.dp(190));
			thumbnail.setAdjustViewBounds(true);
			tools.addView(withRuler(thumbnail));
			tools.addView(app.actionRow(app.button(image == null ? app.string("select_image") : app.string("replace_image"), () -> app.pickImage(false)),
			                            app.button(app.string("image_layout"), this::layoutSettings)));
		}
		case 2 ->
		{
			tools.addView(toolbar(app.button(app.string("add_object"), this::addMenu), app.button(app.string("paper"), this::paperSettings),
			                      app.button(app.string("layers"), this::chooseLayer)));
			var canvasSize = new LinearLayout.LayoutParams(-1, app.dp(360));
			canvasSize.setMargins(0, app.dp(8), 0, app.dp(8));
			tools.addView(paper, canvasSize);
			lengthLabel = app.label("", 13);
			editButton = app.button(app.string("properties"), this::editLayer);
			duplicateButton = app.button(app.string("duplicate"), this::duplicateLayer);
			tools.addView(toolbar(editButton, duplicateButton, app.button(app.string("fit_paper"), paper::resetViewport)));
			tools.addView(app.label(app.string("ui_drag_objects_or_handles_use_two_fingers_to_pan_or_zo"), 13));
			selectionChanged();
		}
		case 3 -> tools.addView(app.button(app.string("import_raster"), app::openDocument));
		case 4 ->
		{
			tools.addView(app.button(app.string(drawing == null ? "full_screen_drawing" : "continue_drawing"),
			                         () -> DrawingEditor.open(app, drawing, bytes -> {
				                         drawing = bytes;
				                         showMode();
				                         changed();
			                         })));
			if (drawing != null)
			{
				tools.addView(app.actionRow(app.button(app.string("save_asset"), () -> app.saveMaterial(drawing)),
				                            app.button(app.string("export_json"), () -> app.exportRaster(drawing, 9))));
				tools.addView(app.button(app.string("insert_layout"), () -> {
					selectMode(2);
					add(PaperComposition.PHOTO, Raster.bitmap(drawing, Color.TRANSPARENT));
				}));
			}
			tools.addView(app.button(app.string("asset_library"), () -> app.chooseMaterial(bytes -> {
				drawing = bytes;
				showMode();
				changed();
			})));
		}
		default ->
		{
		}
		}
		if (lengthLabel != null)
		{
			tools.addView(lengthLabel);
			updatePaperLength(printedRows);
		}
		if (mode < 3)
		{
			tools.addView(app.actionRow(app.button(app.string("tone_settings"), this::toneSettings), app.button(app.string("presets"), app::presets)));
		}
		tools.addView(app.button(app.string("view_preview"), () -> {
			if (mode != 3)
				render(true);
			app.jumpToPreview();
		}));
	}

	private LinearLayout withRuler(View editor)
	{
		// Removing the ruler row leaves its editor attached to it.
		if (editor.getParent() instanceof ViewGroup previousRow)
		{
			previousRow.removeView(editor);
		}
		var row = new LinearLayout(app);
		row.addView(editor, new LinearLayout.LayoutParams(0, -2, 1));
		lengthGauge = new View(app) {
			private final PaperRuler ruler = new PaperRuler(app);

			@Override protected void onDraw(Canvas canvas)
			{
				if (printedRows == 0)
					return;
				int inset = app.dp(14);
				float scale = (getHeight() - 2f * inset) / printedRows;
				ruler.draw(canvas, app.dp(13), inset, scale, printedRows, getHeight(), printedRows);
			}
		};
		row.addView(lengthGauge, new LinearLayout.LayoutParams(app.dp(43), -1));
		lengthLabel = app.label("", 13);
		return row;
	}

	void updatePaperLength(int rows)
	{
		printedRows = rows;
		if (lengthLabel != null)
		{
			String value = rows > 0 ? app.string("paper_length", rows / PaperRuler.DOTS_PER_MM, rows)
			                        : app.string("paper_length_empty");
			lengthLabel.setText(value);
			if (lengthGauge != null)
				lengthGauge.invalidate();
		}
		paper.invalidate();
	}

	private void changed()
	{
		app.invalidatePreview();
		main.removeCallbacks(renderLater);
		main.postDelayed(renderLater, 250);
	}

	void cancelPendingPreview()
	{
		main.removeCallbacks(renderLater);
	}

	void setRaster(String name, byte[] bytes)
	{
		importedName = name;
		imported = bytes;
		render(false);
	}

	// Keep every editor's content when Android recreates the activity for appearance.
	record Retained(int mode, String text, Bitmap image, byte[] imported, String importedName,
	                byte[] drawing, PaperComposition paper, int selection, boolean snap,
	                PaperRenderer.LayoutOptions layout, PaperRenderer.Tone tone) {}

	Retained retain()
	{
		return new Retained(mode, text.getText().toString(), image, imported, importedName, drawing,
		                    composition.snapshot(), composition.layers.indexOf(selected), snap, layout, tone);
	}

	void restore(Retained state)
	{
		image = state.image();
		imported = state.imported();
		importedName = state.importedName();
		drawing = state.drawing();
		layout = state.layout();
		tone = state.tone();
		snap = state.snap();
		composition.height = state.paper().height;
		composition.autoLength = state.paper().autoLength;
		composition.layers.addAll(state.paper().layers);
		selected = state.selection() < 0 ? null : composition.layers.get(state.selection());
		text.setText(state.text());
		selectMode(state.mode());
		changed();
	}

	PrintDraft draft(PrintOptions print)
	{
		return new PrintDraft(mode, preset(print), text.getText().toString(), image,
		                      mode == 2 ? composition.snapshot() : null);
	}

	void restore(PrintDraft draft, byte[] bytes)
	{
		if (draft == null || draft.mode() == 3)
		{
			composition.layers.clear();
			composition.height = bytes.length / Raster.STRIDE;
			composition.autoLength = false;
			var layer = new PaperComposition.Layer(PaperComposition.PHOTO, 0, Raster.preview(bytes));
			layer.bounds.set(0, 0, Raster.WIDTH, composition.height);
			composition.layers.add(layer);
			tone = PaperRenderer.Tone.DEFAULT;
			selected = layer;
			paper.resetViewport();
			selectMode(2);
			selectionChanged();
			changed();
			return;
		}
		layout = draft.preset().layout();
		tone = draft.preset().tone();
		switch (draft.mode())
		{
		case 0 -> text.setText(draft.text());
		case 1 -> image = draft.image();
		case 2 ->
		{
			composition.height = draft.paper().height;
			composition.autoLength = draft.paper().autoLength;
			composition.layers.clear();
			composition.layers.addAll(draft.paper().layers);
			selected = null;
			paper.resetViewport();
		}
		case 4 -> drawing = bytes;
		default -> throw new IllegalArgumentException(app.string("ui_cannot_restore_job"));
		}
		selectMode(draft.mode());
		showMode();
		changed();
	}

	void insertIllustration(byte[] bytes)
	{
		selectMode(2);
		add(PaperComposition.PHOTO, Raster.bitmap(bytes, Color.TRANSPARENT));
	}

	private void render(boolean explicit)
	{
		main.removeCallbacks(renderLater);
		PaperRenderer.LayoutOptions settings = layout;
		PaperRenderer.Tone conversion = tone;
		switch (mode)
		{
		case 0 ->
		{
			String value = text.getText().toString();
			if (!explicit && value.isBlank())
				return;
			app.generate(app.string("editor_text"), () -> PaperRenderer.text(value, settings, conversion));
		}
		case 1 ->
		{
			Bitmap source = image;
			if (source == null)
			{
				if (explicit)
					app.show(app.string("ui_choose_an_image_first"));
			}
			else
				app.generate(app.string("editor_image"), () -> PaperRenderer.image(source, settings, conversion));
		}
		case 2 ->
		{
			if (!explicit && composition.layers.isEmpty())
				return;
			PaperComposition snapshot = composition.snapshot();
			app.generate(app.string("editor_layout"), () -> snapshot.raster(conversion));
		}
		case 3 ->
		{
			byte[] bytes = imported;
			if (bytes != null)
				app.generate(importedName, () -> bytes);
		}
		case 4 ->
		{
			byte[] bytes = drawing;
			if (bytes != null)
				app.generate(app.string("editor_drawing"), () -> bytes);
		}
		default ->
		{
		}
		}
	}

	void setImage(Bitmap bitmap, boolean layer)
	{
		if (layer)
			add(PaperComposition.PHOTO, bitmap);
		else
		{
			image = bitmap;
			if (mode == 1)
				showMode();
			changed();
		}
		app.show(app.string("ui_image_loaded"));
	}

	private void add(int kind, Bitmap bitmap)
	{
		if (composition.layers.size() >= 24)
		{
			app.show(app.string("ui_up_to_24_layers_per_sheet"));
			return;
		}
		int height = kind == PaperComposition.QR ? 220 : kind == PaperComposition.PHOTO ? 180 : 80;
		int top = Math.max(0, Math.min(composition.height - height, 24 + (composition.layers.size() % 8) * 16));
		var layer = new PaperComposition.Layer(kind, top, bitmap);
		layer.bounds.bottom = Math.min(layer.bounds.bottom, composition.height);
		editLayer(layer, true);
	}

	private LinearLayout toolbar(View... controls)
	{
		LinearLayout row = new LinearLayout(app);
		for (View control : controls)
		{
			var params = new LinearLayout.LayoutParams(0, -2, 1);
			params.setMargins(app.dp(2), 0, app.dp(2), 0);
			row.addView(control, params);
		}
		return row;
	}

	private void addMenu()
	{
		new StudioDialog(app)
		    .setTitle(app.string("ui_add_to_sheet"))
		    .setItems(new String[] {app.string("ui_text_box"), app.string("ui_label"), app.string("ui_image"), app.string("ui_qr_code"), app.string("ui_saved_drawings")},
			          (dialog, item) -> {
			              if (item == PaperComposition.PHOTO)
				              app.pickImage(true);
			              else if (item == 4)
				              app.chooseMaterial(
				                  bytes -> add(PaperComposition.PHOTO, Raster.bitmap(bytes, Color.TRANSPARENT)));
			              else
				              add(item, null);
		              })
		    .show();
	}

	private void paperSettings()
	{
		LinearLayout fields = app.column();
		CheckBox auto = check(app.string("ui_trim_blank_rows"), composition.autoLength);
		fields.addView(auto);
		EditText height = field(fields, app.string("ui_paper_length_dots"), Math.max(120, composition.height));
		height.setEnabled(!auto.isChecked());
		auto.setOnCheckedChangeListener((button, checked) -> height.setEnabled(!checked));
		CheckBox guides = check(app.string("ui_snap_to_center"), snap);
		fields.addView(guides);
		form(app.string("ui_paper"), fields, () -> {
			int rows = auto.isChecked() ? Raster.MAX_HEIGHT : number(height, 120, 1400);
			if (composition.layers.stream().anyMatch(layer -> layer.bounds.bottom > rows))
			{
				height.setError(app.string("ui_move_all_layers_inside_the_new_page_first"));
				throw new IllegalArgumentException(app.string("ui_paper_too_short"));
			}
			if (rows != composition.height || composition.autoLength != auto.isChecked())
			{
				composition.height = rows;
				composition.autoLength = auto.isChecked();
				paper.resetViewport();
				changed();
			}
			snap = guides.isChecked();
		});
	}

	private void duplicateLayer()
	{
		if (selected == null)
			return;
		if (composition.layers.size() >= 24)
		{
			app.show(app.string("ui_up_to_24_layers_per_sheet"));
			return;
		}
		var copy = selected.snapshot();
		copy.bounds.offsetTo(Math.min(copy.bounds.left + 16, Raster.WIDTH - copy.bounds.width()),
		                     Math.min(copy.bounds.top + 16, composition.height - copy.bounds.height()));
		composition.layers.add(copy);
		selected = copy;
		selectionChanged();
		changed();
	}

	private void selectionChanged()
	{
		if (editButton != null)
			editButton.setEnabled(selected != null);
		if (duplicateButton != null)
			duplicateButton.setEnabled(selected != null);
		paper.invalidate();
	}

	private void chooseLayer()
	{
		if (composition.layers.isEmpty())
		{
			app.show(app.string("ui_no_layers_yet"));
			return;
		}
		String[] names = composition.layers.stream().map(layer -> switch (layer.kind) {
			case PaperComposition.PHOTO -> app.string("ui_image");
			case PaperComposition.QR -> app.string("ui_qr_code") + " · " + layer.text;
			default -> layer.text.toString();
        }).toArray(String[]::new);
		new StudioDialog(app)
		    .setTitle(app.string("ui_layers_back_to_front"))
		    .setItems(names,
			          (dialog, index) -> {
			              selected = composition.layers.get(index);
			              selectionChanged();
			              editLayer();
		              })
		    .show();
	}

	private void editLayer()
	{
		PaperComposition.Layer layer = selected;
		if (layer == null)
		{
			app.show(app.string("ui_select_an_object_or_layer_first"));
			return;
		}
		editLayer(layer, false);
	}

	private void editLayer(PaperComposition.Layer layer, boolean inserting)
	{
		LinearLayout form = app.column();
		EditText x = field(form, "X", (int)layer.bounds.left);
		EditText y = field(form, "Y", (int)layer.bounds.top);
		EditText width = field(form, app.string("ui_width"), (int)layer.bounds.width());
		EditText height = field(form, app.string("ui_height"), (int)layer.bounds.height());
		EditText content = new EditText(app);
		app.design().input(content);
		content.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
		content.setText(layer.text);
		if (layer.kind != PaperComposition.PHOTO)
			labeled(form, layer.kind == PaperComposition.QR ? app.string("ui_qr_content") : app.string("ui_layer_text"), content);
		Spinner alignment = choice(app.string("ui_align_left"), app.string("ui_center"), app.string("ui_align_right"));
		alignment.setSelection(layer.style.align());
		Spinner formats = choice(app.string("ui_plain_text"), app.string("ui_web_link"), app.string("ui_email"));
		formats.setSelection(layer.qr.format());
		Spinner correction = choice("L", "M", "Q", "H");
		correction.setSelection(java.util.List.of("L", "M", "Q", "H").indexOf(layer.qr.correction().name()));
		Spinner shape = choice(app.string("ui_square"), app.string("ui_rounded"), app.string("ui_dots"));
		shape.setSelection(layer.qr.shape());
		CheckBox border = check(app.string("ui_show_border"), layer.qr.border());
		if (layer.kind == PaperComposition.QR)
		{
			labeled(form, app.string("ui_content_type"), formats);
			labeled(form, app.string("ui_correction"), correction);
			labeled(form, app.string("ui_module_shape"), shape);
			form.addView(border);
		}
		else if (layer.kind != PaperComposition.PHOTO)
		{
			labeled(form, app.string("ui_alignment"), alignment);
			form.addView(app.button(app.string("ui_style_selected_text"), () -> spanStyle(content)));
		}
		Spinner order = choice(app.string("ui_keep_order"), app.string("ui_bring_to_front"), app.string("ui_send_to_back"), app.string("ui_move_up"), app.string("ui_move_down"));
		if (!inserting)
			labeled(form, app.string("ui_layer_order"), order);
		Dialog editor = form(inserting ? app.string("ui_insert_layer") : app.string("ui_layer_properties"), form, () -> {
			int left = number(x, 0, 575);
			int top = number(y, 0, composition.height - 1);
			int w = number(width, 12, Raster.WIDTH - left);
			int h = number(height, 12, composition.height - top);
			if (content.length() > 10000)
				throw new IllegalArgumentException(app.string("ui_maximum_10_000_characters"));
			var qr = new QrMark(formats.getSelectedItemPosition(),
			                    ErrorCorrectionLevel.valueOf(correction.getSelectedItem().toString()),
			                    shape.getSelectedItemPosition(), border.isChecked());
			if (layer.kind == PaperComposition.QR)
			{
				try
				{
					qr.validate(content.getText().toString(), Math.min(w, h));
				}
				catch (IllegalArgumentException error)
				{
					content.setError(error.getMessage());
					throw error;
				}
			}
			layer.bounds.set(left, top, left + w, top + h);
			layer.text = new SpannableString(content.getText());
			layer.style = new PaperRenderer.LayoutOptions(0, 0, w, alignment.getSelectedItemPosition(), 30, 4,
			                                              "sans-serif", false, 0, 0, 400);
			layer.qr = qr;
			if (inserting)
				composition.layers.add(layer);
			else
				reorder(layer, order.getSelectedItemPosition());
			selected = layer;
			changed();
			selectionChanged();
		});
		if (!inserting)
			form.addView(app.button(app.string("ui_delete_layer"),
			                        ()
			                            -> new StudioDialog(app)
			                                   .setTitle(app.string("ui_delete_selected_layer"))
			                                   .setNegativeButton(app.string("cancel"), null)
			                                   .setPositiveButton(app.string("ui_delete"),
			                                                      (dialog, which) -> {
				                                                      composition.layers.remove(layer);
				                                                      changed();
				                                                      selected = null;
				                                                      editor.dismiss();
				                                                      selectionChanged();
			                                                      })
			                                   .show()));
	}

	private void reorder(PaperComposition.Layer layer, int operation)
	{
		int current = composition.layers.indexOf(layer);
		int last = composition.layers.size() - 1;
		int destination = switch (operation)
		{
			case 1 -> last;
			case 2 -> 0;
			case 3 -> Math.min(last, current + 1);
			case 4 -> Math.max(0, current - 1);
			default -> current;
		};
		if (destination == current)
			return;
		composition.layers.remove(current);
		composition.layers.add(destination, layer);
	}

	private void spanStyle(EditText content)
	{
		int start = Math.min(content.getSelectionStart(), content.getSelectionEnd());
		int end = Math.max(content.getSelectionStart(), content.getSelectionEnd());
		if (start < 0 || end <= start)
		{
			content.setError(app.string("ui_select_text_first"));
			return;
		}
		LinearLayout form = app.column();
		EditText size = field(form, app.string("ui_font_size_dots"), 30);
		Spinner family = choice("sans-serif", "serif", "monospace", "sans-serif-condensed");
		CheckBox bold = check(app.string("ui_bold"), false);
		CheckBox italic = check(app.string("ui_italic"), false);
		form.addView(family);
		form.addView(bold);
		form.addView(italic);
		form(app.string("ui_font_and_style"), form, () -> {
			int value = number(size, 8, 96);
			var editable = content.getText();
			replaceSpan(editable, new TypefaceSpan(family.getSelectedItem().toString()), start, end);
			replaceSpan(editable, new AbsoluteSizeSpan(value), start, end);
			int style = (bold.isChecked() ? 1 : 0) | (italic.isChecked() ? 2 : 0);
			replaceSpan(editable, new StyleSpan(style), start, end);
		});
	}

	private static void replaceSpan(android.text.Editable text, android.text.style.CharacterStyle style, int start,
	                                int end)
	{
		for (var span : text.getSpans(start, end, style.getClass()))
		{
			int from = text.getSpanStart(span);
			int to = text.getSpanEnd(span);
			text.removeSpan(span);
			if (from < start)
				text.setSpan(span, from, start, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			if (to > end)
			{
				android.text.style.CharacterStyle tail;
				if (span instanceof TypefaceSpan typeface)
					tail = new TypefaceSpan(typeface.getFamily());
				else if (span instanceof AbsoluteSizeSpan size)
					tail = new AbsoluteSizeSpan(size.getSize());
				else
					tail = new StyleSpan(((StyleSpan)span).getStyle());
				text.setSpan(tail, end, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			}
		}
		text.setSpan(style, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
	}

	private void layoutSettings()
	{
		LinearLayout form = app.column();
		EditText mx = field(form, app.string("ui_side_margins"), layout.marginX());
		EditText my = field(form, app.string("ui_vertical_margins"), layout.marginY());
		EditText width = field(form, app.string("ui_content_width"), layout.width());
		Spinner align = choice(app.string("ui_align_left"), app.string("ui_center"), app.string("ui_align_right"));
		align.setSelection(layout.align());
		labeled(form, app.string("ui_alignment_alt"), align);
		boolean photo = mode == 1;
		EditText size = photo ? null : field(form, app.string("ui_font_size_dots"), layout.fontSize());
		EditText spacing = photo ? null : field(form, app.string("ui_line_spacing_dots"), layout.spacing());
		EditText family = new EditText(app);
		app.design().input(family);
		family.setText(layout.family());
		CheckBox bold = check(app.string("ui_bold"), layout.bold());
		Spinner rotation = choice("0°", "90°", "180°", "270°");
		Spinner fit = choice(app.string("ui_fit_paper"), app.string("ui_original_pixels"), app.string("ui_crop_to_fill"));
		rotation.setSelection(layout.rotation() / 90);
		fit.setSelection(layout.fit());
		EditText crop = null;
		if (photo)
		{
			labeled(form, app.string("ui_rotate"), rotation);
			labeled(form, app.string("ui_scaling"), fit);
			crop = field(form, app.string("ui_crop_height_px"), layout.cropHeight());
		}
		else
		{
			labeled(form, app.string("ui_font_family_sans_serif_serif_monospace"), family);
			form.addView(bold);
		}
		EditText cropHeight = crop;
		form(photo ? app.string("ui_image_layout") : app.string("ui_text_layout"), form, () -> {
			int margin = number(mx, 0, 120);
			layout = new PaperRenderer.LayoutOptions(
			    margin, number(my, 0, 200), number(width, 48, 576 - 2 * margin), align.getSelectedItemPosition(),
			    photo ? layout.fontSize() : number(size, 8, 96), photo ? layout.spacing() : number(spacing, 0, 40),
			    family.getText().toString(), bold.isChecked(), rotation.getSelectedItemPosition() * 90,
			    fit.getSelectedItemPosition(), photo ? number(cropHeight, 24, 1400) : layout.cropHeight());
			changed();
		});
	}

	private void toneSettings()
	{
		LinearLayout form = app.column();
		Spinner method = choice(app.string("ui_threshold"), "Floyd–Steinberg", app.string("ui_ordered"));
		method.setSelection(tone.method());
		labeled(form, app.string("ui_conversion"), method);
		EditText threshold = field(form, app.string("ui_threshold"), tone.threshold());
		EditText brightness = field(form, app.string("ui_brightness"), tone.brightness());
		EditText contrast = field(form, app.string("ui_contrast"), (int)Math.round(tone.contrast() * 100));
		EditText gamma = field(form, app.string("ui_gamma"), (int)Math.round(tone.gamma() * 100));
		CheckBox invert = check(app.string("ui_invert"), tone.invert());
		form.addView(invert);
		form(app.string("ui_monochrome"), form, () -> {
			tone = new PaperRenderer.Tone(method.getSelectedItemPosition(), number(threshold, 0, 255),
			                              number(brightness, -100, 100), number(contrast, 20, 300) / 100d,
			                              number(gamma, 20, 300) / 100d, invert.isChecked());
			changed();
		});
	}

	Spinner choice(String... values)
	{
		Spinner spinner = new Spinner(app, Spinner.MODE_DROPDOWN);
		spinner.setBackground(app.design().surface(SURFACE, StudioDesign.CONTROL, OUTLINE, 1));
		spinner.setPadding(app.dp(10), 0, app.dp(10), 0);
		spinner.setPopupBackgroundDrawable(app.shape(app.color(SURFACE), StudioDesign.CARD));
		ArrayAdapter<String> adapter = new ArrayAdapter<>(app, android.R.layout.simple_spinner_dropdown_item, values);
		adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
		spinner.setAdapter(adapter);
		spinner.setTooltipText(app.string("ui_tap_to_select"));
		spinner.setMinimumHeight(app.dp(48));
		return spinner;
	}

	CheckBox check(String title, boolean checked)
	{
		CheckBox check = new CheckBox(app);
		check.setText(title);
		check.setChecked(checked);
		check.setMinHeight(app.dp(StudioDesign.TARGET));
		return check;
	}

	EditText field(LinearLayout form, String name, int initial)
	{
		EditText field = new EditText(app);
		app.design().input(field);
		field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
		field.setText(Integer.toString(initial));
		labeled(form, name, field);
		return field;
	}

	private void labeled(LinearLayout form, String name, View control)
	{
		control.setId(View.generateViewId());
		var label = app.label(name, 14);
		label.setLabelFor(control.getId());
		var labelSize = new LinearLayout.LayoutParams(-1, -2);
		if (form.getChildCount() > 0) labelSize.topMargin = app.dp(StudioDesign.XS);
		form.addView(label, labelSize);
		form.addView(control);
	}

	int number(EditText field, int min, int max)
	{
		try
		{
			int value = Integer.parseInt(field.getText().toString().strip());
			if (value >= min && value <= max)
				return value;
		}
		catch (NumberFormatException ignored)
		{
			// Present a field-specific range below.
		}
		field.setError(app.string("ui_number_range", min, max));
		field.requestFocus();
		throw new IllegalArgumentException(app.string("ui_check_the_allowed_range"));
	}

	Dialog form(String title, LinearLayout fields, Runnable save)
	{
		fields.setPadding(0, app.dp(StudioDesign.SM), 0, app.dp(StudioDesign.MD));
		ScrollView scroll = new ScrollView(app);
		scroll.addView(fields);
		var errorMessage = app.label("", 14);
		errorMessage.setTextColor(app.color(ERROR));
		errorMessage.setVisibility(View.GONE);
		errorMessage.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
		fields.addView(errorMessage, 0);
		return new StudioDialog(app)
		    .setTitle(title)
		    .setView(scroll)
		    .setNegativeButton(app.string("cancel"), null)
		    .keepOpenOnApply()
		    .setPositiveButton(app.string("ui_apply"),
		                       (dialog, which) -> {
			                       try
			                       {
				                       save.run();
				                       dialog.dismiss();
			                       }
			                       catch (IllegalArgumentException error)
			                       {
				                       errorMessage.setText(error.getMessage());
				                       errorMessage.setVisibility(View.VISIBLE);
				                       if (fields.findFocus() == null)
					                       scroll.smoothScrollTo(0, 0);
			                       }
		                       })
		    .show();
	}

	private final class PaperView extends View
	{
		private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint backdrop = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final PaperRuler ruler = new PaperRuler(app);
		private PaperGesture gesture;
		private float zoom = 1, offsetX, offsetY;
		private float downX, downY, lastX, lastY;
		private int corner = -1;
		private boolean moved, multiTouch, edited;
		private PaperPlacement original;

		PaperView()
		{
			super(app);
			setContentDescription(app.string("ui_layout_canvas"));
			setBackground(app.shape(app.color(CONTAINER), StudioDesign.CARD));
			setClipToOutline(true);
		}

		private float viewportWidth()
		{
			return Math.max(1, getWidth() - app.dp(43));
		}

		private float scale()
		{
			float margin = app.dp(14) * 2f;
			return zoom * Math.max(0, Math.min((viewportWidth() - margin) / Raster.WIDTH,
			                                   (getHeight() - margin) / composition.height));
		}

		private float left()
		{
			return (viewportWidth() - Raster.WIDTH * scale()) / 2 + offsetX;
		}
		private float top()
		{
			return (getHeight() - composition.height * scale()) / 2 + offsetY;
		}

		private void constrainViewport()
		{
			float horizontal = Math.max(0, (Raster.WIDTH * scale() - viewportWidth()) / 2);
			float vertical = Math.max(0, (composition.height * scale() - getHeight()) / 2);
			offsetX = PaperPlacement.clamp(offsetX, -horizontal, horizontal);
			offsetY = PaperPlacement.clamp(offsetY, -vertical, vertical);
		}

		void resetViewport()
		{
			zoom = 1;
			offsetX = offsetY = 0;
			invalidate();
		}

		@Override protected void onSizeChanged(int w, int h, int oldw, int oldh)
		{
			constrainViewport();
		}

		@Override protected void onDraw(Canvas canvas)
		{
			backdrop.setColor(app.color(DIVIDER));
			int step = app.dp(14);
			for (int y = step / 2; y < getHeight(); y += step)
			{
				for (int x = step / 2; x < getWidth(); x += step)
				{
					canvas.drawCircle(x, y, app.dp(1), backdrop);
				}
			}
			canvas.save();
			canvas.clipRect(0, 0, viewportWidth(), getHeight());
			canvas.translate(left(), top());
			canvas.scale(scale(), scale());
			canvas.clipRect(0, 0, Raster.WIDTH, composition.height);
			composition.draw(canvas, false);
			canvas.restore();
			backdrop.setColor(app.color(CONTAINER));
			canvas.drawRect(viewportWidth(), 0, getWidth(), getHeight(), backdrop);
			ruler.draw(canvas, viewportWidth() + app.dp(8), top(), scale(), composition.height, getHeight(),
			           printedRows);
			if (selected == null)
				return;
			canvas.save();
			canvas.clipRect(0, 0, viewportWidth(), getHeight());
			var box = selected.bounds;
			float l = left() + box.left * scale(), r = left() + box.right * scale();
			float t = top() + box.top * scale(), b = top() + box.bottom * scale();
			paint.setColor(app.color(PAPER_GUIDE));
			paint.setStyle(Paint.Style.STROKE);
			paint.setStrokeWidth(app.dp(2));
			canvas.drawRect(l, t, r, b, paint);
			if (snap && edited && corner < 0)
			{
				if (Math.abs(box.centerX() - Raster.WIDTH / 2f) < .01f)
				{
					canvas.drawLine(left() + Raster.WIDTH * scale() / 2, top(), left() + Raster.WIDTH * scale() / 2,
					                top() + composition.height * scale(), paint);
				}
				if (Math.abs(box.centerY() - composition.height / 2f) < .01f)
				{
					canvas.drawLine(left(), top() + composition.height * scale() / 2, left() + Raster.WIDTH * scale(),
					                top() + composition.height * scale() / 2, paint);
				}
			}
			paint.setStyle(Paint.Style.FILL);
			for (int i = 0; i < 4; i++)
			{
				canvas.drawCircle((i & 1) == 0 ? l : r, (i & 2) == 0 ? t : b, app.dp(6), paint);
			}
			canvas.restore();
		}

		private int handleAt(float x, float y)
		{
			if (selected == null)
				return -1;
			float closest = app.dp(22);
			int result = -1;
			for (int i = 0; i < 4; i++)
			{
				var b = selected.bounds;
				float cx = left() + ((i & 1) == 0 ? b.left : b.right) * scale();
				float cy = top() + ((i & 2) == 0 ? b.top : b.bottom) * scale();
				float distance = (float)Math.hypot(x - cx, y - cy);
				if (distance < closest)
				{
					closest = distance;
					result = i;
				}
			}
			return result;
		}

		@Override public boolean onTouchEvent(MotionEvent event)
		{
			if (scale() <= 0)
				return false;
			int action = event.getActionMasked();

			if (action == MotionEvent.ACTION_DOWN)
			{
				if (event.getX() >= viewportWidth())
					return false;
				gesture = null;
				downX = lastX = event.getX();
				downY = lastY = event.getY();
				moved = multiTouch = edited = false;
				corner = handleAt(downX, downY);
				if (corner < 0)
				{
					selected = null;
					for (int i = composition.layers.size() - 1; i >= 0; i--)
					{
						var layer = composition.layers.get(i);
						if (layer.bounds.contains((downX - left()) / scale(), (downY - top()) / scale()))
						{
							selected = layer;
							break;
						}
					}
				}
				original = selected == null ? null
				                            : new PaperPlacement(selected.bounds.left, selected.bounds.top,
				                                                 selected.bounds.width(), selected.bounds.height());
				getParent().requestDisallowInterceptTouchEvent(original != null || zoom > 1);
				selectionChanged();
			}
			else if (action == MotionEvent.ACTION_POINTER_DOWN)
			{
				multiTouch = true;
				gesture = event.getPointerCount() == 2 ? gesture(event) : null;
				getParent().requestDisallowInterceptTouchEvent(true);
				if (edited)
				{
					place(original);
					edited = false;
					changed();
				}
			}
			else if (action == MotionEvent.ACTION_POINTER_UP)
			{
				gesture = null;
			}
			else if (action == MotionEvent.ACTION_MOVE && multiTouch && event.getPointerCount() == 2)
			{
				PaperGesture current = gesture(event);
				if (gesture != null)
				{
					float x = (gesture.x() - left()) / scale();
					float y = (gesture.y() - top()) / scale();
					zoom = current.zoomFrom(gesture, zoom, app.dp(12));
					offsetX += current.x() - left() - x * scale();
					offsetY += current.y() - top() - y * scale();
					constrainViewport();
					invalidate();
				}
				gesture = current;
			}
			else if (action == MotionEvent.ACTION_MOVE && !multiTouch)
			{
				float x = event.getX(), y = event.getY();
				moved |=
				    Math.hypot(x - downX, y - downY) > android.view.ViewConfiguration.get(app).getScaledTouchSlop();
				if (moved && original != null)
				{
					if (!edited)
					{
						cancelPendingPreview();
						app.invalidatePreview();
						edited = true;
					}
					place(original.drag((x - downX) / scale(), (y - downY) / scale(), corner, Raster.WIDTH,
					                    composition.height, snap, app.dp(7) / scale()));
				}
				else if (moved && zoom > 1)
				{
					offsetX += x - lastX;
					offsetY += y - lastY;
					constrainViewport();
					invalidate();
				}
				lastX = x;
				lastY = y;
			}
			else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
			{
				if (edited)
				{
					if (action == MotionEvent.ACTION_CANCEL)
						place(original);
					changed();
				}
				else if (!moved && !multiTouch && action == MotionEvent.ACTION_UP)
					performClick();
				edited = false;
				getParent().requestDisallowInterceptTouchEvent(false);
				invalidate();
			}
			return true;
		}

		private PaperGesture gesture(MotionEvent event)
		{
			return PaperGesture.between(event.getX(0), event.getY(0), event.getX(1), event.getY(1));
		}

		private void place(PaperPlacement placement)
		{
			selected.bounds.set(placement.x(), placement.y(), placement.x() + placement.width(),
			                    placement.y() + placement.height());
			invalidate();
		}

		@Override public boolean performClick()
		{
			super.performClick();
			return true;
		}
	}
}
