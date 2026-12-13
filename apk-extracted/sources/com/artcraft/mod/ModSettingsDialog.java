package com.artcraft.mod;

import android.R;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.view.GravityCompat;
import java.util.Locale;

/* JADX INFO: loaded from: /home/runner/work/effectscraft-unofficial-mobile-port/effectscraft-unofficial-mobile-port/unpacked/classes2.dex */
public final class ModSettingsDialog {
    private static final int[] DPI_PRESETS = {0, 120, 160, 240, 320, 420, 480, 640};

    private ModSettingsDialog() {
    }

    public static void show(final Activity activity, final ModPrefs modPrefs, final ModOverlayController modOverlayController) {
        final EditText editText;
        String str;
        ScrollView scrollView = new ScrollView(activity);
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(1);
        int iDp = ModUiUtils.dp(14.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        linearLayout.setBackgroundColor(-15065559);
        scrollView.addView(linearLayout);
        final int iNativeGetSystemDpi = ModNative.nativeGetSystemDpi();
        if (iNativeGetSystemDpi <= 0) {
            iNativeGetSystemDpi = activity.getResources().getDisplayMetrics().densityDpi;
        }
        addSectionHeader(linearLayout, "DPI Setting (System: " + iNativeGetSystemDpi + " dpi)");
        final int[] iArr = {modPrefs.getOverrideDpi()};
        final TextView textView = new TextView(activity);
        textView.setTextColor(ModUiUtils.COLOR_TEXT);
        int i = 0;
        textView.setTextSize(0, ModUiUtils.systemDensity() * 13.0f);
        linearLayout.addView(textView);
        SeekBar seekBar = new SeekBar(activity);
        seekBar.setMax(648);
        seekBar.setProgress(Math.max(0, (iArr[0] > 0 ? iArr[0] : iNativeGetSystemDpi) - 72));
        linearLayout.addView(seekBar);
        final EditText editText2 = new EditText(activity);
        editText2.setInputType(2);
        editText2.setTextColor(ModUiUtils.COLOR_TEXT);
        editText2.setHintTextColor(ModUiUtils.COLOR_MUTED);
        editText2.setHint("0 = System Auto, or 72..720");
        editText2.setText(iArr[0] > 0 ? String.valueOf(iArr[0]) : "");
        linearLayout.addView(editText2);
        final Runnable runnable = new Runnable() { // from class: com.artcraft.mod.ModSettingsDialog.1
            @Override // java.lang.Runnable
            public void run() {
                if (iArr[0] <= 0) {
                    textView.setText("Active Override: Auto (" + iNativeGetSystemDpi + " dpi, scale " + String.format(Locale.US, "%.2fx", Float.valueOf(iNativeGetSystemDpi / 160.0f)) + ")");
                    return;
                }
                textView.setText("Active Override: " + iArr[0] + " dpi (scale " + String.format(Locale.US, "%.2fx", Float.valueOf(iArr[0] / 160.0f)) + ")");
            }
        };
        runnable.run();
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.artcraft.mod.ModSettingsDialog.2
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i2, boolean z) {
                if (!z) {
                    return;
                }
                int i3 = i2 + 72;
                iArr[0] = i3;
                editText2.setText(String.valueOf(i3));
                runnable.run();
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }
        });
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(activity);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(activity);
        linearLayout2.setOrientation(0);
        int[] iArr2 = DPI_PRESETS;
        int length = iArr2.length;
        while (true) {
            editText = editText2;
            if (i >= length) {
                break;
            }
            final int i2 = iArr2[i];
            int[] iArr3 = iArr2;
            final Runnable runnable2 = runnable;
            Button buttonMakeButton = ModUiUtils.makeButton(activity, i2 == 0 ? "Auto" : String.valueOf(i2), ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 11.0f);
            final SeekBar seekBar2 = seekBar;
            final int i3 = iNativeGetSystemDpi;
            editText2 = editText;
            buttonMakeButton.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.ModSettingsDialog.3
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    iArr[0] = i2;
                    seekBar2.setProgress(Math.max(0, (i2 > 0 ? i2 : i3) - 72));
                    editText2.setText(i2 > 0 ? String.valueOf(i2) : "");
                    runnable2.run();
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, ModUiUtils.dp(30.0f));
            layoutParams.rightMargin = ModUiUtils.dp(4.0f);
            linearLayout2 = linearLayout2;
            linearLayout2.addView(buttonMakeButton, layoutParams);
            i++;
            length = length;
            runnable = runnable2;
            iNativeGetSystemDpi = iNativeGetSystemDpi;
            seekBar = seekBar;
            iArr2 = iArr3;
            horizontalScrollView = horizontalScrollView;
        }
        HorizontalScrollView horizontalScrollView2 = horizontalScrollView;
        final Runnable runnable3 = runnable;
        horizontalScrollView2.addView(linearLayout2);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = ModUiUtils.dp(6.0f);
        layoutParams2.bottomMargin = ModUiUtils.dp(6.0f);
        linearLayout.addView(horizontalScrollView2, layoutParams2);
        LinearLayout linearLayout3 = new LinearLayout(activity);
        linearLayout3.setOrientation(0);
        Button buttonMakeButton2 = ModUiUtils.makeButton(activity, "Apply DPI Live", ModUiUtils.COLOR_ACCENT, ModUiUtils.COLOR_BORDER, 6.0f, 11.5f);
        buttonMakeButton2.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.ModSettingsDialog.4
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                int dpiField = ModSettingsDialog.parseDpiField(editText.getText().toString().trim(), iArr[0]);
                iArr[0] = dpiField;
                modPrefs.setOverrideDpi(dpiField);
                modOverlayController.applyDpiOverride(dpiField);
                runnable3.run();
                Toast.makeText(activity, dpiField <= 0 ? "DPI reset to System Auto" : "DPI set to " + dpiField, 0).show();
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, ModUiUtils.dp(34.0f), 1.0f);
        layoutParams3.rightMargin = ModUiUtils.dp(6.0f);
        linearLayout3.addView(buttonMakeButton2, layoutParams3);
        Button buttonMakeButton3 = ModUiUtils.makeButton(activity, "Apply & Recreate", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 11.5f);
        buttonMakeButton3.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.ModSettingsDialog.5
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                int dpiField = ModSettingsDialog.parseDpiField(editText.getText().toString().trim(), iArr[0]);
                modPrefs.setOverrideDpi(dpiField);
                modOverlayController.applyDpiOverride(dpiField);
                activity.recreate();
            }
        });
        linearLayout3.addView(buttonMakeButton3, new LinearLayout.LayoutParams(0, ModUiUtils.dp(34.0f), 1.0f));
        linearLayout.addView(linearLayout3);
        addSectionHeader(linearLayout, "Virtual Mouse");
        final TextView textView2 = new TextView(activity);
        textView2.setTextColor(ModUiUtils.COLOR_TEXT);
        textView2.setText(String.format(Locale.US, "Pointer Sensitivity: %.2fx", Float.valueOf(modPrefs.getMouseSensitivity())));
        linearLayout.addView(textView2);
        SeekBar seekBar3 = new SeekBar(activity);
        seekBar3.setMax(37);
        seekBar3.setProgress(Math.round((modPrefs.getMouseSensitivity() - 0.3f) * 10.0f));
        seekBar3.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.artcraft.mod.ModSettingsDialog.6
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar4, int i4, boolean z) {
                float f = (i4 * 0.1f) + 0.3f;
                modPrefs.setMouseSensitivity(f);
                textView2.setText(String.format(Locale.US, "Pointer Sensitivity: %.2fx", Float.valueOf(f)));
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar4) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar4) {
            }
        });
        linearLayout.addView(seekBar3);
        final TextView textView3 = new TextView(activity);
        textView3.setTextColor(ModUiUtils.COLOR_TEXT);
        textView3.setText(String.format(Locale.US, "Cursor Size: %.2fx", Float.valueOf(modPrefs.getMouseCursorScale())));
        linearLayout.addView(textView3);
        SeekBar seekBar4 = new SeekBar(activity);
        seekBar4.setMax(16);
        seekBar4.setProgress(Math.round((modPrefs.getMouseCursorScale() - 0.6f) * 10.0f));
        seekBar4.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.artcraft.mod.ModSettingsDialog.7
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar5, int i4, boolean z) {
                float f = (i4 * 0.1f) + 0.6f;
                modPrefs.setMouseCursorScale(f);
                textView3.setText(String.format(Locale.US, "Cursor Size: %.2fx", Float.valueOf(f)));
                modOverlayController.refreshOverlays();
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar5) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar5) {
            }
        });
        linearLayout.addView(seekBar4);
        CheckBox checkBox = new CheckBox(activity);
        checkBox.setText("Full-Screen Touchpad Mode");
        checkBox.setTextColor(ModUiUtils.COLOR_TEXT);
        checkBox.setChecked(modPrefs.isMouseFullscreenPad());
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.artcraft.mod.ModSettingsDialog.8
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                modPrefs.setMouseFullscreenPad(z);
                modOverlayController.refreshOverlays();
            }
        });
        linearLayout.addView(checkBox);
        addSectionHeader(linearLayout, "Keyboard Operator");
        final TextView textView4 = new TextView(activity);
        textView4.setTextColor(ModUiUtils.COLOR_TEXT);
        textView4.setText("Overlay Opacity: " + modPrefs.getKeyboardOpacityPercent() + "%");
        linearLayout.addView(textView4);
        SeekBar seekBar5 = new SeekBar(activity);
        seekBar5.setMax(65);
        seekBar5.setProgress(modPrefs.getKeyboardOpacityPercent() - 35);
        seekBar5.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.artcraft.mod.ModSettingsDialog.9
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar6, int i4, boolean z) {
                int i5 = i4 + 35;
                modPrefs.setKeyboardOpacityPercent(i5);
                textView4.setText("Overlay Opacity: " + i5 + "%");
                modOverlayController.refreshOverlays();
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar6) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar6) {
            }
        });
        linearLayout.addView(seekBar5);
        final TextView textView5 = new TextView(activity);
        textView5.setTextColor(ModUiUtils.COLOR_TEXT);
        textView5.setText(String.format(Locale.US, "Keyboard Scale: %.2fx", Float.valueOf(modPrefs.getKeyboardScale())));
        linearLayout.addView(textView5);
        SeekBar seekBar6 = new SeekBar(activity);
        seekBar6.setMax(15);
        seekBar6.setProgress(Math.round((modPrefs.getKeyboardScale() - 0.75f) / 0.05f));
        seekBar6.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.artcraft.mod.ModSettingsDialog.10
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar7, int i4, boolean z) {
                float f = (i4 * 0.05f) + 0.75f;
                modPrefs.setKeyboardScale(f);
                textView5.setText(String.format(Locale.US, "Keyboard Scale: %.2fx", Float.valueOf(f)));
                modOverlayController.refreshOverlays();
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar7) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar7) {
            }
        });
        linearLayout.addView(seekBar6);
        CheckBox checkBox2 = new CheckBox(activity);
        checkBox2.setText("Full Laptop Keyboard Layout");
        checkBox2.setTextColor(ModUiUtils.COLOR_TEXT);
        checkBox2.setChecked(modPrefs.isKeyboardFullMode());
        checkBox2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.artcraft.mod.ModSettingsDialog.11
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                modPrefs.setKeyboardFullMode(z);
                modOverlayController.refreshOverlays();
            }
        });
        linearLayout.addView(checkBox2);
        addSectionHeader(linearLayout, "Mod Info (by duplexspy)");
        TextView textView6 = new TextView(activity);
        textView6.setTextColor(ModUiUtils.COLOR_MUTED);
        textView6.setTextSize(0, ModUiUtils.systemDensity() * 10.0f);
        try {
            str = "Native hook: " + ModNative.nativeGetDebugStatus();
        } catch (Throwable th) {
            str = "Native hook: unavailable";
        }
        textView6.setText(str);
        linearLayout.addView(textView6);
        Button buttonMakeButton4 = ModUiUtils.makeButton(activity, "Modder Info & Links (Telegram / Discord)", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 11.0f);
        buttonMakeButton4.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.ModSettingsDialog.12
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ModWelcomeDialog.show(activity);
            }
        });
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, ModUiUtils.dp(34.0f));
        layoutParams4.topMargin = ModUiUtils.dp(6.0f);
        linearLayout.addView(buttonMakeButton4, layoutParams4);
        new AlertDialog.Builder(activity, R.style.Theme.DeviceDefault.Dialog.Alert).setTitle("EffectCraft Mod Settings").setView(scrollView).setPositiveButton("Done", new DialogInterface.OnClickListener() { // from class: com.artcraft.mod.ModSettingsDialog.13
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i4) {
                int dpiField = ModSettingsDialog.parseDpiField(editText.getText().toString().trim(), iArr[0]);
                if (dpiField != modPrefs.getOverrideDpi()) {
                    modPrefs.setOverrideDpi(dpiField);
                    modOverlayController.applyDpiOverride(dpiField);
                }
            }
        }).create().show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int parseDpiField(String str, int i) {
        if (str.isEmpty()) {
            return 0;
        }
        try {
            int i2 = Integer.parseInt(str);
            if (i2 <= 0) {
                return 0;
            }
            return Math.max(72, Math.min(720, i2));
        } catch (NumberFormatException e) {
            return i;
        }
    }

    private static void addSectionHeader(LinearLayout linearLayout, String str) {
        TextView textView = new TextView(linearLayout.getContext());
        textView.setText(str);
        textView.setTextColor(ModUiUtils.COLOR_ACCENT);
        textView.setTextSize(0, ModUiUtils.systemDensity() * 13.5f);
        textView.setGravity(GravityCompat.START);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = ModUiUtils.dp(10.0f);
        layoutParams.bottomMargin = ModUiUtils.dp(4.0f);
        linearLayout.addView(textView, layoutParams);
    }
}
