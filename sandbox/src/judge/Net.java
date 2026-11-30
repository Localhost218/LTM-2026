package judge;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;

public final class Net {

    private Net() {}

    /**
     * Doc "studentCode;qCode" cho moi bien the ma cac client mau dung:
     * "B23DCCN465;C64967DD", ";B23DCCN465;C64967DD", co hoac khong co newline o cuoi.
     * Tra ve {studentCode, qCode} hoac null.
     */
    public static String[] parse(String raw) {
        if (raw == null) return null;
        String[] parts = raw.trim().split(";");
        String sc = null, qc = null;
        for (String part : parts) {
            String v = part.trim();
            if (v.isEmpty()) continue;
            sc = qc;
            qc = v;
        }
        if (qc == null) return null;
        return new String[] { sc == null ? "?" : sc, qc };
    }

    /**
     * Doc mot "cum" byte: cho toi khi co byte dau tien, roi vet them cho den khi
     * im lang idleMs. Can thiet vi TCP co the chia goi tin thanh nhieu segment.
     */
    public static byte[] chunk(Socket s, InputStream in, int firstMs, int idleMs) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        s.setSoTimeout(firstMs);
        int n = in.read(buf);
        if (n <= 0) return new byte[0];
        bos.write(buf, 0, n);
        s.setSoTimeout(idleMs);
        try {
            int m;
            while ((m = in.read(buf)) > 0) bos.write(buf, 0, m);
        } catch (SocketTimeoutException ignored) {
            // het du lieu moi -> coi nhu da nhan du cum nay
        }
        return bos.toByteArray();
    }
}
