package judge;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 3 dang UDP, port giu dung may thi that:
 *   2207 du lieu so | 2208 chuoi | 2209 object serialize
 *
 * Framing text:   gui ";studentCode;qCode" -> nhan "requestId;data" -> gui "requestId;answer"
 * Framing object: gui ";studentCode;qCode" -> nhan 8 byte requestId + object -> gui 8 byte requestId + object
 *
 * requestId la chia khoa chong hard-code: moi lan request sinh mot id moi gan voi mot bo
 * du lieu moi; nop kem id khong con hieu luc thi sandbox khong biet dang cham bai nao.
 */
public final class UdpSandbox {

    private static final int BUF = 65507;

    private UdpSandbox() {}

    public static List<DatagramSocket> start(Judge j, Collection<Flavor> flavors) throws Exception {
        Set<Flavor> want = new LinkedHashSet<>();
        for (Flavor f : flavors) if (f.proto == Proto.UDP) want.add(f);

        List<DatagramSocket> socks = new ArrayList<>();
        for (Flavor f : want) {
            DatagramSocket ds = new DatagramSocket(null);
            ds.setReuseAddress(true);
            ds.bind(new InetSocketAddress("0.0.0.0", f.port));
            socks.add(ds);
            Thread t = new Thread(() -> loop(j, f, ds), "udp-" + f.port);
            t.setDaemon(true);
            t.start();
            Log.info("UDP  " + Log.bold("0.0.0.0:" + f.port) + "  " + Log.dim(f.how));
        }
        return socks;
    }

    private static void loop(Judge j, Flavor f, DatagramSocket ds) {
        byte[] buf = new byte[BUF];
        while (!ds.isClosed()) {
            try {
                DatagramPacket p = new DatagramPacket(buf, buf.length);
                ds.receive(p);
                handle(j, f, ds, p);
            } catch (Exception e) {
                if (!ds.isClosed()) {
                    Log.err("udp " + f.port + ": " + e.getClass().getSimpleName() + " " + e.getMessage());
                }
            }
        }
    }

    private static void handle(Judge j, Flavor f, DatagramSocket ds, DatagramPacket p) throws Exception {
        String who = p.getAddress().getHostAddress() + ":" + p.getPort();
        byte[] data = new byte[p.getLength()];
        System.arraycopy(p.getData(), p.getOffset(), data, 0, p.getLength());

        // Phan biet "goi nop bai" voi "goi xin de": goi nop bai bat dau bang requestId dang cho.
        String head = data.length >= 8 ? new String(data, 0, 8, StandardCharsets.UTF_8) : "";
        String key = f.name() + "|" + head;
        Judge.Issued pending = j.peek(key);

        if (pending != null) submit(j, f, key, pending, data, who);
        else                 request(j, f, ds, p, data, who);
    }

    // ---------- xin de ----------

    private static void request(Judge j, Flavor f, DatagramSocket ds, DatagramPacket p,
                                byte[] data, String who) throws Exception {
        String raw = new String(data, StandardCharsets.UTF_8);
        String[] id = Net.parse(raw);
        if (id == null) {
            j.reject(null, who, "goi tin khong doc duoc: [" + raw.trim() + "]");
            return;
        }
        Problem prob = j.find(id[1]);
        if (prob == null) {
            j.reject(id[1], who + " / " + id[0], "qCode khong thuoc phien nay");
            return;
        }
        if (prob.flavor != f) {
            j.reject(id[1], who + " / " + id[0],
                    "qCode nay la dang " + prob.flavor + " -> phai goi port " + prob.port() + ", khong phai " + f.port);
            return;
        }

        String requestId = newId(j, f);
        Judge.Issued is = j.issue(f.name() + "|" + requestId, prob);
        String by = who + " / " + id[0];
        j.onRequest(prob, by, is.task.payload);
        Log.send("requestId = " + Log.bold(requestId));

        byte[] out;
        if (f == Flavor.UDP_OBJECT) {
            byte[] obj = serialize(is.task.payload);
            out = new byte[8 + obj.length];
            System.arraycopy(requestId.getBytes(StandardCharsets.UTF_8), 0, out, 0, 8);
            System.arraycopy(obj, 0, out, 8, obj.length);
        } else {
            out = (requestId + ";" + is.task.payload).getBytes(StandardCharsets.UTF_8);
        }
        ds.send(new DatagramPacket(out, out.length, p.getAddress(), p.getPort()));
    }

    /** requestId dai dung 8 byte - client mau cat cung 8 byte dau o dang object. */
    private static String newId(Judge j, Flavor f) {
        while (true) {
            String id = Gen.from("ABCDEF0123456789", 8);
            if (j.peek(f.name() + "|" + id) == null) return id;
        }
    }

    // ---------- nop bai ----------

    private static void submit(Judge j, Flavor f, String key, Judge.Issued is,
                               byte[] data, String who) throws Exception {
        Problem prob = is.problem;
        Object got;
        if (f == Flavor.UDP_OBJECT) {
            if (data.length <= 8) {
                j.reject(prob.qCode, who, "goi nop bai thieu phan object (chi co " + data.length + " byte)");
                return;
            }
            got = deserialize(data, 8, data.length - 8);
        } else {
            String s = new String(data, StandardCharsets.UTF_8);
            int cut = s.indexOf(';');
            got = cut < 0 ? "" : Cmp.norm(s.substring(cut + 1));
        }
        j.take(key);
        j.grade(prob, who, is.task.expected, got);
    }

    // ---------- serialize ----------

    static byte[] serialize(Object o) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(o);
            oos.flush();
        }
        return bos.toByteArray();
    }

    static Object deserialize(byte[] b, int off, int len) throws Exception {
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(b, off, len))) {
            return ois.readObject();
        }
    }
}
