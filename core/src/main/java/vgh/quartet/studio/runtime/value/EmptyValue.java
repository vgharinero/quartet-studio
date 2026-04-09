package vgh.quartet.studio.runtime.value;

public final class EmptyValue implements Value {
  public static final EmptyValue INSTANCE = new EmptyValue();

  private EmptyValue() {}

  @Override
  public String toString() {
    return "_";
  }
}
