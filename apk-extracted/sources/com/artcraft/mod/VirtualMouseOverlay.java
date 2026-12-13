package com.artcraft.mod;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.ViewCompat;

/* JADX INFO: loaded from: /home/runner/work/effectscraft-unofficial-mobile-port/effectscraft-unofficial-mobile-port/unpacked/classes2.dex */
public final class VirtualMouseOverlay {
    private static final int BTN_LEFT = 1;
    private static final int BTN_MIDDLE = 4;
    private static final int BTN_RIGHT = 2;
    private static final long DOUBLE_TAP_WINDOW_MS = 280;
    private static final long TAP_CLICK_HOLD_MS = 28;
    private final Activity activity;
    private Button btnDragLock;
    private Button btnFullMode;
    private WindowManager.LayoutParams cursorParams;
    private CursorView cursorView;
    private float cursorX;
    private float cursorY;
    private WindowManager.LayoutParams fullPadParams;
    private FrameLayout fullPadRoot;
    private final Runnable onVisibilityChanged;
    private WindowManager.LayoutParams padParams;
    private LinearLayout padRoot;
    private final ModPrefs prefs;
    private final WindowManager wm;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int heldButtons = 0;
    private boolean dragLocked = false;
    private boolean showing = false;

    public VirtualMouseOverlay(Activity activity, ModPrefs modPrefs, Runnable runnable) {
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
        Point windowSize = ModUiUtils.getWindowSize(this.activity);
        this.cursorX = clamp(this.prefs.getMouseX(windowSize.x * 0.5f), 0.0f, Math.max(1.0f, windowSize.x - 1.0f));
        this.cursorY = clamp(this.prefs.getMouseY(windowSize.y * 0.5f), 0.0f, Math.max(1.0f, windowSize.y - 1.0f));
        buildCursorWindow();
        buildPadWindow(windowSize);
        try {
            this.wm.addView(this.cursorView, this.cursorParams);
            this.wm.addView(this.padRoot, this.padParams);
            this.showing = true;
            if (this.prefs.isMouseFullscreenPad()) {
                attachFullPad();
            }
            sendMouseHover();
        } catch (Throwable th) {
            th.printStackTrace();
            hide();
        }
    }

    public void hide() {
        this.handler.removeCallbacksAndMessages(null);
        if (!this.showing && this.cursorView == null && this.padRoot == null && this.fullPadRoot == null) {
            return;
        }
        releaseHeldButtons();
        this.prefs.setMousePos(this.cursorX, this.cursorY);
        removeViewSafe(this.fullPadRoot);
        removeViewSafe(this.padRoot);
        removeViewSafe(this.cursorView);
        this.fullPadRoot = null;
        this.padRoot = null;
        this.cursorView = null;
        this.showing = false;
    }

    public void refreshAppearance() {
        if (!this.showing) {
            return;
        }
        if (this.cursorView != null) {
            this.cursorView.updateScale(this.prefs.getMouseCursorScale());
            if (this.cursorView.isAttachedToWindow()) {
                try {
                    this.wm.updateViewLayout(this.cursorView, this.cursorParams);
                } catch (Throwable th) {
                }
            }
        }
        if (this.prefs.isMouseFullscreenPad()) {
            attachFullPad();
        } else {
            detachFullPad();
        }
        if (this.btnFullMode != null) {
            this.btnFullMode.setText(this.prefs.isMouseFullscreenPad() ? "FullPad*" : "FullPad");
        }
    }

    private void removeViewSafe(View view) {
        if (view != null && view.isAttachedToWindow()) {
            try {
                this.wm.removeViewImmediate(view);
            } catch (Throwable th) {
            }
        }
    }

    private void buildCursorWindow() {
        this.cursorView = new CursorView(this.activity, this.prefs.getMouseCursorScale());
        this.cursorParams = ModUiUtils.makePanelParams(this.activity, -2, -2, Math.round(this.cursorX) - 1, Math.round(this.cursorY) - 1, true);
        this.cursorParams.flags |= 512;
        try {
            this.cursorParams.layoutInDisplayCutoutMode = this.activity.getWindow().getAttributes().layoutInDisplayCutoutMode;
        } catch (Throwable th) {
        }
    }

