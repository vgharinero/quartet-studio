package vgh.lava.runtime.value;

public sealed interface Value
    permits CharValue, IntValue, FloatValue, BoolValue, RefValue, EmptyValue {}
