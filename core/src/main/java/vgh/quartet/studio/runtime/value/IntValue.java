package vgh.quartet.studio.runtime.value;

public record IntValue(int value) implements Value {
  @Override
  public String toString() {
    return String.valueOf(value);
  }
}