    private void buildPadWindow(Point point) {
        this.padRoot = new LinearLayout(this.activity);
        this.padRoot.setOrientation(1);
        int iDp = ModUiUtils.dp(6.0f);
        this.padRoot.setPadding(iDp, iDp, iDp, iDp);
        this.padRoot.setBackground(ModUiUtils.roundRect(ModUiUtils.COLOR_PANEL_BG, ModUiUtils.COLOR_BORDER, 12.0f, 1.0f));
        LinearLayout linearLayout = new LinearLayout(this.activity);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(ModUiUtils.dp(4.0f), 0, ModUiUtils.dp(4.0f), ModUiUtils.dp(4.0f));
        TextView textView = new TextView(this.activity);
        textView.setText("::: MOUSE");
        textView.setTextColor(ModUiUtils.COLOR_TEXT);
        textView.setTextSize(0, ModUiUtils.systemDensity() * 11.0f);
        textView.setPadding(ModUiUtils.dp(4.0f), ModUiUtils.dp(2.0f), ModUiUtils.dp(8.0f), ModUiUtils.dp(2.0f));
        linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.btnFullMode = ModUiUtils.makeButton(this.activity, this.prefs.isMouseFullscreenPad() ? "FullPad*" : "FullPad", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 10.0f);
        this.btnFullMode.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.1
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                VirtualMouseOverlay.this.prefs.setMouseFullscreenPad(!VirtualMouseOverlay.this.prefs.isMouseFullscreenPad());
                VirtualMouseOverlay.this.refreshAppearance();
            }
        });
        linearLayout.addView(this.btnFullMode, marginRight(3));
        Button buttonMakeButton = ModUiUtils.makeButton(this.activity, "Ctr", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 10.0f);
        buttonMakeButton.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.2
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                Point windowSize = ModUiUtils.getWindowSize(VirtualMouseOverlay.this.activity);
                VirtualMouseOverlay.this.moveCursorTo(windowSize.x * 0.5f, windowSize.y * 0.5f);
            }
        });
        linearLayout.addView(buttonMakeButton, marginRight(3));
        Button buttonMakeButton2 = ModUiUtils.makeButton(this.activity, "×", ModUiUtils.COLOR_DANGER, ModUiUtils.COLOR_BORDER, 6.0f, 11.0f);
        buttonMakeButton2.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                VirtualMouseOverlay.this.prefs.setMouseEnabled(false);
                VirtualMouseOverlay.this.hide();
                if (VirtualMouseOverlay.this.onVisibilityChanged != null) {
                    VirtualMouseOverlay.this.onVisibilityChanged.run();
                }
            }
        });
        linearLayout.addView(buttonMakeButton2);
        this.padParams = ModUiUtils.makePanelParams(this.activity, ModUiUtils.dp(238.0f), -2, this.prefs.getPadX(Math.max(ModUiUtils.dp(12.0f), point.x - ModUiUtils.dp(260.0f))), this.prefs.getPadY(Math.max(ModUiUtils.dp(48.0f), (point.y / 2) - ModUiUtils.dp(105.0f))), false);
        ModUiUtils.attachDragHandler(textView, this.wm, this.padRoot, this.padParams, null, new ModUiUtils.DragSaveCallback() { // from class: com.artcraft.mod.VirtualMouseOverlay.4
            @Override // com.artcraft.mod.ModUiUtils.DragSaveCallback
            public void onPositionChanged(int i, int i2) {
                VirtualMouseOverlay.this.prefs.setPadPos(i, i2);
            }
        });
        this.padRoot.addView(linearLayout, new LinearLayout.LayoutParams(-1, -2));
        TextView textView2 = new TextView(this.activity);
        textView2.setText("Touchpad\nTap=LMB • 2xTap&Drag=Grab\n2F Tap=RMB • 2F Drag=Scroll");
        textView2.setGravity(17);
        textView2.setTextColor(ModUiUtils.COLOR_MUTED);
        textView2.setTextSize(0, ModUiUtils.systemDensity() * 9.5f);
        textView2.setBackground(ModUiUtils.roundRect(-870440143, ModUiUtils.COLOR_BORDER, 8.0f, 1.0f));
        attachTrackpadTouchListener(textView2);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, ModUiUtils.dp(122.0f));
        layoutParams.bottomMargin = ModUiUtils.dp(5.0f);
        this.padRoot.addView(textView2, layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this.activity);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        Button buttonMakeButton3 = ModUiUtils.makeButton(this.activity, "L", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 10.5f);
        attachHoldButton(buttonMakeButton3, 1, ModUiUtils.COLOR_KEY_BG);
        linearLayout2.addView(buttonMakeButton3, weightButtonParams(1.0f, 3));
        this.btnDragLock = ModUiUtils.makeButton(this.activity, "Grab", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 10.0f);
        this.btnDragLock.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.5
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                VirtualMouseOverlay.this.toggleDragLock();
            }
        });
        linearLayout2.addView(this.btnDragLock, weightButtonParams(1.25f, 3));
        Button buttonMakeButton4 = ModUiUtils.makeButton(this.activity, "R", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 10.5f);
        attachHoldButton(buttonMakeButton4, 2, ModUiUtils.COLOR_KEY_BG);
        linearLayout2.addView(buttonMakeButton4, weightButtonParams(1.0f, 3));
        Button buttonMakeButton5 = ModUiUtils.makeButton(this.activity, "M", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 10.5f);
        attachHoldButton(buttonMakeButton5, 4, ModUiUtils.COLOR_KEY_BG);
        linearLayout2.addView(buttonMakeButton5, weightButtonParams(0.9f, 3));
        Button buttonMakeButton6 = ModUiUtils.makeButton(this.activity, "▲", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 10.5f);
        buttonMakeButton6.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.6
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                VirtualMouseOverlay.this.sendMouseScroll(0.0f, VirtualMouseOverlay.this.prefs.getMouseScrollStep());
            }
        });
        linearLayout2.addView(buttonMakeButton6, weightButtonParams(0.85f, 3));
        Button buttonMakeButton7 = ModUiUtils.makeButton(this.activity, "▼", ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 10.5f);
        buttonMakeButton7.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.7
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                VirtualMouseOverlay.this.sendMouseScroll(0.0f, -VirtualMouseOverlay.this.prefs.getMouseScrollStep());
            }
        });
        linearLayout2.addView(buttonMakeButton7, weightButtonParams(0.85f, 0));
        this.padRoot.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
    }

    private void attachFullPad() {
        if (!this.showing || this.fullPadRoot != null || this.activity.getWindow().getDecorView().getWindowToken() == null) {
            return;
        }
        this.fullPadRoot = new FrameLayout(this.activity);
        this.fullPadRoot.setBackgroundColor(370021152);
        View view = new View(this.activity);
        attachTrackpadTouchListener(view);
        this.fullPadRoot.addView(view, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout linearLayout = new LinearLayout(this.activity);
        linearLayout.setOrientation(0);
        linearLayout.setPadding(ModUiUtils.dp(6.0f), ModUiUtils.dp(4.0f), ModUiUtils.dp(6.0f), ModUiUtils.dp(4.0f));
        linearLayout.setBackground(ModUiUtils.roundRect(ModUiUtils.COLOR_PANEL_BG, ModUiUtils.COLOR_BORDER, 10.0f, 1.0f));
        Button buttonMakeButton = ModUiUtils.makeButton(this.activity, "Exit FullPad", ModUiUtils.COLOR_ACCENT, ModUiUtils.COLOR_BORDER, 6.0f, 10.5f);
        buttonMakeButton.setOnClickListener(new View.OnClickListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.8
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                VirtualMouseOverlay.this.prefs.setMouseFullscreenPad(false);
                VirtualMouseOverlay.this.refreshAppearance();
            }
        });
        linearLayout.addView(buttonMakeButton);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 49;
        layoutParams.topMargin = ModUiUtils.dp(24.0f);
        this.fullPadRoot.addView(linearLayout, layoutParams);
        this.fullPadParams = ModUiUtils.makePanelParams(this.activity, -1, -1, 0, 0, false);
        try {
            this.wm.addView(this.fullPadRoot, this.fullPadParams);
            if (this.padRoot != null && this.padRoot.isAttachedToWindow()) {
                this.wm.removeViewImmediate(this.padRoot);
                this.wm.addView(this.padRoot, this.padParams);
            }
        } catch (Throwable th) {
            this.fullPadRoot = null;
        }
    }

    private void detachFullPad() {
        removeViewSafe(this.fullPadRoot);
        this.fullPadRoot = null;
    }

    private void attachHoldButton(final Button button, final int i, final int i2) {
        button.setOnTouchListener(new View.OnTouchListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.9
            private boolean holding = false;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getActionMasked()) {
                    case 0:
                        this.holding = true;
                        button.setBackground(ModUiUtils.roundRect(ModUiUtils.COLOR_KEY_ACTIVE, ModUiUtils.COLOR_BORDER, 6.0f, 1.0f));
                        VirtualMouseOverlay.this.pressMouseButton(i);
                        return true;
                    case 1:
                    case 3:
                        if (this.holding) {
                            this.holding = false;
                            button.setBackground(ModUiUtils.roundRect(i2, ModUiUtils.COLOR_BORDER, 6.0f, 1.0f));
                            VirtualMouseOverlay.this.releaseMouseButton(i);
                        }
                        return true;
                    case 2:
                    default:
                        return false;
                }
            }
        });
    }

    private void attachTrackpadTouchListener(View view) {
        final int scaledTouchSlop = ViewConfiguration.get(this.activity).getScaledTouchSlop();
        view.setOnTouchListener(new View.OnTouchListener() { // from class: com.artcraft.mod.VirtualMouseOverlay.10
            private float lastX;
            private float lastY;
            private float startX;
            private float startY;
            private float twoFingerLastX;
            private float twoFingerLastY;
            private int maxPointers = 0;
            private boolean moved = false;
            private long lastTapUpTime = 0;
            private boolean tapDragActive = false;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view2, MotionEvent motionEvent) {
                int actionMasked = motionEvent.getActionMasked();
                int pointerCount = motionEvent.getPointerCount();
                if (pointerCount > this.maxPointers) {
                    this.maxPointers = pointerCount;
                }
                switch (actionMasked) {
                    case 0:
                        this.lastX = motionEvent.getX();
                        this.lastY = motionEvent.getY();
                        this.startX = this.lastX;
                        this.startY = this.lastY;
                        this.maxPointers = 1;
                        this.moved = false;
                        long jUptimeMillis = SystemClock.uptimeMillis();
                        if (!VirtualMouseOverlay.this.dragLocked && jUptimeMillis - this.lastTapUpTime <= VirtualMouseOverlay.DOUBLE_TAP_WINDOW_MS) {
                            this.tapDragActive = true;
                            VirtualMouseOverlay.this.pressMouseButton(1);
                        } else {
                            this.tapDragActive = false;
                        }
                        return true;
                    case 1:
                    case 3:
                        if (this.tapDragActive) {
                            this.tapDragActive = false;
                            VirtualMouseOverlay.this.releaseMouseButton(1);
                            this.lastTapUpTime = 0L;
                        } else if (!this.moved && actionMasked == 1) {
                            if (this.maxPointers >= 2) {
                                VirtualMouseOverlay.this.clickMouseButton(2);
                                this.lastTapUpTime = 0L;
                            } else {
                                VirtualMouseOverlay.this.clickMouseButton(1);
                                this.lastTapUpTime = SystemClock.uptimeMillis();
                            }
                        } else {
                            VirtualMouseOverlay.this.prefs.setMousePos(VirtualMouseOverlay.this.cursorX, VirtualMouseOverlay.this.cursorY);
                            this.lastTapUpTime = 0L;
                        }
                        this.maxPointers = 0;
                        this.moved = false;
                        return true;
                    case 2:
                        if (pointerCount >= 2) {
                            float x = (motionEvent.getX(0) + motionEvent.getX(1)) * 0.5f;
                            float y = (motionEvent.getY(0) + motionEvent.getY(1)) * 0.5f;
                            float f = x - this.twoFingerLastX;
                            float f2 = y - this.twoFingerLastY;
                            if (Math.abs(f) > 1.5f || Math.abs(f2) > 1.5f) {
                                this.moved = true;
                                float mouseScrollStep = VirtualMouseOverlay.this.prefs.getMouseScrollStep() / 22.0f;
                                VirtualMouseOverlay.this.sendMouseScroll((-f) * mouseScrollStep, f2 * mouseScrollStep);
                                this.twoFingerLastX = x;
                                this.twoFingerLastY = y;
                            }
                        } else if (pointerCount == 1) {
                            float x2 = motionEvent.getX();
                            float y2 = motionEvent.getY();
                            float f3 = x2 - this.lastX;
                            float f4 = y2 - this.lastY;
                            if (!this.moved && Math.hypot(x2 - this.startX, y2 - this.startY) > scaledTouchSlop) {
                                this.moved = true;
                            }
                            float mouseSensitivity = VirtualMouseOverlay.this.prefs.getMouseSensitivity();
                            VirtualMouseOverlay.this.moveCursorBy(f3 * mouseSensitivity, f4 * mouseSensitivity);
                            this.lastX = x2;
                            this.lastY = y2;
                        }
                        return true;
                    case 4:
                    default:
                        return false;
                    case 5:
                        if (this.tapDragActive) {
                            this.tapDragActive = false;
                            VirtualMouseOverlay.this.releaseMouseButton(1);
                        }
                        if (pointerCount >= 2) {
                            this.twoFingerLastX = (motionEvent.getX(0) + motionEvent.getX(1)) * 0.5f;
                            this.twoFingerLastY = (motionEvent.getY(0) + motionEvent.getY(1)) * 0.5f;
                            this.moved = false;
                        }
                        return true;
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toggleDragLock() {
        this.dragLocked = !this.dragLocked;
        if (this.btnDragLock != null) {
            this.btnDragLock.setBackground(ModUiUtils.roundRect(this.dragLocked ? ModUiUtils.COLOR_KEY_LOCKED : ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 1.0f));
        }
        if (this.dragLocked) {
            pressMouseButton(1);
        } else {
            releaseMouseButton(1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveCursorBy(float f, float f2) {
        moveCursorTo(this.cursorX + f, this.cursorY + f2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveCursorTo(float f, float f2) {
        Point windowSize = ModUiUtils.getWindowSize(this.activity);
        this.cursorX = clamp(f, 0.0f, Math.max(1.0f, windowSize.x - 1.0f));
        this.cursorY = clamp(f2, 0.0f, Math.max(1.0f, windowSize.y - 1.0f));
        if (this.cursorView != null && this.cursorView.isAttachedToWindow()) {
            this.cursorParams.x = Math.round(this.cursorX) - 1;
            this.cursorParams.y = Math.round(this.cursorY) - 1;
            try {
                this.wm.updateViewLayout(this.cursorView, this.cursorParams);
            } catch (Throwable th) {
            }
        }
        if (this.heldButtons != 0) {
            sendMouseNative(2, this.heldButtons, 0, 0.0f, 0.0f);
        } else {
            sendMouseHover();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clickMouseButton(final int i) {
        if ((this.heldButtons & i) != 0) {
            releaseMouseButton(i);
        } else {
            pressMouseButton(i);
            this.handler.postDelayed(new Runnable() { // from class: com.artcraft.mod.VirtualMouseOverlay.11
                @Override // java.lang.Runnable
                public void run() {
                    if (VirtualMouseOverlay.this.showing && (VirtualMouseOverlay.this.heldButtons & i) != 0) {
                        VirtualMouseOverlay.this.releaseMouseButton(i);
                    }
                }
            }, TAP_CLICK_HOLD_MS);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pressMouseButton(int i) {
        if (this.heldButtons == 0) {
            sendMouseHover();
            this.heldButtons = i;
            sendMouseNative(0, this.heldButtons, i, 0.0f, 0.0f);
        } else {
            this.heldButtons |= i;
            sendMouseNative(11, this.heldButtons, i, 0.0f, 0.0f);
        }
        updateCursorAccent();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseMouseButton(int i) {
        if (this.dragLocked && i == 1) {
            this.dragLocked = false;
            if (this.btnDragLock != null) {
                this.btnDragLock.setBackground(ModUiUtils.roundRect(ModUiUtils.COLOR_KEY_BG, ModUiUtils.COLOR_BORDER, 6.0f, 1.0f));
            }
        }
        int i2 = this.heldButtons & (~i);
        this.heldButtons = i2;
        if (i2 == 0) {
            sendMouseNative(1, 0, i, 0.0f, 0.0f);
            sendMouseHover();
        } else {
            sendMouseNative(12, i2, i, 0.0f, 0.0f);
        }
        updateCursorAccent();
    }

    private void releaseHeldButtons() {
        this.dragLocked = false;
        if (this.heldButtons != 0) {
            int i = this.heldButtons;
            this.heldButtons = 0;
            sendMouseNative(1, 0, i, 0.0f, 0.0f);
            sendMouseHover();
        }
        updateCursorAccent();
    }

    private void updateCursorAccent() {
        if (this.cursorView != null) {
            this.cursorView.setPressedButtons(this.heldButtons);
        }
    }

    private void sendMouseHover() {
        sendMouseNative(7, this.heldButtons, 0, 0.0f, 0.0f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendMouseScroll(float f, float f2) {
        sendMouseNative(8, this.heldButtons, 0, f2, f);
    }

    private void sendMouseNative(int i, int i2, int i3, float f, float f2) {
        int[] iArr = new int[2];
        this.activity.getWindow().getDecorView().getLocationOnScreen(iArr);
        ModNative.nativeSendMouseEvent(i, this.cursorX - iArr[0], this.cursorY - iArr[1], i2, i3, 0, f, f2);
    }

    private static LinearLayout.LayoutParams marginRight(int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, ModUiUtils.dp(26.0f));
        layoutParams.rightMargin = ModUiUtils.dp(i);
        return layoutParams;
    }

    private static LinearLayout.LayoutParams weightButtonParams(float f, int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, ModUiUtils.dp(28.0f), f);
        layoutParams.rightMargin = ModUiUtils.dp(i);
        return layoutParams;
    }

    private static float clamp(float f, float f2, float f3) {
        return Math.max(f2, Math.min(f3, f));
    }

    private static final class CursorView extends View {
        private final Path arrowPath;
        private final Paint fillPaint;
        private float scale;
        private int sizePx;
        private final Paint strokePaint;

        CursorView(Context context, float f) {
            super(context);
            this.fillPaint = new Paint(1);
            this.strokePaint = new Paint(1);
            this.arrowPath = new Path();
            this.fillPaint.setColor(-1);
            this.fillPaint.setStyle(Paint.Style.FILL);
            this.strokePaint.setColor(ViewCompat.MEASURED_STATE_MASK);
            this.strokePaint.setStyle(Paint.Style.STROKE);
            this.strokePaint.setStrokeJoin(Paint.Join.ROUND);
            updateScale(f);
        }

        void setPressedButtons(int i) {
            if ((i & 1) != 0) {
                this.fillPaint.setColor(-7536690);
            } else if ((i & 2) != 0) {
                this.fillPaint.setColor(-11143);
            } else {
                this.fillPaint.setColor(-1);
            }
            invalidate();
        }

        void updateScale(float f) {
            this.scale = Math.max(0.6f, Math.min(2.2f, f));
            this.sizePx = Math.max(24, Math.round(ModUiUtils.systemDensity() * 24.0f * this.scale));
            this.strokePaint.setStrokeWidth(Math.max(2.0f, ModUiUtils.systemDensity() * 1.8f * this.scale));
            rebuildPath();
            requestLayout();
            invalidate();
        }

        private void rebuildPath() {
            float f = this.sizePx / 24.0f;
            this.arrowPath.reset();
            this.arrowPath.moveTo(1.0f, 1.0f);
            this.arrowPath.lineTo(1.0f, 19.5f * f);
            float f2 = 15.2f * f;
            this.arrowPath.lineTo(5.8f * f, f2);
            this.arrowPath.lineTo(9.4f * f, 22.5f * f);
            this.arrowPath.lineTo(12.2f * f, 21.1f * f);
            float f3 = 8.7f * f;
            float f4 = f * 14.0f;
            this.arrowPath.lineTo(f3, f4);
            this.arrowPath.lineTo(f2, f4);
            this.arrowPath.close();
        }

        @Override // android.view.View
        protected void onMeasure(int i, int i2) {
            setMeasuredDimension(this.sizePx, this.sizePx);
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            canvas.drawPath(this.arrowPath, this.fillPaint);
            canvas.drawPath(this.arrowPath, this.strokePaint);
        }
    }
}
