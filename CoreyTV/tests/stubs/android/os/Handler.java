package android.os;

public class Handler {
    public Handler(Looper ignored) { }
    public boolean post(Runnable action) { action.run(); return true; }
}
