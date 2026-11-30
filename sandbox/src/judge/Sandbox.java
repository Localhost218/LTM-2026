package judge;

import com.sun.net.httpserver.HttpServer;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.DatagramSocket;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * May cham offline cho de thi Lap trinh mang PTIT.
 *
 * Sandbox nay KHONG doc code cua ban. No chi:
 *   1) sinh mot bo input RANDOM moi lan ban goi request*  -> khong hard-code duoc
 *   2) doc goi tin ban nop ve va doi chieu voi dap an chuan cua chinh bo input do
 *
 * Chay: sandbox/run.ps1   (hoac run.sh)
 */
public final class Sandbox {

    private static final int DEFAULT_MINUTES = 60;
    private static final int DEFAULT_WS_PORT = 8080;

    public static void main(String[] args) throws Exception {
        Map<String, String> opt = parse(args);

        if (opt.containsKey("help")) {
            usage();
            return;
        }
        if (opt.containsKey("list")) {
            printCatalog();
            return;
        }
        if (opt.containsKey("selftest")) {
            String n = opt.get("selftest");
            System.exit(selftest(n.isBlank() ? 200 : Integer.parseInt(n)) ? 0 : 1);
        }
        if (opt.containsKey("seed")) {
            long s = Long.parseLong(opt.get("seed"));
            Gen.seed(s);
            Log.info("seed = " + s + Log.dim("  (input se lap lai y nguyen - chi dung de debug)"));
        }

        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

        banner();
        List<Problem> chosen = choose(opt, stdin);
        // Ma de phat ra cho thi sinh la RANDOM moi phien, khong phai ma trong danh muc.
        chosen = Bank.issueCodes(chosen);
        if (chosen.isEmpty()) {
            Log.err("khong chon duoc de nao, thoat.");
            return;
        }
        int minutes = minutes(opt, stdin);
        int wsPort = Integer.parseInt(opt.getOrDefault("ws-port", String.valueOf(DEFAULT_WS_PORT)));

        Judge judge = new Judge(chosen, minutes);
        printPaper(judge, wsPort);

        // ---- mo cac cong ----
        Set<Flavor> flavors = new LinkedHashSet<>();
        for (Problem p : chosen) flavors.add(p.flavor);

        Log.line("  " + Log.bold("DANG MO CAC CONG"));
        List<ServerSocket> tcp = new ArrayList<>();
        List<DatagramSocket> udp = new ArrayList<>();
        HttpServer http = null;
        try {
            tcp = TcpSandbox.start(judge, flavors);
            udp = UdpSandbox.start(judge, flavors);
            RmiSandbox.start(judge, flavors);
            http = SoapSandbox.start(judge, flavors, wsPort);
        } catch (java.net.BindException | IllegalStateException e) {
            for (ServerSocket s : tcp) try { s.close(); } catch (Exception ignored) { }
            for (DatagramSocket s : udp) s.close();
            if (http != null) http.stop(0);
            Log.line("");
            Log.err("khong mo duoc cong: " + e.getMessage());
            Log.line("");
            Log.line("  Thuong la do " + Log.bold("mot sandbox khac van dang chay") + ". Cach xu ly:");
            Log.line("    1) Sang cua so sandbox cu, bam " + Log.bold("q") + " + Enter de dung han.");
            Log.line("    2) Hoac xem ai dang giu cong roi dung tien trinh do:");
            Log.line("       " + Log.dim("netstat -ano | findstr \":2206 :2207 :2208 :2209 :2210 :2211 :1099 :8080\""));
            Log.line("       " + Log.dim("taskkill /PID <pid> /F"));
            Log.line("    3) Neu chi vuong cong SOAP, doi port: " + Log.dim("run.ps1 --ws-port=8081"));
            Log.line("");
            System.exit(2);
        }

        Log.line("");
        Log.line("  " + Log.green("San sang.") + " Sandbox treo " + Log.bold(minutes + " phut")
                + " - gui request bao nhieu lan cung duoc, moi lan la mot bo input moi.");
        // Chi ghi bang ma de SAU khi da mo cong: mot phien bind that bai khong duoc
        // ghi de bang ma cua phien dang chay.
        if (opt.containsKey("paper-out")) writePaper(judge, wsPort, opt.get("paper-out"));
        Log.line("  " + Log.dim("Lenh: [Enter] bang diem   d = in lai de   q = dung han"));
        Log.line("");

        ticker(judge);
        watchdog(judge);
        java.util.concurrent.atomic.AtomicBoolean stop = new java.util.concurrent.atomic.AtomicBoolean(false);
        console(judge, stdin, wsPort, stop);

        // Luong chinh CHI cho den deadline. Khong doc stdin o day: tren Windows, khi chay
        // nen voi cua so an, System.in.available() co the khong bao gio tra ve, va the la
        // sandbox treo qua gio.
        while (!judge.expired() && !stop.get()) Thread.sleep(300);

        // ---- dong ----
        Log.line("");
        Log.info("het gio / dung sandbox - dang dong cac cong...");
        for (ServerSocket s : tcp) try { s.close(); } catch (Exception ignored) { }
        for (DatagramSocket s : udp) s.close();
        if (http != null) http.stop(0);
        judge.board();
        Log.line("  " + Log.dim("Chay lai run.ps1 de co mot de thi khac voi input khac."));
        System.exit(0);
    }

