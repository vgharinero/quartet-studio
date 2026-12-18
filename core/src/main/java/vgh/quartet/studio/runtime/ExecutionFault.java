package vgh.quartet.studio.runtime;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/** Retain arguments so an existing debugger error can be redisplayed in another locale. */
public final class ExecutionFault extends RuntimeException {
    private final String key;
    private final Object[] arguments;

    public ExecutionFault(String key, Object... arguments) {
        this.key = key;
        this.arguments = arguments;
    }

    public String describe(Locale locale) {
        var bundle = ResourceBundle.getBundle("vgh.quartet.studio.runtime.Faults", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
        return new MessageFormat(bundle.getString(key), locale).format(arguments);
    }

    @Override public String getMessage() { return describe(Locale.ENGLISH); }
}
