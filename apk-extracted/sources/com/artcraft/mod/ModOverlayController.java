package com.artcraft.mod;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;

/* JADX INFO: loaded from: /home/runner/work/effectscraft-unofficial-mobile-port/effectscraft-unofficial-mobile-port/unpacked/classes2.dex */
public final class ModOverlayController {
    private static boolean sWelcomeShown = false;
    private final Activity activity;
    private Button btnDpi;
    private Button btnKbd;
    private Button btnMouse;
    private Button btnToggleHub;
    private LinearLayout expandedRow;
    private WindowManager.LayoutParams hubParams;
    private LinearLayout hubView;
    private final KeyboardOpOverlay keyboardOverlay;
    private final VirtualMouseOverlay mouseOverlay;
    private final ModPrefs prefs;
    private AlertDialog welcomeDialog;
    private final WindowManager wm;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean attached = false;
    private boolean applyingDpi = false;

    public ModOverlayController(Activity activity, ModPrefs modPrefs) {
        this.activity = activity;
        this.wm = activity.getWindowManager();
        this.prefs = modPrefs;
        Runnable runnable = new Runnable() { // from class: com.artcraft.mod.ModOverlayController.1
            @Override // java.lang.Runnable
            public void run() {
                ModOverlayController.this.updateHubButtons();
            }
        };
        this.keyboardOverlay = new KeyboardOpOverlay(activity, modPrefs, runnable);
        this.mouseOverlay = new VirtualMouseOverlay(activity, modPrefs, runnable);
    }

    public void attachWhenReady() {
        if (this.attached || this.activity.isFinishing() || this.activity.isDestroyed()) {
            return;
        }
        View decorView = this.activity.getWindow().getDecorView();
        if (decorView.getWindowToken() == null) {
            decorView.post(new Runnable() { // from class: com.artcraft.mod.ModOverlayController.2
                @Override // java.lang.Runnable
                public void run() {
                    ModOverlayController.this.attachWhenReady();
                }
            });
            return;
        }
        this.attached = true;
        ModNative.ensureInitialized();
        ModNative.nativeSetOverrideDpi(this.prefs.getOverrideDpi());
        buildHub();
        if (this.prefs.isKeyboardEnabled()) {
            this.keyboardOverlay.show();
        }
        if (this.prefs.isMouseEnabled()) {
            this.mouseOverlay.show();
        }
        updateHubButtons();
        if (!sWelcomeShown) {
            sWelcomeShown = true;
            this.handler.postDelayed(new Runnable() { // from class: com.artcraft.mod.ModOverlayController.3
                @Override // java.lang.Runnable
                public void run() {
                    if (!ModOverlayController.this.activity.isFinishing() && !ModOverlayController.this.activity.isDestroyed()) {
                        ModOverlayController.this.welcomeDialog = ModWelcomeDialog.show(ModOverlayController.this.activity);
                    }
                }
            }, 350L);
        }
    }

    public void onWindowFocusChanged(boolean z) {
        if (z && !this.attached) {
            attachWhenReady();
        }
    }

    public void onPause() {
        if (this.mouseOverlay != null) {
            this.mouseOverlay.hide();
        }
        if (this.keyboardOverlay != null) {
            this.keyboardOverlay.hide();
        }
        detachHub();
        this.attached = false;
    }

    public void onResume() {
        this.handler.post(new Runnable() { // from class: com.artcraft.mod.ModOverlayController.4
            @Override // java.lang.Runnable
            public void run() {
                ModOverlayController.this.attachWhenReady();
            }
        });
    }

    public void onDestroy() {
        this.handler.removeCallbacksAndMessages(null);
        if (this.welcomeDialog != null && this.welcomeDialog.isShowing()) {
            try {
                this.welcomeDialog.dismiss();
            } catch (Throwable th) {
            }
        }
        this.welcomeDialog = null;
        this.keyboardOverlay.hide();
        this.mouseOverlay.hide();
        detachHub();
        this.attached = false;
    }

    public void refreshOverlays() {
        this.keyboardOverlay.refreshAppearance();
        this.mouseOverlay.refreshAppearance();
        updateHubButtons();
    }

    public boolean isApplyingDpi() {
        return this.applyingDpi;
    }

    public void applyDpiOverride(int i) {
        ModNative.ensureInitialized();
        ModNative.nativeSetOverrideDpi(i);
        if (i <= 0) {
            i = getEffectiveSystemDpi();
        }
        this.applyingDpi = true;
        try {
            Resources resources = this.activity.getResources();
            Configuration configuration = new Configuration(resources.getConfiguration());
            configuration.densityDpi = i;
            resources.updateConfiguration(configuration, resources.getDisplayMetrics());
            this.activity.onConfigurationChanged(configuration);
            ModNative.nativeWakeLooper();
        } catch (Throwable th) {
            try {
                th.printStackTrace();
            } catch (Throwable th2) {
                this.applyingDpi = false;
                throw th2;
            }
        }
        this.applyingDpi = false;
        updateHubButtons();
    }

    private int getEffectiveSystemDpi() {
        int iNativeGetSystemDpi = ModNative.nativeGetSystemDpi();
        if (iNativeGetSystemDpi > 0) {
            return iNativeGetSystemDpi;
        }
        return Resources.getSystem().getDisplayMetrics().densityDpi;
    }

