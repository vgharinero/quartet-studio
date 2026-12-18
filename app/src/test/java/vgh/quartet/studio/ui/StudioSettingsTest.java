package vgh.quartet.studio.ui;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class StudioSettingsTest {
    @Test void persistsSettingsAndBoundsInvalidValues() throws Exception {
        var prefs = Preferences.userRoot().node("quartet-test-" + UUID.randomUUID());
        try {
            assertEquals(StudioSettings.defaults(), StudioSettings.load(prefs));
            var config = new StudioSettings(StudioSettings.Theme.DARK, "es", true, true, 19, 8,
                    false, true, "/tmp/with spaces/python", 32, 500, 301, false, true);
            config.save(prefs);
            assertEquals(config, StudioSettings.load(prefs));
            prefs.put("theme", "missing");
            prefs.putInt("timeout", 0);
            prefs.putInt("delay", -3);
            var loaded = StudioSettings.load(prefs);
            assertEquals(StudioSettings.Theme.SYSTEM, loaded.theme());
            assertEquals(1, loaded.timeout());
            assertEquals(20, loaded.delay());
        } finally {
            prefs.removeNode();
        }
    }
}
