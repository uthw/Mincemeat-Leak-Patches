package dev.leakpatches;

/** The threads whose Zeta memo slots are cleared regularly. */
public final class MainThreads {
    private static volatile Thread client;
    private static volatile Thread server;

    private MainThreads() {}

    static void client() { client = Thread.currentThread(); }
    static void server() { server = Thread.currentThread(); }
    static void serverStopped() { server = null; }

    public static boolean isCurrent() {
        Thread t = Thread.currentThread();
        return t == client || t == server;
    }
}
