package judge;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * 6 dang TCP, moi dang mot port - giong may thi that:
 *   2206 byte tho | 2207 Data*Stream | 2208 BufferedReader/Writer
 *   2209 Object*Stream | 2210 GZIP | 2211 NIO frame
 */
public final class TcpSandbox {

    private static final int FIRST_MS = 180_000;  // cho thi sinh ket noi / suy nghi
    private static final int IDLE_MS  = 400;      // vet het segment con lai cua mot cum

    private TcpSandbox() {}

    public static List<ServerSocket> start(Judge j, Collection<Flavor> flavors) throws IOException {
        Set<Flavor> want = new LinkedHashSet<>();
        for (Flavor f : flavors) if (f.proto == Proto.TCP) want.add(f);

        List<ServerSocket> socks = new ArrayList<>();
        for (Flavor f : want) {
            ServerSocket ss = new ServerSocket();
            ss.setReuseAddress(true);
            ss.bind(new InetSocketAddress("0.0.0.0", f.port));
            socks.add(ss);
            Thread t = new Thread(() -> acceptLoop(j, f, ss), "tcp-" + f.port);
            t.setDaemon(true);
            t.start();
            Log.info("TCP  " + Log.bold("0.0.0.0:" + f.port) + "  " + Log.dim(f.how));
        }
        return socks;
    }

    private static void acceptLoop(Judge j, Flavor f, ServerSocket ss) {
        while (!ss.isClosed()) {
            try {
                Socket s = ss.accept();
                Thread t = new Thread(() -> serve(j, f, s), "tcp-" + f.port + "-conn");
                t.setDaemon(true);
                t.start();
            } catch (IOException e) {
                if (!ss.isClosed()) Log.err("accept " + f.port + ": " + e.getMessage());
                return;
            }
        }
    }

