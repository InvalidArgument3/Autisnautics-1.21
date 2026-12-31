package dev.wyseman.packfixes;

public final class HarnessDigContext {
    public static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    private HarnessDigContext() {}
}
