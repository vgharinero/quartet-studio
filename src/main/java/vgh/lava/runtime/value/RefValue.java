package vgh.lava.runtime.value;

public final class RefValue implements Value {

    public enum Kind {
        USER,
        LABEL,
        TEMP
    }

    private String value;
    private Kind kind;

    public RefValue(String value) {
        this.value = value;
        this.kind = inferKind(value);
    }

    private Kind inferKind(String value) {
        if (value.startsWith("-L")) {
            return Kind.LABEL;
        }
        if (value.startsWith("-T")) {
            return Kind.TEMP;
        }

        return Kind.USER;
    }

    public String value() {
        return value;
    }

    public Kind kind() {
        return kind;
    }

}
