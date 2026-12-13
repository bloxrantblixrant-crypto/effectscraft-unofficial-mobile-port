package com.artcraft.mod;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.profileinstaller.ProfileVerifier;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: /home/runner/work/effectscraft-unofficial-mobile-port/effectscraft-unofficial-mobile-port/unpacked/classes2.dex */
public final class ModPrefs {
    private static final String KEY_HUB_COLLAPSED = "hub_collapsed";
    private static final String KEY_HUB_X = "hub_x";
    private static final String KEY_HUB_Y = "hub_y";
    private static final String KEY_KBD_CUSTOM_KEYS = "kbd_custom_keys";
    private static final String KEY_KBD_ENABLED = "kbd_enabled";
    private static final String KEY_KBD_FULL_MODE = "kbd_full_mode";
    private static final String KEY_KBD_OPACITY = "kbd_opacity";
    private static final String KEY_KBD_SCALE = "kbd_scale";
    private static final String KEY_KBD_X = "kbd_x";
    private static final String KEY_KBD_Y = "kbd_y";
    private static final String KEY_MOUSE_CURSOR_SCALE = "mouse_cursor_scale";
    private static final String KEY_MOUSE_ENABLED = "mouse_enabled";
    private static final String KEY_MOUSE_FULLSCREEN_PAD = "mouse_fullscreen_pad";
    private static final String KEY_MOUSE_SCROLL_LINES = "mouse_scroll_lines";
    private static final String KEY_MOUSE_SENSITIVITY = "mouse_sensitivity";
    private static final String KEY_MOUSE_X = "mouse_x";
    private static final String KEY_MOUSE_Y = "mouse_y";
    private static final String KEY_OVERRIDE_DPI = "override_dpi";
    private static final String KEY_PAD_X = "pad_x";
    private static final String KEY_PAD_Y = "pad_y";
    public static final int META_MOD_ALT = 4;
    public static final int META_MOD_CTRL = 1;
    public static final int META_MOD_META = 8;
    public static final int META_MOD_SHIFT = 2;
    private static final String PREFS_NAME = "effectcraft_mod_prefs";
    private final SharedPreferences prefs;

    public static final class CustomKeyDef {
        public final int keyCode;
        public final String label;
        public final int modMask;

        public CustomKeyDef(String str, int i, int i2) {
            this.label = str;
            this.keyCode = i;
            this.modMask = i2;
        }

        public int toAndroidMetaState() {
            int i;
            if ((this.modMask & 1) == 0) {
                i = 0;
            } else {
                i = 12288;
            }
            if ((this.modMask & 2) != 0) {
                i |= 65;
            }
            if ((this.modMask & 4) != 0) {
                i |= 18;
            }
            if ((this.modMask & 8) != 0) {
                return i | ProfileVerifier.CompilationStatus.RESULT_CODE_ERROR_CANT_WRITE_PROFILE_VERIFICATION_RESULT_CACHE_FILE;
            }
            return i;
        }
    }

    public ModPrefs(Context context) {
        Context applicationContext = context.getApplicationContext();
        this.prefs = (applicationContext != null ? applicationContext : context).getSharedPreferences(PREFS_NAME, 0);
    }

    public int getOverrideDpi() {
        return this.prefs.getInt(KEY_OVERRIDE_DPI, 0);
    }

    public void setOverrideDpi(int i) {
        this.prefs.edit().putInt(KEY_OVERRIDE_DPI, i <= 0 ? 0 : Math.max(72, Math.min(720, i))).apply();
    }

    public boolean isMouseEnabled() {
        return this.prefs.getBoolean(KEY_MOUSE_ENABLED, false);
    }

    public void setMouseEnabled(boolean z) {
        this.prefs.edit().putBoolean(KEY_MOUSE_ENABLED, z).apply();
    }

    public boolean isMouseFullscreenPad() {
        return this.prefs.getBoolean(KEY_MOUSE_FULLSCREEN_PAD, false);
    }

    public void setMouseFullscreenPad(boolean z) {
        this.prefs.edit().putBoolean(KEY_MOUSE_FULLSCREEN_PAD, z).apply();
    }

    public float getMouseSensitivity() {
        return this.prefs.getFloat(KEY_MOUSE_SENSITIVITY, 1.35f);
    }

    public void setMouseSensitivity(float f) {
        this.prefs.edit().putFloat(KEY_MOUSE_SENSITIVITY, Math.max(0.3f, Math.min(4.0f, f))).apply();
    }

    public float getMouseCursorScale() {
        return this.prefs.getFloat(KEY_MOUSE_CURSOR_SCALE, 1.0f);
    }

    public void setMouseCursorScale(float f) {
        this.prefs.edit().putFloat(KEY_MOUSE_CURSOR_SCALE, Math.max(0.6f, Math.min(2.2f, f))).apply();
    }

    public float getMouseScrollStep() {
        return this.prefs.getFloat(KEY_MOUSE_SCROLL_LINES, 1.5f);
    }

    public void setMouseScrollStep(float f) {
        this.prefs.edit().putFloat(KEY_MOUSE_SCROLL_LINES, Math.max(0.5f, Math.min(6.0f, f))).apply();
    }

    public float getMouseX(float f) {
        return this.prefs.getFloat(KEY_MOUSE_X, f);
    }

