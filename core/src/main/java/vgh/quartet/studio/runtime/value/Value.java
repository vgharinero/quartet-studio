package vgh.quartet.studio.runtime.value;

public sealed interface Value
    permits CharValue, IntValue, FloatValue, BoolValue, RefValue, PointerValue, EmptyValue {}