    private void buildHub() {
        if (this.hubView != null) {
            return;
        }
        this.hubView = new LinearLayout(this.activity);
        this.hubView.setOrientation(0);
        this.hubView.setGravity(16);
        int iDp = ModUiUtils.dp(4.0f);
        this.hubView.setPadding(iDp, iDp, iDp, iDp);
        this.hubView.setBackground(ModUiUtils.roundRect(ModUiUtils.COLOR_PANEL_BG, ModUiUtils.COLOR_BORDER, 16.0f, 1.0f));
        this.btnToggleHub = ModUiUtils.makeButton(this.activity, "MOD", ModUiUtils.COLOR_ACCENT, ModUiUtils.COLOR_BORDER, 12.0f, 10.5f);
        this.hubView.addView(this.btnToggleHub, new LinearLayout.LayoutParams(-2, ModUiUtils.dp(28.0f)));
        this.expandedRow = new LinearLayout(this.activity);
        this.expandedRow.setOrientation(0);
        this.expandedRow.setGravity(16);
        this.btnKbd = ModUiUtils.makeButton(this.activity, "Kbd", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 10.0f, 10.5f);
        this.btnKbd.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.ModOverlayController.5
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                boolean z = !ModOverlayController.this.keyboardOverlay.isShowing();
                ModOverlayController.this.prefs.setKeyboardEnabled(z);
                if (z) {
                    ModOverlayController.this.keyboardOverlay.show();
                } else {
                    ModOverlayController.this.keyboardOverlay.hide();
                }
                ModOverlayController.this.updateHubButtons();
            }
        });
        this.expandedRow.addView(this.btnKbd, leftMarginParams(4));
        this.btnMouse = ModUiUtils.makeButton(this.activity, "Mouse", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 10.0f, 10.5f);
        this.btnMouse.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.ModOverlayController.6
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                boolean z = !ModOverlayController.this.mouseOverlay.isShowing();
                ModOverlayController.this.prefs.setMouseEnabled(z);
                if (z) {
                    ModOverlayController.this.mouseOverlay.show();
                } else {
                    ModOverlayController.this.mouseOverlay.hide();
                }
                ModOverlayController.this.updateHubButtons();
            }
        });
        this.expandedRow.addView(this.btnMouse, leftMarginParams(4));
        this.btnDpi = ModUiUtils.makeButton(this.activity, "DPI", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 10.0f, 10.5f);
        this.btnDpi.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.ModOverlayController.7
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ModSettingsDialog.show(ModOverlayController.this.activity, ModOverlayController.this.prefs, ModOverlayController.this);
            }
        });
        this.expandedRow.addView(this.btnDpi, leftMarginParams(4));
        Button buttonMakeButton = ModUiUtils.makeButton(this.activity, "‹", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 10.0f, 11.0f);
        buttonMakeButton.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.ModOverlayController.8
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ModOverlayController.this.prefs.setHubCollapsed(true);
                ModOverlayController.this.updateHubButtons();
            }
        });
        this.expandedRow.addView(buttonMakeButton, leftMarginParams(4));
        this.hubView.addView(this.expandedRow, new LinearLayout.LayoutParams(-2, -2));
        this.hubParams = ModUiUtils.makePanelParams(this.activity, -2, -2, this.prefs.getHubX(ModUiUtils.dp(14.0f)), this.prefs.getHubY(ModUiUtils.dp(32.0f)), false);
        ModUiUtils.attachDragHandler(this.btnToggleHub, this.wm, this.hubView, this.hubParams, new Runnable() { // from class: com.artcraft.mod.ModOverlayController.9
            @Override // java.lang.Runnable
            public void run() {
                ModOverlayController.this.prefs.setHubCollapsed(!ModOverlayController.this.prefs.isHubCollapsed());
                ModOverlayController.this.updateHubButtons();
            }
        }, new ModUiUtils.DragSaveCallback() { // from class: com.artcraft.mod.ModOverlayController.10
            @Override // com.artcraft.mod.ModUiUtils.DragSaveCallback
            public void onPositionChanged(int i, int i2) {
                ModOverlayController.this.prefs.setHubPos(i, i2);
            }
        });
        try {
            this.wm.addView(this.hubView, this.hubParams);
        } catch (Throwable th) {
            th.printStackTrace();
            this.hubView = null;
        }
    }

    private void detachHub() {
        if (this.hubView != null && this.hubView.isAttachedToWindow()) {
            try {
                this.wm.removeViewImmediate(this.hubView);
            } catch (Throwable th) {
            }
        }
        this.hubView = null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateHubButtons() {
        if (this.hubView == null) {
            return;
        }
        this.expandedRow.setVisibility(this.prefs.isHubCollapsed() ? 8 : 0);
        Button button = this.btnKbd;
        boolean zIsShowing = this.keyboardOverlay.isShowing();
        int i = ModUiUtils.COLOR_KEY_ACTIVE;
        int i2 = ModUiUtils.COLOR_KEY_BG;
        button.setBackground(ModUiUtils.roundRect(zIsShowing ? -12686623 : -14144194, ModUiUtils.COLOR_BORDER, 10.0f, 1.0f));
        Button button2 = this.btnMouse;
        if (!this.mouseOverlay.isShowing()) {
            i = -14144194;
        }
        button2.setBackground(ModUiUtils.roundRect(i, ModUiUtils.COLOR_BORDER, 10.0f, 1.0f));
        int overrideDpi = this.prefs.getOverrideDpi();
        this.btnDpi.setText(overrideDpi > 0 ? "DPI:" + overrideDpi : "DPI");
        Button button3 = this.btnDpi;
        if (overrideDpi > 0) {
            i2 = ModUiUtils.COLOR_KEY_LOCKED;
        }
        button3.setBackground(ModUiUtils.roundRect(i2, ModUiUtils.COLOR_BORDER, 10.0f, 1.0f));
    }

    private static LinearLayout.LayoutParams leftMarginParams(int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, ModUiUtils.dp(28.0f));
        layoutParams.leftMargin = ModUiUtils.dp(i);
        return layoutParams;
    }
}