    public float getMouseY(float f) {
        return this.prefs.getFloat(KEY_MOUSE_Y, f);
    }

    public void setMousePos(float f, float f2) {
        this.prefs.edit().putFloat(KEY_MOUSE_X, f).putFloat(KEY_MOUSE_Y, f2).apply();
    }

    public int getPadX(int i) {
        return this.prefs.getInt(KEY_PAD_X, i);
    }

    public int getPadY(int i) {
        return this.prefs.getInt(KEY_PAD_Y, i);
    }

    public void setPadPos(int i, int i2) {
        this.prefs.edit().putInt(KEY_PAD_X, i).putInt(KEY_PAD_Y, i2).apply();
    }

    public boolean isKeyboardEnabled() {
        return this.prefs.getBoolean(KEY_KBD_ENABLED, false);
    }

    public void setKeyboardEnabled(boolean z) {
        this.prefs.edit().putBoolean(KEY_KBD_ENABLED, z).apply();
    }

    public boolean isKeyboardFullMode() {
        return this.prefs.getBoolean(KEY_KBD_FULL_MODE, true);
    }

    public void setKeyboardFullMode(boolean z) {
        this.prefs.edit().putBoolean(KEY_KBD_FULL_MODE, z).apply();
    }

    public int getKeyboardOpacityPercent() {
        return this.prefs.getInt(KEY_KBD_OPACITY, 88);
    }

    public void setKeyboardOpacityPercent(int i) {
        this.prefs.edit().putInt(KEY_KBD_OPACITY, Math.max(35, Math.min(100, i))).apply();
    }

    public float getKeyboardScale() {
        return this.prefs.getFloat(KEY_KBD_SCALE, 1.0f);
    }

    public void setKeyboardScale(float f) {
        this.prefs.edit().putFloat(KEY_KBD_SCALE, Math.max(0.75f, Math.min(1.5f, f))).apply();
    }

    public int getKeyboardX(int i) {
        return this.prefs.getInt(KEY_KBD_X, i);
    }

    public int getKeyboardY(int i) {
        return this.prefs.getInt(KEY_KBD_Y, i);
    }

    public void setKeyboardPos(int i, int i2) {
        this.prefs.edit().putInt(KEY_KBD_X, i).putInt(KEY_KBD_Y, i2).apply();
    }

    public int getHubX(int i) {
        return this.prefs.getInt(KEY_HUB_X, i);
    }

    public int getHubY(int i) {
        return this.prefs.getInt(KEY_HUB_Y, i);
    }

    public void setHubPos(int i, int i2) {
        this.prefs.edit().putInt(KEY_HUB_X, i).putInt(KEY_HUB_Y, i2).apply();
    }

    public boolean isHubCollapsed() {
        return this.prefs.getBoolean(KEY_HUB_COLLAPSED, true);
    }

    public void setHubCollapsed(boolean z) {
        this.prefs.edit().putBoolean(KEY_HUB_COLLAPSED, z).apply();
    }

    public List<CustomKeyDef> getCustomKeys() {
        String string = this.prefs.getString(KEY_KBD_CUSTOM_KEYS, null);
        ArrayList arrayList = new ArrayList();
        if (string == null || string.isEmpty()) {
            return defaultCustomKeys();
        }
        try {
            JSONArray jSONArray = new JSONArray(string);
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObject = jSONArray.getJSONObject(i);
                String strOptString = jSONObject.optString("label", "Key");
                int iOptInt = jSONObject.optInt("keyCode", 62);
                int iOptInt2 = jSONObject.optInt("modMask", 0);
                if (!strOptString.isEmpty() && iOptInt > 0) {
                    arrayList.add(new CustomKeyDef(strOptString, iOptInt, iOptInt2));
                }
            }
            return arrayList;
        } catch (Throwable th) {
            return defaultCustomKeys();
        }
    }

    public void setCustomKeys(List<CustomKeyDef> list) {
        JSONArray jSONArray = new JSONArray();
        for (CustomKeyDef customKeyDef : list) {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("label", customKeyDef.label);
            jSONObject.put("keyCode", customKeyDef.keyCode);
            jSONObject.put("modMask", customKeyDef.modMask);
            jSONArray.put(jSONObject);
        }
        this.prefs.edit().putString(KEY_KBD_CUSTOM_KEYS, jSONArray.toString()).apply();
    }

    public void addCustomKey(CustomKeyDef customKeyDef) {
        List<CustomKeyDef> customKeys = getCustomKeys();
        customKeys.add(customKeyDef);
        setCustomKeys(customKeys);
    }

    public void removeCustomKey(int i) {
        List<CustomKeyDef> customKeys = getCustomKeys();
        if (i >= 0 && i < customKeys.size()) {
            customKeys.remove(i);
            setCustomKeys(customKeys);
        }
    }

    private static List<CustomKeyDef> defaultCustomKeys() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new CustomKeyDef("Play", 62, 0));
        arrayList.add(new CustomKeyDef("Undo", 54, 1));
        arrayList.add(new CustomKeyDef("Redo", 54, 3));
        arrayList.add(new CustomKeyDef("Copy", 31, 1));
        arrayList.add(new CustomKeyDef("Paste", 50, 1));
        arrayList.add(new CustomKeyDef("Save", 47, 1));
        return arrayList;
    }
}
