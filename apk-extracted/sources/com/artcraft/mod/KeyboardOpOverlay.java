package com.artcraft.mod;

import android.R;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.ContextThemeWrapper;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;
import androidx.profileinstaller.ProfileVerifier;
import com.artcraft.effectcraft.EffectCraftActivity;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/* JADX INFO: loaded from: /home/runner/work/effectscraft-unofficial-mobile-port/effectscraft-unofficial-mobile-port/unpacked/classes2.dex */
public final class KeyboardOpOverlay {
    private static final int STATE_LOCKED = 2;
    private static final int STATE_OFF = 0;
    private static final int STATE_STICKY = 1;
    private final Activity activity;
    private LinearLayout bodyContainer;
    private Button btnMode;
    private final Runnable onVisibilityChanged;
    private final ModPrefs prefs;
    private WindowManager.LayoutParams rootParams;
    private LinearLayout rootView;
    private final WindowManager wm;
    private static final String[] KEY_OPTION_NAMES = {"Space", "Enter", "Escape", "Tab", "Backspace", "Delete", "Insert", "Home", "End", "Page Up", "Page Down", "Up", "Down", "Left", "Right", "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z", "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12", "[ Bracket", "] Bracket", "- Minus", "= Equals", ", Comma", ". Period", "/ Slash", "` Grave"};
    private static final int[] KEY_OPTION_CODES = {62, 66, 111, 61, 67, 112, 124, 122, 123, 92, 93, 19, 20, 21, 22, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 131, 132, 133, 134, 135, 136, 137, 138, 139, 140, 141, 142, 71, 72, 69, 70, 55, 56, 76, 68};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Button> ctrlButtons = new ArrayList();
    private final List<Button> shiftButtons = new ArrayList();
    private final List<Button> altButtons = new ArrayList();
    private final List<Button> metaButtons = new ArrayList();
    private final List<Button> capsButtons = new ArrayList();
    private final List<KeyCapBinding> alphaCapsLabels = new ArrayList();
    private int ctrlState = 0;
    private int shiftState = 0;
    private int altState = 0;
    private int metaState = 0;
    private boolean capsLock = false;
    private boolean showing = false;

    private static final class LaptopKey {
        final int keyCode;
        final int kind;
        final String label;
        final String shiftLabel;
        final float weight;

        LaptopKey(String str, String str2, int i, float f, int i2) {
            this.label = str;
            this.shiftLabel = str2;
            this.keyCode = i;
            this.weight = f;
            this.kind = i2;
        }
    }

    private static final class KeyCapBinding {
        final Button button;
        final boolean isLetter;
        final String normalLabel;
        final String shiftLabel;

        KeyCapBinding(Button button, String str, String str2) {
            this.button = button;
            this.normalLabel = str;
            this.shiftLabel = str2;
            boolean z = false;
            if (str.length() == 1 && Character.isLetter(str.charAt(0))) {
                z = true;
            }
            this.isLetter = z;
        }
    }

    public KeyboardOpOverlay(Activity activity, ModPrefs modPrefs, Runnable runnable) {
        this.activity = activity;
        this.wm = activity.getWindowManager();
        this.prefs = modPrefs;
        this.onVisibilityChanged = runnable;
    }

    public boolean isShowing() {
        return this.showing;
    }

    public void show() {
        if (this.showing) {
            refreshAppearance();
            return;
        }
        if (this.activity.isFinishing() || this.activity.isDestroyed() || this.activity.getWindow().getDecorView().getWindowToken() == null) {
            return;
        }
        ModNative.ensureInitialized();
        buildView();
        int i = ModUiUtils.getWindowSize(this.activity).x;
        int i2 = ModUiUtils.getWindowSize(this.activity).y;
        boolean zIsKeyboardFullMode = this.prefs.isKeyboardFullMode();
        int iMin = zIsKeyboardFullMode ? Math.min(i - ModUiUtils.dp(12.0f), ModUiUtils.dp(820.0f)) : ModUiUtils.dp(460.0f);
        int iDp = ModUiUtils.dp(zIsKeyboardFullMode ? 270.0f : 115.0f);
        int iMax = Math.max(ModUiUtils.dp(6.0f), (i - iMin) / 2);
        int iMax2 = Math.max(ModUiUtils.dp(16.0f), (i2 - iDp) - ModUiUtils.dp(8.0f));
        this.rootParams = ModUiUtils.makePanelParams(this.activity, -2, -2, Math.max((-iMin) / 2, Math.min(i - ModUiUtils.dp(60.0f), this.prefs.getKeyboardX(iMax))), Math.max(0, Math.min(i2 - ModUiUtils.dp(60.0f), this.prefs.getKeyboardY(iMax2))), false);
        try {
            this.wm.addView(this.rootView, this.rootParams);
            this.showing = true;
            syncStickyMetaState();
        } catch (Throwable th) {
            th.printStackTrace();
            this.rootView = null;
            this.showing = false;
        }
    }