    private static void serve(Judge j, Flavor f, Socket raw) {
        String who = raw.getInetAddress().getHostAddress() + ":" + raw.getPort();
        try (Socket s = raw) {
            s.setTcpNoDelay(true);
            switch (f) {
                case TCP_BYTE   -> byteFlow(j, s, who);
                case TCP_DATA   -> dataFlow(j, s, who);
                case TCP_CHAR   -> charFlow(j, s, who);
                case TCP_OBJECT -> objectFlow(j, s, who);
                case TCP_GZIP   -> gzipFlow(j, s, who);
                case TCP_NIO    -> nioFlow(j, s, who);
                default         -> throw new IllegalStateException("dang la " + f);
            }
        } catch (SocketTimeoutException e) {
            Log.err(who + " het thoi gian cho - thi sinh khong gui du du lieu");
        } catch (Exception e) {
            Log.err(who + " " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    // ---------- dung chung ----------

    /** Tim de tu goi request dau tien. Tra ve null va ghi log neu khong hop le. */
    private static Problem resolve(Judge j, Flavor f, String raw, String who) {
        String[] id = Net.parse(raw);
        if (id == null) {
            j.reject(null, who, "khong doc duoc studentCode;qCode tu [" + raw.trim() + "]");
            return null;
        }
        Problem p = j.find(id[1]);
        if (p == null) {
            j.reject(id[1], who + " / " + id[0], "qCode khong thuoc phien nay");
            return null;
        }
        if (p.flavor != f) {
            j.reject(id[1], who + " / " + id[0],
                    "qCode nay la dang " + p.flavor + " -> phai goi port " + p.port() + ", khong phai " + f.port);
            return null;
        }
        return p;
    }

    private static String whoOf(String who, String raw) {
        String[] id = Net.parse(raw);
        return who + (id == null ? "" : " / " + id[0]);
    }

    // ---------- 2206: byte tho ----------

    private static void byteFlow(Judge j, Socket s, String who) throws Exception {
        InputStream in = s.getInputStream();
        OutputStream out = s.getOutputStream();

        byte[] req = Net.chunk(s, in, FIRST_MS, IDLE_MS);
        if (req.length == 0) return;
        String raw = new String(req, StandardCharsets.UTF_8);
        Problem p = resolve(j, Flavor.TCP_BYTE, raw, who);
        if (p == null) {
            out.write("ERR;qCode khong hop le".getBytes(StandardCharsets.UTF_8));
            out.flush();
            return;
        }
        String by = whoOf(who, raw);
        Task t = j.issueLocal(p);
        j.onRequest(p, by, t.payload);

        out.write(t.payload instanceof byte[] b ? b : String.valueOf(t.payload).getBytes(StandardCharsets.UTF_8));
        out.flush();

        byte[] ansBytes = Net.chunk(s, in, FIRST_MS, IDLE_MS);
        Object got = t.expected instanceof byte[]
                ? ansBytes
                : Cmp.norm(new String(ansBytes, StandardCharsets.UTF_8));
        j.grade(p, by, t.expected, got);
    }

    // ---------- 2207: DataInputStream / DataOutputStream ----------

    @SuppressWarnings("unchecked")
    private static void dataFlow(Judge j, Socket s, String who) throws Exception {
        DataInputStream in = new DataInputStream(s.getInputStream());
        DataOutputStream out = new DataOutputStream(s.getOutputStream());

        s.setSoTimeout(FIRST_MS);
        String raw = in.readUTF();
        Problem p = resolve(j, Flavor.TCP_DATA, raw, who);
        if (p == null) {
            out.writeUTF("ERR;qCode khong hop le");
            out.flush();
            return;
        }
        String by = whoOf(who, raw);
        Task t = j.issueLocal(p);
        j.onRequest(p, by, t.payload);

        for (Val v : (List<Val>) t.payload) v.write(out);
        out.flush();

        List<Val> want = (List<Val>) t.expected;
        List<Val> got = new ArrayList<>(want.size());
        for (Val v : want) got.add(Val.type(v.t).read(in));
        j.grade(p, by, want, got);
    }

    // ---------- 2208: BufferedReader / BufferedWriter ----------

    private static void charFlow(Judge j, Socket s, String who) throws Exception {
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));

        s.setSoTimeout(FIRST_MS);
        String raw = in.readLine();
        if (raw == null) return;
        Problem p = resolve(j, Flavor.TCP_CHAR, raw, who);
        if (p == null) {
            out.write("ERR;qCode khong hop le");
            out.newLine();
            out.flush();
            return;
        }
        String by = whoOf(who, raw);
        Task t = j.issueLocal(p);
        j.onRequest(p, by, t.payload);

        out.write(String.valueOf(t.payload));
        out.newLine();
        out.flush();

        String ans = in.readLine();
        j.grade(p, by, t.expected, Cmp.norm(ans == null ? "" : ans));
    }

    // ---------- 2209: ObjectInputStream / ObjectOutputStream ----------

    private static void objectFlow(Judge j, Socket s, String who) throws Exception {
        // Client mau mo ObjectInputStream TRUOC -> no dang cho header cua phia server.
        // Vi vay server phai tao ObjectOutputStream + flush header truoc khi doc.
        ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
        out.flush();
        s.setSoTimeout(FIRST_MS);
        ObjectInputStream in = new ObjectInputStream(s.getInputStream());

        Object first = in.readObject();
        String raw = String.valueOf(first);
        Problem p = resolve(j, Flavor.TCP_OBJECT, raw, who);
        if (p == null) {
            out.writeObject("ERR;qCode khong hop le");
            out.flush();
            return;
        }
        String by = whoOf(who, raw);
        Task t = j.issueLocal(p);
        j.onRequest(p, by, t.payload);

        out.writeObject(t.payload);
        out.flush();
        out.reset();

        Object got = in.readObject();
        j.grade(p, by, t.expected, got);
    }

    // ---------- 2210: GZIP ----------

    private static void gzipFlow(Judge j, Socket s, String who) throws Exception {
        // Client tao GZIPOutputStream truoc (header di ngay), nen server doc duoc luon.
        s.setSoTimeout(FIRST_MS);
        GZIPInputStream gin = new GZIPInputStream(s.getInputStream());

        String raw = gzLine(gin);
        if (raw == null) return;
        Problem p = resolve(j, Flavor.TCP_GZIP, raw, who);

        GZIPOutputStream gout = new GZIPOutputStream(s.getOutputStream(), true);
        if (p == null) {
            gout.write("ERR;qCode khong hop le\n".getBytes(StandardCharsets.UTF_8));
            gout.flush();
            return;
        }
        String by = whoOf(who, raw);
        Task t = j.issueLocal(p);
        j.onRequest(p, by, t.payload);

        gout.write((t.payload + "\n").getBytes(StandardCharsets.UTF_8));
        gout.flush();

        String ans = gzLine(gin);
        j.grade(p, by, t.expected, Cmp.norm(ans == null ? "" : ans));
    }

    /**
     * Doc mot dong tu GZIPInputStream bang read() THO.
     *
     * KHONG dung BufferedReader o day: voi luong gzip syncFlush, InflaterInputStream.available()
     * luon tra 1 (vi chua gap trailer), nen StreamDecoder cua InputStreamReader doc them mot
     * nhip nua va an ngay EOFException "Unexpected end of ZLIB input stream". Cac client mau
     * trong repo cung doc tho bang in.read(buffer) vi dung ly do nay.
     */
    private static String gzLine(GZIPInputStream in) throws IOException {
        java.io.ByteArrayOutputStream acc = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        while (true) {
            int n;
            try {
                n = in.read(buf);
            } catch (java.io.EOFException e) {
                // client dong luong giua duong - lay nhung gi da nhan duoc
                n = -1;
            }
            if (n <= 0) {
                return acc.size() == 0 ? null : new String(acc.toByteArray(), StandardCharsets.UTF_8);
            }
            for (int i = 0; i < n; i++) {
                if (buf[i] == '\n') {
                    acc.write(buf, 0, i);
                    return new String(acc.toByteArray(), StandardCharsets.UTF_8);
                }
            }
            acc.write(buf, 0, n);
        }
    }

    // ---------- 2211: NIO frame (4 byte length + payload) ----------

    private static void nioFlow(Judge j, Socket s, String who) throws Exception {
        DataInputStream in = new DataInputStream(s.getInputStream());
        DataOutputStream out = new DataOutputStream(s.getOutputStream());

        s.setSoTimeout(FIRST_MS);
        String raw = readFrame(in);
        Problem p = resolve(j, Flavor.TCP_NIO, raw, who);
        if (p == null) {
            writeFrame(out, "ERR;qCode khong hop le");
            return;
        }
        String by = whoOf(who, raw);
        Task t = j.issueLocal(p);
        j.onRequest(p, by, t.payload);

        if (t.payload instanceof List<?> frames) {
            for (Object fr : frames) writeFrame(out, String.valueOf(fr));
        } else {
            writeFrame(out, String.valueOf(t.payload));
        }

        String ans = readFrame(in);
        j.grade(p, by, t.expected, Cmp.norm(ans));
    }

    private static String readFrame(DataInputStream in) throws IOException {
        int len = in.readInt();
        if (len < 0 || len > (1 << 20)) throw new IOException("frame length vo ly: " + len);
        byte[] b = new byte[len];
        in.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }

    private static void writeFrame(DataOutputStream out, String payload) throws IOException {
        byte[] b = payload.getBytes(StandardCharsets.UTF_8);
        out.writeInt(b.length);
        out.write(b);
        out.flush();
    }
}