    // ================= chon de =================

    private static List<Problem> choose(Map<String, String> opt, BufferedReader in) throws Exception {
        String mode = opt.get("mode");
        if (mode == null && opt.containsKey("q")) mode = "one";
        if (mode == null && opt.containsKey("proto")) mode = "proto";

        if (mode == null) {
            Log.line("  " + Log.bold("1") + ") De thi random   " + Log.dim("3 TCP (3 dang khac nhau) + 1 UDP + 1 RMI + 1 SOAP"));
            Log.line("  " + Log.bold("2") + ") Luyen 1 protocol " + Log.dim("mo ca 12 de cua TCP / UDP / RMI / WS"));
            Log.line("  " + Log.bold("3") + ") Luyen dung 1 bai " + Log.dim("chon theo ma danh muc hoac so thu tu"));
            Log.line("  " + Log.bold("4") + ") Mo toan bo 48 de");
            Log.line("");
            String pick = ask(in, "  Chon [1-4] (Enter = 1): ");
            mode = switch (pick) {
                case "2" -> "proto";
                case "3" -> "one";
                case "4" -> "all";
                default  -> "exam";
            };
        }

        switch (mode) {
            case "all":
                return Bank.all();

            case "proto": {
                String ps = opt.get("proto");
                if (ps == null) {
                    Log.line("");
                    Log.line("  TCP | UDP | RMI | WS");
                    ps = ask(in, "  Protocol (Enter = TCP): ");
                    if (ps.isBlank()) ps = "TCP";
                }
                Proto proto;
                try {
                    proto = Proto.valueOf(ps.trim().toUpperCase());
                } catch (IllegalArgumentException e) {
                    Log.err("protocol khong hop le: " + ps);
                    return List.of();
                }
                return Bank.of(proto);
            }

            case "one": {
                String code = opt.get("q");
                if (code == null) {
                    printCatalog();
                    code = ask(in, "  Nhap ma danh muc hoac so thu tu: ");
                }
                Problem p = resolveOne(code);
                if (p == null) {
                    Log.err("khong tim thay de: " + code);
                    return List.of();
                }
                return List.of(p);
            }

            default:
                return Bank.exam();
        }
    }

    private static Problem resolveOne(String code) {
        String c = code.trim();
        if (c.matches("\\d+")) {
            int idx = Integer.parseInt(c);
            List<Problem> all = Bank.all();
            if (idx >= 1 && idx <= all.size()) return all.get(idx - 1);
            return null;
        }
        return Bank.byCode(c);
    }

    private static int minutes(Map<String, String> opt, BufferedReader in) throws Exception {
        if (opt.containsKey("minutes")) return Math.max(1, Integer.parseInt(opt.get("minutes")));
        String s = ask(in, "  Thoi gian treo (phut, Enter = " + DEFAULT_MINUTES + "): ");
        if (s.isBlank()) return DEFAULT_MINUTES;
        try {
            return Math.max(1, Integer.parseInt(s.trim()));
        } catch (NumberFormatException e) {
            return DEFAULT_MINUTES;
        }
    }

    private static String ask(BufferedReader in, String prompt) throws Exception {
        System.out.print(prompt);
        System.out.flush();
        String s = in.readLine();
        return s == null ? "" : s.trim();
    }

    // ================= in de =================

    private static void banner() {
        Log.line("");
        Log.line("  " + Log.bold("LTM-2026 SANDBOX") + "  "
                + Log.dim("may cham offline - khong doc code, chi doc goi tin, input random moi lan goi"));
        Log.line("  " + Log.rule(76));
        Log.line("");
    }