    public void hide() {
        if (!this.showing) {
            return;
        }
        this.handler.removeCallbacksAndMessages(null);
        releaseAllModifiers();
        if (this.rootView != null && this.rootView.isAttachedToWindow()) {
            try {
                this.wm.removeViewImmediate(this.rootView);
            } catch (Throwable th) {
            }
        }
        this.rootView = null;
        this.showing = false;
    }

    public void refreshAppearance() {
        if (!this.showing || this.rootView == null) {
            return;
        }
        if (this.btnMode != null) {
            this.btnMode.setText(this.prefs.isKeyboardFullMode() ? "Laptop" : "Bar");
        }
        rebuildBody();
        this.rootView.setBackground(ModUiUtils.roundRect(ModUiUtils.withAlpha(ModUiUtils.COLOR_PANEL_BG, this.prefs.getKeyboardOpacityPercent() / 100.0f), ModUiUtils.COLOR_BORDER, 10.0f, 1.0f));
    }

    private void buildView() {
        this.rootView = new LinearLayout(this.activity);
        this.rootView.setOrientation(1);
        int iDp = ModUiUtils.dp(5.0f);
        this.rootView.setPadding(iDp, iDp, iDp, iDp);
        this.rootView.setBackground(ModUiUtils.roundRect(ModUiUtils.withAlpha(ModUiUtils.COLOR_PANEL_BG, this.prefs.getKeyboardOpacityPercent() / 100.0f), ModUiUtils.COLOR_BORDER, 10.0f, 1.0f));
        LinearLayout linearLayout = new LinearLayout(this.activity);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(ModUiUtils.dp(4.0f), 0, ModUiUtils.dp(2.0f), ModUiUtils.dp(3.0f));
        TextView textView = new TextView(this.activity);
        textView.setText("::: LAPTOP KEYBOARD");
        textView.setTextColor(ModUiUtils.COLOR_TEXT);
        textView.setTextSize(0, ModUiUtils.systemDensity() * 10.5f);
        textView.setPadding(ModUiUtils.dp(4.0f), ModUiUtils.dp(2.0f), ModUiUtils.dp(8.0f), ModUiUtils.dp(2.0f));
        linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.btnMode = ModUiUtils.makeButton(this.activity, this.prefs.isKeyboardFullMode() ? "Laptop" : "Bar", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 5.0f, 10.0f);
        this.btnMode.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.1
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                KeyboardOpOverlay.this.prefs.setKeyboardFullMode(!KeyboardOpOverlay.this.prefs.isKeyboardFullMode());
                KeyboardOpOverlay.this.btnMode.setText(KeyboardOpOverlay.this.prefs.isKeyboardFullMode() ? "Laptop" : "Bar");
                KeyboardOpOverlay.this.rebuildBody();
            }
        });
        linearLayout.addView(this.btnMode, compactHeaderParams());
        Button buttonMakeButton = ModUiUtils.makeButton(this.activity, "+Key", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 5.0f, 10.0f);
        buttonMakeButton.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.2
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                KeyboardOpOverlay.this.showCustomKeyDialog();
            }
        });
        linearLayout.addView(buttonMakeButton, compactHeaderParams());
        Button buttonMakeButton2 = ModUiUtils.makeButton(this.activity, "IME", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 5.0f, 10.0f);
        buttonMakeButton2.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                KeyboardOpOverlay.this.triggerSystemIme();
            }
        });
        linearLayout.addView(buttonMakeButton2, compactHeaderParams());
        Button buttonMakeButton3 = ModUiUtils.makeButton(this.activity, "×", ModUiUtils.COLOR_DANGER, ModUiUtils.COLOR_BORDER, 5.0f, 11.0f);
        buttonMakeButton3.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.4
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                KeyboardOpOverlay.this.prefs.setKeyboardEnabled(false);
                KeyboardOpOverlay.this.hide();
                if (KeyboardOpOverlay.this.onVisibilityChanged != null) {
                    KeyboardOpOverlay.this.onVisibilityChanged.run();
                }
            }
        });
        linearLayout.addView(buttonMakeButton3, compactHeaderParams());
        ModUiUtils.attachDragHandler(textView, this.wm, this.rootView, this.rootParams, null, new ModUiUtils.DragSaveCallback() { // from class: com.artcraft.mod.KeyboardOpOverlay.5
            @Override // com.artcraft.mod.ModUiUtils.DragSaveCallback
            public void onPositionChanged(int i, int i2) {
                KeyboardOpOverlay.this.prefs.setKeyboardPos(i, i2);
            }
        });
        this.rootView.addView(linearLayout, new LinearLayout.LayoutParams(-1, -2));
        this.bodyContainer = new LinearLayout(this.activity);
        this.bodyContainer.setOrientation(1);
        this.rootView.addView(this.bodyContainer, new LinearLayout.LayoutParams(-2, -2));
        rebuildBody();
    }

    private void clearButtonTrackers() {
        this.ctrlButtons.clear();
        this.shiftButtons.clear();
        this.altButtons.clear();
        this.metaButtons.clear();
        this.capsButtons.clear();
        this.alphaCapsLabels.clear();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebuildBody() {
        if (this.bodyContainer == null) {
            return;
        }
        this.bodyContainer.removeAllViews();
        clearButtonTrackers();
        if (this.prefs.isKeyboardFullMode()) {
            buildFullLaptopKeyboard();
        } else {
            buildCompactBar();
        }
        updateModifierVisuals();
        updateKeyCapLabels();
    }

    private void buildCompactBar() {
        LinearLayout linearLayout = new LinearLayout(this.activity);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        int iRound = Math.round(ModUiUtils.dp(34.0f) * this.prefs.getKeyboardScale());
        int iRound2 = Math.round(ModUiUtils.dp(29.0f) * this.prefs.getKeyboardScale());
        float f = iRound;
        linearLayout.addView(makeModButton("Ctrl", 0, Math.round(1.25f * f), iRound2), gapParams(3));
        float f2 = f * 1.3f;
        linearLayout.addView(makeModButton("Shift", 1, Math.round(f2), iRound2), gapParams(3));
        float f3 = f * 1.15f;
        linearLayout.addView(makeModButton("Alt", 2, Math.round(f3), iRound2), gapParams(3));
        linearLayout.addView(makeModButton("Win", 3, Math.round(f3), iRound2), gapParams(3));
        linearLayout.addView(makeKeyButton("Esc", null, 111, 0, true, Math.round(f3), iRound2), gapParams(3));
        linearLayout.addView(makeKeyButton("Tab", null, 61, 0, true, Math.round(f3), iRound2), gapParams(3));
        linearLayout.addView(makeKeyButton("Del", null, 112, 0, true, Math.round(f3), iRound2), gapParams(3));
        linearLayout.addView(makeKeyButton("Bksp", null, 67, 0, true, Math.round(f2), iRound2), gapParams(3));
        linearLayout.addView(makeKeyButton("Enter", null, 66, 0, true, Math.round(1.45f * f), iRound2), gapParams(0));
        this.bodyContainer.addView(wrapRow(linearLayout));
        LinearLayout linearLayout2 = new LinearLayout(this.activity);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.addView(makeKeyButton("Space", null, 62, 0, true, Math.round(f * 1.6f), iRound2), gapParams(3));
        linearLayout2.addView(makeKeyButton("←", null, 21, 0, true, iRound, iRound2), gapParams(3));
        linearLayout2.addView(makeKeyButton("↑", null, 19, 0, true, iRound, iRound2), gapParams(3));
        linearLayout2.addView(makeKeyButton("↓", null, 20, 0, true, iRound, iRound2), gapParams(3));
        linearLayout2.addView(makeKeyButton("→", null, 22, 0, true, iRound, iRound2), gapParams(3));
        appendCustomKeysToRow(linearLayout2, iRound2);
        this.bodyContainer.addView(wrapRow(linearLayout2));
    }

    private void buildFullLaptopKeyboard() {
        int i = ModUiUtils.getWindowSize(this.activity).x;
        float keyboardScale = this.prefs.getKeyboardScale();
        float fMax = Math.max(ModUiUtils.dp(26.0f), Math.min(i - ModUiUtils.dp(22.0f), ModUiUtils.dp(820.0f)) / 15.6f) * keyboardScale;
        int iMax = Math.max(2, Math.round(ModUiUtils.dp(2.5f) * keyboardScale));
        int iRound = Math.round(ModUiUtils.dp(24.0f) * keyboardScale);
        int iRound2 = Math.round(ModUiUtils.dp(31.0f) * keyboardScale);
        if (!this.prefs.getCustomKeys().isEmpty()) {
            LinearLayout linearLayout = new LinearLayout(this.activity);
            linearLayout.setOrientation(0);
            linearLayout.setGravity(16);
            appendCustomKeysToRow(linearLayout, iRound);
            this.bodyContainer.addView(wrapRow(linearLayout));
        }
        addLaptopRow(new LaptopKey[]{k("Esc", 111, 1.15f), k("F1", 131, 0.92f), k("F2", 132, 0.92f), k("F3", 133, 0.92f), k("F4", 134, 0.92f), k("F5", 135, 0.92f), k("F6", 136, 0.92f), k("F7", 137, 0.92f), k("F8", 138, 0.92f), k("F9", 139, 0.92f), k("F10", 140, 0.92f), k("F11", 141, 0.92f), k("F12", 142, 0.92f), k("Ins", 124, 0.95f), k("Del", 112, 1.15f)}, fMax, iRound, iMax);
        addLaptopRow(new LaptopKey[]{ks("`", "~", 68, 1.0f), ks("1", "!", 8, 1.0f), ks("2", "@", 9, 1.0f), ks("3", "#", 10, 1.0f), ks("4", "$", 11, 1.0f), ks("5", "%", 12, 1.0f), ks("6", "^", 13, 1.0f), ks("7", "&", 14, 1.0f), ks("8", "*", 15, 1.0f), ks("9", "(", 16, 1.0f), ks("0", ")", 7, 1.0f), ks("-", "_", 69, 1.0f), ks("=", "+", 70, 1.0f), k("Bksp", 67, 1.85f)}, fMax, iRound2, iMax);
        addLaptopRow(new LaptopKey[]{k("Tab", 61, 1.45f), k("q", 45, 1.0f), k("w", 51, 1.0f), k("e", 33, 1.0f), k("r", 46, 1.0f), k("t", 48, 1.0f), k("y", 53, 1.0f), k("u", 49, 1.0f), k("i", 37, 1.0f), k("o", 43, 1.0f), k("p", 44, 1.0f), ks("[", "{", 71, 1.0f), ks("]", "}", 72, 1.0f), ks("\\", "|", 73, 1.4f)}, fMax, iRound2, iMax);
        addLaptopRow(new LaptopKey[]{new LaptopKey("Caps", null, 115, 1.7f, 5), k("a", 29, 1.0f), k("s", 47, 1.0f), k("d", 32, 1.0f), k("f", 34, 1.0f), k("g", 35, 1.0f), k("h", 36, 1.0f), k("j", 38, 1.0f), k("k", 39, 1.0f), k("l", 40, 1.0f), ks(";", ":", 74, 1.0f), ks("'", "\"", 75, 1.0f), k("Enter", 66, 2.15f)}, fMax, iRound2, iMax);
        addLaptopRow(new LaptopKey[]{mod("Shift", 1, 2.0f), k("z", 54, 1.0f), k("x", 52, 1.0f), k("c", 31, 1.0f), k("v", 50, 1.0f), k("b", 30, 1.0f), k("n", 42, 1.0f), k("m", 41, 1.0f), ks(",", "<", 55, 1.0f), ks(".", ">", 56, 1.0f), ks("/", "?", 76, 1.0f), mod("Shift", 1, 1.25f), k("↑", 19, 0.95f), k("PgUp", 92, 0.95f)}, fMax, iRound2, iMax);
        addLaptopRow(new LaptopKey[]{mod("Ctrl", 0, 1.3f), mod("Win", 3, 1.1f), mod("Alt", 2, 1.15f), k("Space", 62, 4.3f), mod("Alt", 2, 1.1f), mod("Ctrl", 0, 1.1f), k("Home", 122, 1.05f), k("←", 21, 0.95f), k("↓", 20, 0.95f), k("→", 22, 0.95f), k("End", 123, 1.0f), k("PgDn", 93, 1.0f)}, fMax, iRound2, iMax);
    }

    private void appendCustomKeysToRow(LinearLayout linearLayout, int i) {
        List<ModPrefs.CustomKeyDef> customKeys = this.prefs.getCustomKeys();
        int iRound = Math.round(ModUiUtils.dp(42.0f) * this.prefs.getKeyboardScale());
        for (int i2 = 0; i2 < customKeys.size(); i2++) {
            ModPrefs.CustomKeyDef customKeyDef = customKeys.get(i2);
            Button buttonMakeKeyButton = makeKeyButton(customKeyDef.label, null, customKeyDef.keyCode, customKeyDef.toAndroidMetaState(), false, iRound, i, true);
            buttonMakeKeyButton.setMinimumWidth(iRound);
            buttonMakeKeyButton.setTag(Integer.valueOf(i2));
            linearLayout.addView(buttonMakeKeyButton, gapParams(3));
        }
    }

    private void addLaptopRow(LaptopKey[] laptopKeyArr, float f, int i, int i2) {
        View viewMakeCapsLockButton;
        LinearLayout linearLayout = new LinearLayout(this.activity);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        int i3 = 0;
        while (i3 < laptopKeyArr.length) {
            LaptopKey laptopKey = laptopKeyArr[i3];
            int iMax = Math.max(ModUiUtils.dp(20.0f), Math.round(laptopKey.weight * f));
            if (laptopKey.kind >= 1 && laptopKey.kind <= 4) {
                viewMakeCapsLockButton = makeModButton(laptopKey.label, laptopKey.kind - 1, iMax, i);
            } else {
                viewMakeCapsLockButton = laptopKey.kind == 5 ? makeCapsLockButton(laptopKey.label, iMax, i) : makeKeyButton(laptopKey.label, laptopKey.shiftLabel, laptopKey.keyCode, 0, true, iMax, i);
            }
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iMax, i);
            layoutParams.rightMargin = i3 == laptopKeyArr.length - 1 ? 0 : i2;
            linearLayout.addView(viewMakeCapsLockButton, layoutParams);
            i3++;
        }
        this.bodyContainer.addView(wrapRow(linearLayout));
    }

    private View wrapRow(LinearLayout linearLayout) {
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this.activity);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        horizontalScrollView.addView(linearLayout);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.topMargin = ModUiUtils.dp(3.0f);
        horizontalScrollView.setLayoutParams(layoutParams);
        horizontalScrollView.setOverScrollMode(1);
        return horizontalScrollView;
    }

    private LinearLayout.LayoutParams compactHeaderParams() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, ModUiUtils.dp(24.0f));
        layoutParams.leftMargin = ModUiUtils.dp(3.0f);
        return layoutParams;
    }

    private static LinearLayout.LayoutParams gapParams(int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.rightMargin = ModUiUtils.dp(i);
        return layoutParams;
    }

    private Button makeModButton(String str, final int i, int i2, int i3) {
        Button buttonMakeButton = ModUiUtils.makeButton(this.activity, str, ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 5.0f, this.prefs.getKeyboardScale() * 10.0f);
        buttonMakeButton.setPadding(ModUiUtils.dp(3.0f), ModUiUtils.dp(1.0f), ModUiUtils.dp(3.0f), ModUiUtils.dp(1.0f));
        buttonMakeButton.setLayoutParams(new LinearLayout.LayoutParams(i2, i3));
        switch (i) {
            case 0:
                this.ctrlButtons.add(buttonMakeButton);
                break;
            case 1:
                this.shiftButtons.add(buttonMakeButton);
                break;
            case 2:
                this.altButtons.add(buttonMakeButton);
                break;
            default:
                this.metaButtons.add(buttonMakeButton);
                break;
        }
        buttonMakeButton.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.6
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                KeyboardOpOverlay.this.toggleModifier(i, false);
            }
        });
        buttonMakeButton.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.7
            @Override // android.view.View.OnLongClickListener
            public boolean onLongClick(View view) {
                KeyboardOpOverlay.this.toggleModifier(i, true);
                return true;
            }
        });
        return buttonMakeButton;
    }

    private Button makeCapsLockButton(String str, int i, int i2) {
        Button buttonMakeButton = ModUiUtils.makeButton(this.activity, str, ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 5.0f, this.prefs.getKeyboardScale() * 10.0f);
        buttonMakeButton.setPadding(ModUiUtils.dp(3.0f), ModUiUtils.dp(1.0f), ModUiUtils.dp(3.0f), ModUiUtils.dp(1.0f));
        buttonMakeButton.setLayoutParams(new LinearLayout.LayoutParams(i, i2));
        this.capsButtons.add(buttonMakeButton);
        buttonMakeButton.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.8
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                KeyboardOpOverlay.this.capsLock = !KeyboardOpOverlay.this.capsLock;
                int iComputeMetaState = KeyboardOpOverlay.this.computeMetaState();
                KeyboardOpOverlay.this.syncStickyMetaState();
                ModNative.nativeSendKeyEvent(0, 115, iComputeMetaState, 0);
                ModNative.nativeSendKeyEvent(1, 115, iComputeMetaState, 0);
                KeyboardOpOverlay.this.updateModifierVisuals();
                KeyboardOpOverlay.this.updateKeyCapLabels();
            }
        });
        return buttonMakeButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toggleModifier(int i, boolean z) {
        int i2;
        int modifierState = getModifierState(i);
        if (z) {
            i2 = 2;
            if (modifierState == 2) {
                i2 = 0;
            }
        } else {
            i2 = (modifierState + 1) % 3;
        }
        setModifierState(i, i2);
        int iModifierKeyCode = modifierKeyCode(i);
        if (modifierState == 0 && i2 != 0) {
            syncStickyMetaState();
            ModNative.nativeSendKeyEvent(0, iModifierKeyCode, computeMetaState(), 0);
        } else if (modifierState != 0 && i2 == 0) {
            syncStickyMetaState();
            ModNative.nativeSendKeyEvent(1, iModifierKeyCode, computeMetaState(), 0);
        } else {
            syncStickyMetaState();
        }
        updateModifierVisuals();
        updateKeyCapLabels();
    }

    private Button makeKeyButton(String str, String str2, int i, int i2, boolean z, int i3, int i4) {
        return makeKeyButton(str, str2, i, i2, z, i3, i4, false);
    }

    private Button makeKeyButton(final String str, String str2, final int i, final int i2, final boolean z, int i3, int i4, final boolean z2) {
        float keyboardScale = this.prefs.getKeyboardScale();
        final int i5 = z2 ? -13945520 : ModUiUtils.COLOR_KEY_BG;
        final Button buttonMakeButton = ModUiUtils.makeButton(this.activity, str, i5, ModUiUtils.COLOR_BORDER, 5.0f, keyboardScale * 10.0f);
        buttonMakeButton.setPadding(ModUiUtils.dp(3.0f), ModUiUtils.dp(1.0f), ModUiUtils.dp(3.0f), ModUiUtils.dp(1.0f));
        if (!z2) {
            buttonMakeButton.setLayoutParams(new LinearLayout.LayoutParams(i3, i4));
        } else {
            buttonMakeButton.setPadding(ModUiUtils.dp(7.0f), ModUiUtils.dp(1.0f), ModUiUtils.dp(7.0f), ModUiUtils.dp(1.0f));
            buttonMakeButton.setLayoutParams(new LinearLayout.LayoutParams(-2, i4));
        }
        if (str2 != null || (str.length() == 1 && Character.isLetter(str.charAt(0)))) {
            this.alphaCapsLabels.add(new KeyCapBinding(buttonMakeButton, str, str2));
        }
        buttonMakeButton.setOnTouchListener(new View.OnTouchListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.9
            private int repeatCount = 0;
            private boolean pressed = false;
            private boolean longHandled = false;
            private final Runnable repeatRunnable = new Runnable() { // from class: com.artcraft.mod.KeyboardOpOverlay.9.1
                @Override // java.lang.Runnable
                public void run() {
                    if (!AnonymousClass9.this.pressed) {
                        return;
                    }
                    AnonymousClass9.this.repeatCount++;
                    ModNative.nativeSendKeyEvent(0, i, KeyboardOpOverlay.this.computeMetaState() | i2, AnonymousClass9.this.repeatCount);
                    KeyboardOpOverlay.this.handler.postDelayed(this, 55L);
                }
            };
            private final Runnable customRemoveRunnable = new Runnable() { // from class: com.artcraft.mod.KeyboardOpOverlay.9.2
                @Override // java.lang.Runnable
                public void run() {
                    if (!AnonymousClass9.this.pressed || !z2) {
                        return;
                    }
                    AnonymousClass9.this.longHandled = true;
                    AnonymousClass9.this.pressed = false;
                    v_resetBg();
                    Object tag = buttonMakeButton.getTag();
                    if (tag instanceof Integer) {
                        KeyboardOpOverlay.this.confirmRemoveCustomKey(((Integer) tag).intValue(), str);
                    }
                }

                private void v_resetBg() {
                    buttonMakeButton.setBackground(ModUiUtils.roundRect(i5, ModUiUtils.COLOR_BORDER, 5.0f, 1.0f));
                }
            };

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getActionMasked()) {
                    case 0:
                        this.pressed = true;
                        this.longHandled = false;
                        this.repeatCount = 0;
                        view.setBackground(ModUiUtils.roundRect(ModUiUtils.COLOR_KEY_ACTIVE, ModUiUtils.COLOR_BORDER, 5.0f, 1.0f));
                        if (!z2) {
                            KeyboardOpOverlay.this.dispatchKeyDown(i, i2);
                            if (z) {
                                KeyboardOpOverlay.this.handler.postDelayed(this.repeatRunnable, 360L);
                            }
                        } else {
                            KeyboardOpOverlay.this.handler.postDelayed(this.customRemoveRunnable, 650L);
                        }
                        return true;
                    case 1:
                    case 3:
                        KeyboardOpOverlay.this.handler.removeCallbacks(this.repeatRunnable);
                        KeyboardOpOverlay.this.handler.removeCallbacks(this.customRemoveRunnable);
                        view.setBackground(ModUiUtils.roundRect(i5, ModUiUtils.COLOR_BORDER, 5.0f, 1.0f));
                        if (this.pressed && !this.longHandled) {
                            this.pressed = false;
                            if (z2) {
                                if (motionEvent.getActionMasked() == 1) {
                                    KeyboardOpOverlay.this.dispatchKeyDown(i, i2);
                                    KeyboardOpOverlay.this.dispatchKeyUp(i, i2);
                                }
                            } else {
                                KeyboardOpOverlay.this.dispatchKeyUp(i, i2);
                            }
                        }
                        this.pressed = false;
                        return true;
                    case 2:
                    default:
                        return false;
                }
            }
        });
        return buttonMakeButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dispatchKeyDown(int i, int i2) {
        ModNative.ensureInitialized();
        if (i2 != 0) {
            sendTemporaryModifiers(i2, true);
        }
        ModNative.nativeSendKeyEvent(0, i, i2 | computeMetaState(), 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dispatchKeyUp(int i, int i2) {
        ModNative.nativeSendKeyEvent(1, i, computeMetaState() | i2, 0);
        if (i2 != 0) {
            sendTemporaryModifiers(i2, false);
        }
        consumeStickyModifiers();
    }

    private void sendTemporaryModifiers(int i, boolean z) {
        int i2 = !z ? 1 : 0;
        int iComputeMetaState = computeMetaState();
        if ((i & 4096) != 0 && this.ctrlState == 0) {
            ModNative.nativeSendKeyEvent(i2, 113, iComputeMetaState | 4096 | 8192, 0);
        }
        if ((i & 1) != 0 && this.shiftState == 0) {
            ModNative.nativeSendKeyEvent(i2, 59, iComputeMetaState | 1 | 64, 0);
        }
        if ((i & 2) != 0 && this.altState == 0) {
            ModNative.nativeSendKeyEvent(i2, 57, iComputeMetaState | 2 | 16, 0);
        }
        if ((i & 65536) != 0 && this.metaState == 0) {
            ModNative.nativeSendKeyEvent(i2, 117, iComputeMetaState | 65536 | 131072, 0);
        }
    }

    private void consumeStickyModifiers() {
        boolean z = false;
        for (int i = 0; i < 4; i++) {
            if (getModifierState(i) == 1) {
                setModifierState(i, 0);
                syncStickyMetaState();
                ModNative.nativeSendKeyEvent(1, modifierKeyCode(i), computeMetaState(), 0);
                z = true;
            }
        }
        if (z) {
            updateModifierVisuals();
            updateKeyCapLabels();
        }
    }

    private void releaseAllModifiers() {
        for (int i = 0; i < 4; i++) {
            if (getModifierState(i) != 0) {
                setModifierState(i, 0);
                ModNative.nativeSendKeyEvent(1, modifierKeyCode(i), 0, 0);
            }
        }
        this.capsLock = false;
        ModNative.nativeSetStickyMetaState(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int computeMetaState() {
        int i;
        if (this.ctrlState == 0) {
            i = 0;
        } else {
            i = 12288;
        }
        if (this.shiftState != 0) {
            i |= 65;
        }
        if (this.capsLock) {
            i |= 1048576;
        }
        if (this.altState != 0) {
            i |= 18;
        }
        if (this.metaState != 0) {
            return i | ProfileVerifier.CompilationStatus.RESULT_CODE_ERROR_CANT_WRITE_PROFILE_VERIFICATION_RESULT_CACHE_FILE;
        }
        return i;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void syncStickyMetaState() {
        ModNative.nativeSetStickyMetaState(computeMetaState());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateModifierVisuals() {
        applyModListVisual(this.ctrlButtons, this.ctrlState);
        applyModListVisual(this.shiftButtons, this.shiftState);
        applyModListVisual(this.altButtons, this.altState);
        applyModListVisual(this.metaButtons, this.metaState);
        applyModListVisual(this.capsButtons, this.capsLock ? 2 : 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateKeyCapLabels() {
        boolean z = this.shiftState != 0;
        boolean z2 = this.capsLock ^ z;
        for (KeyCapBinding keyCapBinding : this.alphaCapsLabels) {
            if (keyCapBinding.isLetter) {
                Button button = keyCapBinding.button;
                String str = keyCapBinding.normalLabel;
                button.setText(z2 ? str.toUpperCase() : str.toLowerCase());
            } else if (keyCapBinding.shiftLabel != null) {
                keyCapBinding.button.setText(z ? keyCapBinding.shiftLabel : keyCapBinding.normalLabel);
            }
        }
    }

    private static void applyModListVisual(List<Button> list, int i) {
        int i2;
        if (i == 1) {
            i2 = ModUiUtils.COLOR_KEY_ACTIVE;
        } else if (i != 2) {
            i2 = ModUiUtils.COLOR_KEY_BG;
        } else {
            i2 = ModUiUtils.COLOR_KEY_LOCKED;
        }
        Iterator<Button> it = list.iterator();
        while (it.hasNext()) {
            it.next().setBackground(ModUiUtils.roundRect(i2, ModUiUtils.COLOR_BORDER, 5.0f, 1.0f));
        }
    }

    private int getModifierState(int i) {
        switch (i) {
            case 0:
                return this.ctrlState;
            case 1:
                return this.shiftState;
            case 2:
                return this.altState;
            default:
                return this.metaState;
        }
    }

    private void setModifierState(int i, int i2) {
        switch (i) {
            case 0:
                this.ctrlState = i2;
                break;
            case 1:
                this.shiftState = i2;
                break;
            case 2:
                this.altState = i2;
                break;
            default:
                this.metaState = i2;
                break;
        }
    }

    private static int modifierKeyCode(int i) {
        switch (i) {
            case 0:
                return 113;
            case 1:
                return 59;
            case 2:
                return 57;
            default:
                return 117;
        }
    }

    private static LaptopKey k(String str, int i, float f) {
        return new LaptopKey(str, null, i, f, 0);
    }

    private static LaptopKey ks(String str, String str2, int i, float f) {
        return new LaptopKey(str, str2, i, f, 0);
    }

    private static LaptopKey mod(String str, int i, float f) {
        return new LaptopKey(str, null, 0, f, i + 1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void triggerSystemIme() {
        if (this.activity instanceof EffectCraftActivity) {
            ((EffectCraftActivity) this.activity).imeShow();
            return;
        }
        InputMethodManager inputMethodManager = (InputMethodManager) this.activity.getSystemService("input_method");
        if (inputMethodManager != null) {
            inputMethodManager.toggleSoftInput(2, 0);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void confirmRemoveCustomKey(final int i, String str) {
        new AlertDialog.Builder(this.activity, R.style.Theme.DeviceDefault.Dialog.Alert).setTitle("Remove Custom Key").setMessage("Remove \"" + str + "\" from Keyboard Op bar?").setPositiveButton("Remove", new DialogInterface.OnClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.10
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i2) {
                KeyboardOpOverlay.this.prefs.removeCustomKey(i);
                KeyboardOpOverlay.this.rebuildBody();
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showCustomKeyDialog() {
        ContextThemeWrapper contextThemeWrapper = new ContextThemeWrapper(this.activity, R.style.Theme.DeviceDefault.Dialog.Alert);
        LinearLayout linearLayout = new LinearLayout(contextThemeWrapper);
        linearLayout.setOrientation(1);
        int iDp = ModUiUtils.dp(14.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        final EditText editText = new EditText(contextThemeWrapper);
        editText.setHint("Button label (e.g. Dupe, Group)");
        linearLayout.addView(editText);
        final Spinner spinner = new Spinner(contextThemeWrapper);
        ArrayAdapter arrayAdapter = new ArrayAdapter(contextThemeWrapper, R.layout.simple_spinner_item, KEY_OPTION_NAMES);
        arrayAdapter.setDropDownViewResource(R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter((SpinnerAdapter) arrayAdapter);
        linearLayout.addView(spinner);
        LinearLayout linearLayout2 = new LinearLayout(contextThemeWrapper);
        linearLayout2.setOrientation(0);
        final CheckBox checkBox = new CheckBox(contextThemeWrapper);
        checkBox.setText("Ctrl");
        final CheckBox checkBox2 = new CheckBox(contextThemeWrapper);
        checkBox2.setText("Shift");
        final CheckBox checkBox3 = new CheckBox(contextThemeWrapper);
        checkBox3.setText("Alt");
        linearLayout2.addView(checkBox);
        linearLayout2.addView(checkBox2);
        linearLayout2.addView(checkBox3);
        linearLayout.addView(linearLayout2);
        new AlertDialog.Builder(contextThemeWrapper, R.style.Theme.DeviceDefault.Dialog.Alert).setTitle("Add Custom Keyboard Op").setView(linearLayout).setPositiveButton("Add", new DialogInterface.OnClickListener() { // from class: com.artcraft.mod.KeyboardOpOverlay.11
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                int selectedItemPosition = spinner.getSelectedItemPosition();
                int i2 = KeyboardOpOverlay.KEY_OPTION_CODES[Math.max(0, Math.min(KeyboardOpOverlay.KEY_OPTION_CODES.length - 1, selectedItemPosition))];
                String strTrim = editText.getText().toString().trim();
                if (TextUtils.isEmpty(strTrim)) {
                    strTrim = KeyboardOpOverlay.KEY_OPTION_NAMES[selectedItemPosition];
                }
                int i3 = checkBox.isChecked() ? 1 : 0;
                if (checkBox2.isChecked()) {
                    i3 |= 2;
                }
                if (checkBox3.isChecked()) {
                    i3 |= 4;
                }
                KeyboardOpOverlay.this.prefs.addCustomKey(new ModPrefs.CustomKeyDef(strTrim, i2, i3));
                KeyboardOpOverlay.this.rebuildBody();
                Toast.makeText(KeyboardOpOverlay.this.activity, "Added " + strTrim + " (long-press to remove)", 0).show();
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }
}
