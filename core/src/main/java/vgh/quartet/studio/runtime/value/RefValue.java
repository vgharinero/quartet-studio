package vgh.quartet.studio.runtime.value;

public record RefValue(String value, Kind kind) implements Value {

  public enum Kind {
    USER,
    LABEL,
    TEMP
  }

  public static RefValue fromRaw(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new IllegalArgumentException("Reference value cannot be null or blank");
    }

    if (raw.startsWith("@")) {
      return new RefValue(raw.substring(1), parseKind(raw.charAt(1)));
    }

    return new RefValue(raw, Kind.USER);
  }

  private static Kind parseKind(char prefix) {
    return switch (prefix) {
      case 'T' -> Kind.TEMP;
      case 'L' -> Kind.LABEL;
      default -> throw new IllegalArgumentException("Unknown reference prefix: " + prefix);
    };
  }

  @Override
  public String toString() {
    return switch (kind) {
      case TEMP, LABEL -> "@" + value;
      case USER -> value;
    };
  }
}
