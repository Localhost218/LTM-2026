package judge;

/** Mot lan sinh de: du lieu gui cho thi sinh + dap an chuan tuong ung. */
public final class Task {
    public final Object payload;
    public final Object expected;
    public final String note;

    public Task(Object payload, Object expected) {
        this(payload, expected, null);
    }

    public Task(Object payload, Object expected, String note) {
        this.payload = payload;
        this.expected = expected;
        this.note = note;
    }
}
