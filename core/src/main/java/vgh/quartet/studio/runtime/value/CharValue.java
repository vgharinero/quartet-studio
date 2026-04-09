package vgh.quartet.studio.runtime.value;

public record CharValue(char value) implements Value {
  @Override
  public String toString() {
    return "'" + value + "'";
  }
}