    private static void printPaper(Judge judge, int wsPort) {
        Log.line("");
        Log.line("  " + Log.rule(76));
        Log.line("  " + Log.bold("DE THI") + Log.dim("   " + judge.problems().size() + " cau, "
                + judge.minutes + " phut"));
        Log.line("  " + Log.rule(76));
        Log.line("  " + Log.yellow("Trong bai lam: doi HOST thanh \"localhost\" (hoac 127.0.0.1), GIU NGUYEN port."));
        Log.line("  " + Log.yellow("studentCode dung ma nao cung duoc; qCode phai COPY tu de duoi day."));
        Log.line("  " + Log.yellow("qCode duoc phat RANDOM moi phien - chay lai sandbox la mot bo ma khac."));
        Log.line("  " + Log.yellow("qCode PHAN BIET chu hoa/thuong - copy nguyen van."));
        Log.line("");

        int i = 1;
        for (Problem p : judge.problems()) {
            Log.line("  " + Log.rule(76));
            Log.line("  " + Log.bold("[" + i++ + "] " + p.qCode) + "   "
                    + Log.blue(p.proto().label) + Log.dim("  /  " + p.flavor.name().toLowerCase()));
            Log.line("  " + p.title);
            Log.line("  " + Log.dim("Ket noi : " + endpoint(p, wsPort)));
            Log.line("  " + Log.dim("Cach mo : " + p.flavor.how));
            Log.line("");
            for (String line : p.statement.split("\n")) Log.line("    " + line);
            Log.line("");
        }
        Log.line("  " + Log.rule(76));
        Log.line("");
    }

    private static String endpoint(Problem p, int wsPort) {
        return switch (p.proto()) {
            case TCP -> "TCP  localhost:" + p.port();
            case UDP -> "UDP  localhost:" + p.port();
            case RMI -> "RMI  localhost:1099  lookup(\"" + rmiName(p.flavor) + "\")";
            case WS -> "HTTP http://localhost:" + wsPort + SoapSpec.of(p.flavor).path() + "?wsdl";
        };
    }

    private static String rmiName(Flavor f) {
        return switch (f) {
            case RMI_DATA   -> "RMIDataService";
            case RMI_CHAR   -> "RMICharacterService";
            case RMI_BYTE   -> "RMIByteService";
            case RMI_OBJECT -> "RMIObjectService";
            default         -> "?";
        };
    }

    private static void printCatalog() {
        Log.line("");
        Log.line("  " + Log.bold("DANH MUC 48 DE"));
        Log.line("  " + Log.dim("Cot dau la ma danh muc (dung cho --q=). qCode phat cho thi sinh la ma"));
        Log.line("  " + Log.dim("random 8 ky tu, sinh moi khi mo phien - xem trong de thi.")); 
        Log.line("  " + Log.rule(76));
        int i = 1;
        Proto last = null;
        for (Problem p : Bank.all()) {
            if (p.proto() != last) {
                last = p.proto();
                Log.line("  " + Log.blue("-- " + last.label + " --"));
            }
            Log.line(String.format("  %2d) %-10s %-14s %s", i++, p.id,
                    p.flavor.name().toLowerCase(), p.title));
        }
        Log.line("  " + Log.rule(76));
        Log.line("");
    }

    // ================= vong lap dieu khien =================

