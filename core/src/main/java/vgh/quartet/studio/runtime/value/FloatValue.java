package vgh.quartet.studio.runtime.value;

public record FloatValue(double value) implements Value {
  @Override
  public String toString() {
    return String.valueOf(value);
  }
}
