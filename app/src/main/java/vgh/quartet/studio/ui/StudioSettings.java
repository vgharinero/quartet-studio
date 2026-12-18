package vgh.quartet.studio.ui;

import vgh.quartet.studio.utils.RunEngine;

import java.util.Locale;
import java.util.prefs.Preferences;

record StudioSettings(Theme theme, String language, boolean reduced, boolean nativeFrame,
                      int font, int tab, boolean numbers, boolean wrap, String python,
                      int timeout, int delay, int limit, boolean follow, boolean reopen) {
    enum Theme { SYSTEM, LIGHT, DARK }

    static StudioSettings defaults() {
        return new StudioSettings(Theme.SYSTEM, "es".equals(Locale.getDefault().getLanguage()) ? "es" : "en",
                false, false, 15, 4, true, false, "", 10, 90, 10000, true, false);
    }

    static StudioSettings load(Preferences p) {
        var d = defaults();
        Theme theme;
        try { theme = Theme.valueOf(p.get("theme", d.theme.name())); }
        catch (IllegalArgumentException ex) { theme = Theme.SYSTEM; }
        return new StudioSettings(theme, "es".equals(p.get("language", d.language)) ? "es" : "en",
                p.getBoolean("reduceMotion", false), p.getBoolean("nativeFrame", false),
                Math.clamp(p.getInt("font", d.font), 11, 28), Math.clamp(p.getInt("tab", d.tab), 1, 8),
                p.getBoolean("numbers", true), p.getBoolean("wrap", false), p.get("python", ""),
                Math.clamp(p.getInt("timeout", d.timeout), 1, 300),
                Math.clamp(p.getInt("delay", d.delay), 20, 2000),
                Math.clamp(p.getInt("limit", d.limit), 1, 1000000),
                p.getBoolean("follow", true), p.getBoolean("reopen", false));
    }

    void save(Preferences p) {
        p.put("theme", theme.name());
        p.put("language", language);
        p.putBoolean("reduceMotion", reduced);
        p.putBoolean("nativeFrame", nativeFrame);
        p.putInt("font", font);
        p.putInt("tab", tab);
        p.putBoolean("numbers", numbers);
        p.putBoolean("wrap", wrap);
        p.put("python", python);
        p.putInt("timeout", timeout);
        p.putInt("delay", delay);
        p.putInt("limit", limit);
        p.putBoolean("follow", follow);
        p.putBoolean("reopen", reopen);
    }

    RunEngine engine() {
        var engine = new RunEngine();
        if (!python.isBlank()) engine.setPythonPath(python);
        engine.setTimeoutSeconds(timeout);
        return engine;
    }
}
