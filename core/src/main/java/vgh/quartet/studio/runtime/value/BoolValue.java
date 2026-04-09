package vgh.quartet.studio.runtime.value;

public record BoolValue(boolean value) implements Value {
  @Override
  public String toString() {
    return String.valueOf(value);
  }
}
