package vgh.quartet.studio.runtime.value;

public record PointerValue(int address) implements Value {
    @Override
    public String toString() {
        return "ptr(0x" + Integer.toHexString(address).toUpperCase() + ")";
    }
}
