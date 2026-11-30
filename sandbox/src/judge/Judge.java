package judge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Trang thai cua mot phien sandbox: de nao dang mo, de nao da phat cho ai,
 * va bang diem. Sandbox khong doc code thi sinh - chi doc goi tin va doi chieu.
 */
public final class Judge {

    /** Mot de da phat ra: giu lai de + bo du lieu da sinh de con cham duoc. */
    public static final class Issued {
        public final Problem problem;
        public final Task task;

        Issued(Problem problem, Task task) {
            this.problem = problem;
            this.task = task;
        }
    }

    public static final class Stat {
        public int requests;
        public int submits;
        public int ac;
        public long firstAcAt = -1;
    }

    private final Map<String, Problem> active = new LinkedHashMap<>();
    private final Map<String, Issued> pending = new ConcurrentHashMap<>();
    /** qCode viet HOA -> qCode dung case, chi de bao loi go sai hoa/thuong. */
    private final Map<String, String> folded = new LinkedHashMap<>();
    private final Map<String, Stat> stats = new LinkedHashMap<>();
    private final long startedAt = System.currentTimeMillis();

    public final long deadline;
    public final int minutes;

    public Judge(List<Problem> problems, int minutes) {
        this.minutes = minutes;
        this.deadline = startedAt + minutes * 60_000L;
        for (Problem p : problems) {
            active.put(p.qCode, p);
            folded.put(p.qCode.toUpperCase(), p.qCode);
            stats.put(p.qCode, new Stat());
        }
    }

    public List<Problem> problems() { return new ArrayList<>(active.values()); }

    public boolean expired() { return System.currentTimeMillis() > deadline; }

    public String remaining() {
        long ms = Math.max(0, deadline - System.currentTimeMillis());
        return String.format("%02d:%02d", ms / 60_000, (ms % 60_000) / 1000);
    }

    /**
     * Tim de theo qCode. PHAN BIET hoa/thuong, giong may thi that.
     * Tra ve null neu qCode khong thuoc phien nay.
     */
    public Problem find(String qCode) {
        if (qCode == null) return null;
        return active.get(qCode.trim());
    }

    /** Neu chi sai chu hoa/thuong thi tra ve ma dung, nguoc lai null. */
    public String caseHint(String qCode) {
        if (qCode == null) return null;
        String right = folded.get(qCode.trim().toUpperCase());
        return right == null || right.equals(qCode.trim()) ? null : right;
    }

    public Stat stat(Problem p) { return stats.computeIfAbsent(p.qCode, k -> new Stat()); }

    // ---- phat de / nhan bai ----

    /** Phat de cho mot ket noi TCP - ket noi tu giu Task nen khong can khoa pending. */
    public Task issueLocal(Problem p) {
        stat(p).requests++;
        return p.fresh();
    }

    /** Phat de gan voi mot khoa (requestId voi UDP, studentCode|qCode voi RMI/SOAP). */
    public Issued issue(String key, Problem p) {
        Issued is = new Issued(p, p.fresh());
        pending.put(key, is);
        stat(p).requests++;
        return is;
    }

    public Issued peek(String key) { return key == null ? null : pending.get(key); }

    public Issued take(String key) { return key == null ? null : pending.remove(key); }

    // ---- cham ----

    public void onRequest(Problem p, String who, Object payload) {
        Log.conn(Log.bold(p.qCode) + " " + Log.dim("(" + p.flavor.name().toLowerCase() + ")") + "  <- " + who);
        Log.send("de phat ra: " + Cmp.show(payload));
    }

    /**
     * So sanh dap an. Day la toan bo "tri thong minh" cua sandbox: no khong doc code
     * thi sinh, chi doi chieu goi tin nhan duoc voi ket qua chuan cua bo input vua sinh.
     */
    public boolean grade(Problem p, String who, Object expected, Object got) {
        Stat s = stat(p);
        s.submits++;
        Log.recv("bai nop  : " + Cmp.show(got));

        String why = null;
        boolean ok;
        if (expected != null && got != null
                && expected.getClass() == got.getClass()
                && !expected.getClass().getName().startsWith("java.")
                && !expected.getClass().isArray()) {
            why = Reflect.diff(expected, got);
            ok = why == null;
        } else {
            ok = Cmp.eq(expected, got);
        }

        if (ok) {
            s.ac++;
            if (s.firstAcAt < 0) s.firstAcAt = System.currentTimeMillis();
            Log.ac(Log.bold(p.qCode) + "  " + p.title + "  " + Log.dim("(" + who + ")"));
        } else {
            Log.wa(Log.bold(p.qCode) + "  " + p.title + "  " + Log.dim("(" + who + ")"));
            Log.line("        expected : " + Log.green(Cmp.show(expected)));
            Log.line("        got      : " + Log.red(Cmp.show(got)));
            if (why != null) Log.line("        lech     : " + why);
        }
        return ok;
    }

    public void reject(String qCode, String who, String why) {
        String hint = caseHint(qCode);
        if (hint != null) why += " - go sai chu hoa/thuong, ma dung la " + Log.bold(hint);
        Log.err("tu choi " + Log.bold(qCode == null ? "?" : qCode) + " tu " + who + ": " + why);
    }

    // ---- bang diem ----

    public void board() {
        Log.line("");
        Log.line("  " + Log.bold("BANG DIEM") + Log.dim("   con lai " + remaining()));
        Log.line("  " + Log.rule(80));
        Log.line(String.format("  %-9s %-9s %-13s %-26s %4s %4s %4s",
                "qCode", "ma dm", "dang", "ten bai", "req", "nop", "AC"));
        Log.line("  " + Log.rule(80));
        int solved = 0;
        for (Problem p : active.values()) {
            Stat s = stat(p);
            if (s.ac > 0) solved++;
            String mark = s.ac > 0 ? Log.green("yes") : (s.submits > 0 ? Log.red("no ") : Log.dim(" - "));
            Log.line(String.format("  %-9s %-9s %-13s %-26s %4d %4d %4s",
                    p.qCode, p.id, p.flavor.name().toLowerCase(), cut(p.title, 26),
                    s.requests, s.submits, mark));
        }
        Log.line("  " + Log.rule(80));
        Log.line("  Da giai: " + Log.bold(solved + "/" + active.size()));
        Log.line("");
    }

    private static String cut(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n - 1) + "~";
    }
}