    private static void ticker(Judge judge) {
        Thread t = new Thread(() -> {
            Set<Long> said = new LinkedHashSet<>();
            while (!judge.expired()) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    return;
                }
                long ms = judge.deadline - System.currentTimeMillis();
                long left = (ms + 59_999) / 60_000;   // lam tron LEN: "con 1 phut" la con duoi 1 phut
                if ((left == 30 || left == 15 || left == 5 || left == 1) && said.add(left)) {
                    Log.info(Log.yellow("con " + left + " phut"));
                }
            }
        }, "ticker");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Doc lenh ban phim tren mot thread DAEMON: readLine() co quyen block bao lau cung duoc,
     * JVM van thoat dung gio vi luong chinh dem deadline va goi System.exit.
     */
    private static void console(Judge judge, BufferedReader in, int wsPort,
                                java.util.concurrent.atomic.AtomicBoolean stop) {
        Thread t = new Thread(() -> {
            try {
                String cmd;
                while ((cmd = in.readLine()) != null) {
                    if (judge.expired()) return;
                    cmd = cmd.trim().toLowerCase();
                    if (cmd.equals("q") || cmd.equals("quit") || cmd.equals("exit")) {
                        stop.set(true);
                        return;
                    }
                    if (cmd.equals("d") || cmd.equals("de")) printPaper(judge, wsPort);
                    else judge.board();
                }
            } catch (Exception ignored) {
                // khong co ban phim (chay nen) -> bo qua, luong chinh van dem gio
            }
        }, "console");
        t.setDaemon(true);
        t.start();
    }

    /** Luoi an toan: neu buoc dong cong bi treo thi van thoat han sau deadline 15 giay. */
    private static void watchdog(Judge judge) {
        Thread t = new Thread(() -> {
            while (System.currentTimeMillis() < judge.deadline + 15_000) {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    return;
                }
            }
            Log.err("watchdog: qua gio 15 giay ma chua dong xong - thoat cuong che");
            Runtime.getRuntime().halt(0);
        }, "watchdog");
        t.setDaemon(true);
        t.start();
    }

    // ================= selftest =================

    /**
     * Sinh moi de n lan va kiem tra: khong nem exception, kieu payload/expected dung voi dang,
     * object payload serialize duoc that (neu khong thi thi sinh se an StreamCorrupted/NotSerializable).
     */
    private static boolean selftest(int n) {
        Log.line("");
        Log.line("  " + Log.bold("SELFTEST") + Log.dim("  " + n + " lan sinh de cho moi bai"));
        Log.line("  " + Log.rule(76));
        int bad = 0;
        for (Problem p : Bank.all()) {
            String err = null;
            for (int i = 0; i < n && err == null; i++) {
                try {
                    err = checkTask(p, p.fresh());
                } catch (Throwable t) {
                    err = t.getClass().getSimpleName() + ": " + t.getMessage();
                }
            }
            if (err == null) {
                Log.line(String.format("  %-10s %-14s %s", p.id, p.flavor.name().toLowerCase(), Log.green("ok")));
            } else {
                bad++;
                Log.line(String.format("  %-10s %-14s %s", p.id, p.flavor.name().toLowerCase(), Log.red(err)));
            }
        }
        Log.line("  " + Log.rule(76));
        Log.line("  " + (bad == 0
                ? Log.green("tat ca " + Bank.all().size() + " de deu sinh duoc va dung kieu")
                : Log.red(bad + " de co van de")));
        Log.line("");
        return bad == 0;
    }

    private static String checkTask(Problem p, Task t) throws Exception {
        if (t == null) return "fresh() tra ve null";
        if (t.payload == null) return "payload null";
        if (t.expected == null) return "expected null";

        switch (p.flavor) {
            case TCP_BYTE, TCP_CHAR, TCP_GZIP, UDP_DATATYPE, UDP_STRING, RMI_CHAR -> {
                if (!(t.payload instanceof String)) return "payload phai la String, dang la " + cls(t.payload);
                if (!(t.expected instanceof String)) return "expected phai la String, dang la " + cls(t.expected);
                if (((String) t.payload).indexOf('\n') >= 0) return "payload chua newline - se pha framing theo dong";
            }
            case TCP_DATA -> {
                String e = vals(t.payload, "payload");
                if (e != null) return e;
                return vals(t.expected, "expected");
            }
            case TCP_NIO -> {
                if (!(t.payload instanceof String) && !(t.payload instanceof List<?>)) {
                    return "payload phai la String hoac List<String>, dang la " + cls(t.payload);
                }
                if (!(t.expected instanceof String)) return "expected phai la String";
            }
            case TCP_OBJECT, UDP_OBJECT, RMI_OBJECT -> {
                if (!(t.payload instanceof java.io.Serializable)) return "payload khong Serializable";
                if (t.expected.getClass() != t.payload.getClass()) {
                    return "expected khac class voi payload (" + cls(t.expected) + " vs " + cls(t.payload) + ")";
                }
                byte[] b = UdpSandbox.serialize(t.payload);
                Object back = UdpSandbox.deserialize(b, 0, b.length);
                if (back == null) return "serialize/deserialize that bai";
            }
            case RMI_BYTE -> {
                if (!(t.payload instanceof byte[])) return "payload phai la byte[], dang la " + cls(t.payload);
                if (!(t.expected instanceof byte[])) return "expected phai la byte[], dang la " + cls(t.expected);
            }
            case RMI_DATA -> {
                if (!(t.payload instanceof java.io.Serializable)) return "payload khong Serializable";
            }
            case WS_DATA, WS_CHAR, WS_OBJECT -> {
                SoapSpec.Svc svc = SoapSpec.of(p.flavor);
                if (p.reqOp == null || p.subOp == null) return "de SOAP thieu reqOp/subOp";
                SoapSpec.Op req = svc.op(p.reqOp);
                SoapSpec.Op sub = svc.op(p.subOp);
                if (req == null) return "reqOp '" + p.reqOp + "' khong co tren " + svc.portType();
                if (sub == null) return "subOp '" + p.subOp + "' khong co tren " + svc.portType();
                if (req.isSubmit()) return "reqOp '" + p.reqOp + "' la operation nop bai";
                if (!sub.isSubmit()) return "subOp '" + p.subOp + "' la operation lay de";
                String e1 = xt(req.ret(), t.payload, "payload");
                if (e1 != null) return e1;
                return xt(sub.arg(), t.expected, "expected");
            }
        }
        return null;
    }

    private static String vals(Object o, String what) {
        if (!(o instanceof List<?> l)) return what + " phai la List<Val>, dang la " + cls(o);
        if (l.isEmpty()) return what + " rong";
        for (Object x : l) {
            if (!(x instanceof Val v)) return what + " chua phan tu khong phai Val: " + cls(x);
            if (v.v == null) return what + " co Val thieu gia tri (kieu " + v.typeName() + ")";
        }
        return null;
    }

    private static String xt(SoapSpec.XT t, Object o, String what) {
        boolean ok = switch (t) {
            case STRING      -> o instanceof String;
            case INT_LIST    -> allOf(o, Integer.class);
            case DOUBLE_LIST -> allOf(o, Double.class);
            case STRING_LIST -> allOf(o, String.class);
            case BEAN        -> o instanceof Map<?, ?>;
            case BEAN_LIST   -> allOf(o, Map.class);
            case NONE        -> true;
        };
        return ok ? null : what + " khong khop kieu SOAP " + t + " (dang la " + cls(o) + ")";
    }

    private static boolean allOf(Object o, Class<?> k) {
        if (!(o instanceof List<?> l)) return false;
        for (Object x : l) if (!k.isInstance(x)) return false;
        return true;
    }

    private static String cls(Object o) {
        return o == null ? "null" : o.getClass().getSimpleName();
    }

    // ================= args =================

    private static Map<String, String> parse(String[] args) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String a : args) {
            if (!a.startsWith("--")) continue;
            String body = a.substring(2);
            int eq = body.indexOf('=');
            if (eq < 0) out.put(body, "");
            else out.put(body.substring(0, eq), body.substring(eq + 1));
        }
        return out;
    }


    /**
     * Ghi bang ma de ra file TSV: maDanhMuc, qCode, dang, port, ten bai.
     * File nay CHI chua ma de, khong chua input hay dap an - dung de copy nhanh
     * qCode vao bai lam, hoac de script tu dong doc. Mo bang --paper-out=FILE.
     */
    private static void writePaper(Judge judge, int wsPort, String path) {
        StringBuilder sb = new StringBuilder("# maDanhMuc\tqCode\tdang\tport\ttenBai\n");
        for (Problem p : judge.problems()) {
            int port = p.proto() == Proto.WS ? wsPort : p.port();
            sb.append(p.id).append('\t').append(p.qCode).append('\t')
              .append(p.flavor.name().toLowerCase()).append('\t')
              .append(port).append('\t').append(p.title).append('\n');
        }
        try {
            java.nio.file.Path f = java.nio.file.Path.of(path);
            if (f.getParent() != null) java.nio.file.Files.createDirectories(f.getParent());
            java.nio.file.Files.writeString(f, sb.toString(), StandardCharsets.UTF_8);
            Log.info("bang ma de -> " + f.toAbsolutePath());
        } catch (java.io.IOException e) {
            Log.err("khong ghi duoc " + path + ": " + e.getMessage());
        }
    }

    private static void usage() {
        List<String> lines = new ArrayList<>(List.of(
                "",
                "  sandbox - may cham offline LTM-2026",
                "",
                "  --mode=exam|proto|one|all   exam = 3 TCP + 1 UDP + 1 RMI + 1 SOAP (mac dinh)",
                "  --proto=TCP|UDP|RMI|WS      dung voi mode=proto",
                "  --q=TB01SUMD                dung voi mode=one (ma danh muc hoac so thu tu)",
                "  --minutes=60                thoi gian treo",
                "  --ws-port=8080              port HTTP cho SOAP",
                "  --paper-out=FILE            ghi bang ma de (TSV) ra file de copy nhanh",
                "  --seed=123                  co dinh random (chi de debug, thi that khong dung)",
                "  --list                      in danh muc 48 de roi thoat",
                "  --help                      in tro giup nay",
                ""));
        for (String l : lines) Log.line(l);
    }

    private Sandbox() {}
}
