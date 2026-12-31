package io.github.reserveword.imblocker.common;

public final class IMManager {
    public static int updateCaretCalls;

    private IMManager() {
    }

    public static void updateCaretPosition() {
        updateCaretCalls++;
    }
}
