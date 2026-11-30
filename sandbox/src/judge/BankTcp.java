package judge;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 12 de TCP: 2 de cho moi dang (byte, Data*, Buffered*, Object*, GZIP, NIO). */
public final class BankTcp {

    private BankTcp() {}

    public static List<Problem> all() {
        List<Problem> p = new ArrayList<>();

        // ============================ 2206 - byte tho ============================

        p.add(new Problem("TB01SUMD", Flavor.TCP_BYTE,
                "Tong cac so cach nhau boi dau |", """
                a. Mo Socket, lay InputStream/OutputStream, gui chuoi "studentCode;qCode" (UTF-8, khong newline).
                b. Server tra ve mot chuoi cac so nguyen cach nhau boi ky tu '|', vi du: 12|-45|7|103
                c. Tinh TONG tat ca cac so do.
                d. Gui ket qua ve server duoi dang chuoi thap phan, khong kem ky tu nao khac.""",
                () -> {
                    int[] a = Gen.ints(Gen.i(6, 14), -500, 500);
                    long sum = 0;
                    for (int v : a) sum += v;
                    return new Task(Gen.join(a, "|"), String.valueOf(sum));
                }));

        p.add(new Problem("TB02SEC2", Flavor.TCP_BYTE,
                "So lon thu hai", """
                a. Mo Socket, lay InputStream/OutputStream, gui chuoi "studentCode;qCode".
                b. Server tra ve cac so nguyen DOI MOT KHAC NHAU, cach nhau boi ky tu '|'.
                c. Tim so LON THU HAI trong day.
                d. Gui ve chuoi thap phan cua so do.""",
                () -> {
                    int n = Gen.i(6, 12);
                    int[] a = Gen.distinctInts(n, -999, 999);
                    int[] s = a.clone();
                    Arrays.sort(s);
                    return new Task(Gen.join(a, "|"), String.valueOf(s[n - 2]));
                }));

        // ================== 2207 - DataInputStream / DataOutputStream ==================

        p.add(new Problem("TD01SMPR", Flavor.TCP_DATA,
                "Tong va tich hai so", """
                a. Mo Socket, bao DataInputStream/DataOutputStream, gui "studentCode;qCode" bang writeUTF.
                b. Server gui ve LAN LUOT: readInt() -> a, readInt() -> b.
                c. Tinh sum = a + b va mul = a * b.
                d. Gui ve LAN LUOT: writeInt(sum) roi writeInt(mul), sau do flush.""",
                () -> {
                    int a = Gen.i(-1000, 1000), b = Gen.i(-1000, 1000);
                    return new Task(List.of(Val.i(a), Val.i(b)),
                                    List.of(Val.i(a + b), Val.i(a * b)));
                }));

        p.add(new Problem("TD02GCLC", Flavor.TCP_DATA,
                "UCLN va BCNN", """
                a. Mo Socket, bao DataInputStream/DataOutputStream, gui "studentCode;qCode" bang writeUTF.
                b. Server gui ve: readInt() -> a, readInt() -> b (ca hai deu duong).
                c. Tinh UCLN va BCNN cua a, b.
                d. Gui ve: writeInt(ucln) roi writeLong(bcnn), sau do flush.""",
                () -> {
                    int a = Gen.i(2, 5000), b = Gen.i(2, 5000);
                    int g = gcd(a, b);
                    long lcm = (long) a / g * b;
                    return new Task(List.of(Val.i(a), Val.i(b)),
                                    List.of(Val.i(g), Val.l(lcm)));
                }));

        // ================= 2208 - BufferedReader / BufferedWriter =================

        p.add(new Problem("TC01DUPC", Flavor.TCP_CHAR,
                "Dem ky tu xuat hien lap", """
                a. Mo Socket, bao BufferedReader/BufferedWriter, gui "studentCode;qCode" + newLine() + flush.
                b. Server tra ve mot dong van ban (co the chua dau cach).
                c. BO QUA ky tu trang. Voi moi ky tu xuat hien NHIEU HON 1 LAN, in ra "<ky tu>:<so lan>," theo
                   thu tu LAN DAU xuat hien. Moi cap deu ket thuc bang dau phay, KE CA cap cuoi cung.
                   Vi du "aba cb" -> "a:2,b:2,"
                d. Gui ket qua ve bang write(...) + newLine() + flush.""",
                () -> {
                    String s = Gen.words(Gen.i(3, 5), " ");
                    Map<Character, Integer> cnt = new LinkedHashMap<>();
                    for (char c : s.toCharArray()) {
                        if (c == ' ') continue;
                        cnt.merge(c, 1, Integer::sum);
                    }
                    StringBuilder sb = new StringBuilder();
                    for (Map.Entry<Character, Integer> e : cnt.entrySet()) {
                        if (e.getValue() > 1) sb.append(e.getKey()).append(':').append(e.getValue()).append(',');
                    }
                    return new Task(s, sb.toString());
                }));

        p.add(new Problem("TC02EDUM", Flavor.TCP_CHAR,
                "Loc email ten mien .edu.vn", """
                a. Mo Socket, bao BufferedReader/BufferedWriter, gui "studentCode;qCode" + newLine() + flush.
                b. Server tra ve mot dong gom nhieu email cach nhau boi dau ';'.
                c. Chi GIU LAI cac email co ten mien ket thuc bang ".edu.vn", GIU NGUYEN thu tu ban dau.
                d. Noi lai bang dau ';' roi gui ve (neu khong con email nao thi gui chuoi rong).""",
                () -> {
                    String[] doms = { "ptit.edu.vn", "hust.edu.vn", "vnu.edu.vn", "gmail.com", "yahoo.com", "fpt.com.vn" };
                    List<String> mails = new ArrayList<>();
                    List<String> keep = new ArrayList<>();
                    int n = Gen.i(5, 9);
                    for (int k = 0; k < n; k++) {
                        String dom = Gen.pick(doms);
                        String m = Gen.lower(Gen.i(4, 8)) + "@" + dom;
                        mails.add(m);
                        if (dom.endsWith(".edu.vn")) keep.add(m);
                    }
                    return new Task(String.join(";", mails), String.join(";", keep));
                }));

        // ================= 2209 - ObjectInputStream / ObjectOutputStream =================

        p.add(new Problem("TO01LAPT", Flavor.TCP_OBJECT,
                "Laptop: dao ten va dao so luong", """
                a. Mo Socket. Tao ObjectInputStream/ObjectOutputStream, gui "studentCode;qCode" bang writeObject.
                b. Server tra ve mot doi tuong code.TCP.Laptop (dung class Laptop.java co san trong repo).
                c. Goi laptop.reverseName() (doi cho tu dau va tu cuoi cua name) roi laptop.reverseQuantity()
                   (dao nguoc cac chu so cua quantity).
                d. Gui doi tuong da sua ve bang writeObject + flush.""",
                () -> {
                    Object lap = Reflect.build(code.TCP.Laptop.class,
                            "id", Gen.i(1, 999),
                            "code", "LP" + Gen.digits(4),
                            "name", Gen.pick("Dell", "Asus", "Acer", "HP", "Lenovo") + " "
                                    + Gen.pick("Vostro", "Vivobook", "Nitro", "Pavilion", "Thinkpad") + " "
                                    + Gen.upper(1) + Gen.digits(3),
                            "quantity", Gen.i(10, 98) * 10 + Gen.i(1, 9));
                    code.TCP.Laptop exp = (code.TCP.Laptop) Reflect.copy(lap);
                    exp.reverseName();
                    exp.reverseQuantity();
                    return new Task(lap, exp);
                }));

        p.add(new Problem("TO02CUST", Flavor.TCP_OBJECT,
                "Customer: chuan hoa userName, ngay sinh, ten", """
                a. Mo Socket. Tao ObjectInputStream/ObjectOutputStream, gui "studentCode;qCode" bang writeObject.
                b. Server tra ve mot doi tuong code.TCP.Customer (class Customer.java co san trong repo).
                c. Goi DUNG THU TU sau (thu tu quan trong vi normalizeUserName/normalizeName deu doc field name):
                      1) normalizeUserName()      2) normalizeDayOfBirth()      3) normalizeName()
                d. Gui doi tuong da sua ve bang writeObject + flush.""",
                () -> {
                    Object cus = Reflect.build(code.TCP.Customer.class,
                            "id", Gen.i(1, 999),
                            "code", "KH" + Gen.digits(4),
                            "name", Gen.fullName(),
                            "userName", "",
                            "dayOfBirth", Gen.dmyDate(1998, 2006));
                    code.TCP.Customer exp = (code.TCP.Customer) Reflect.copy(cus);
                    exp.normalizeUserName();
                    exp.normalizeDayOfBirth();
                    exp.normalizeName();
                    return new Task(cus, exp);
                }));

        // ============================ 2210 - GZIP ============================

        p.add(new Problem("TG01SORT", Flavor.TCP_GZIP,
                "Sap xep ky tu tang dan", """
                a. Mo Socket. Boc GZIPOutputStream(socket.getOutputStream(), true) - BAT BUOC syncFlush = true.
                   Gui "studentCode;qCode" + "\\n" roi flush. Sau do moi mo GZIPInputStream(socket.getInputStream()).
                   LUU Y: doc bang gin.read(byte[]) THO. Boc BufferedReader quanh GZIPInputStream se an
                   loi "Unexpected end of ZLIB input stream", vi luong syncFlush chua co trailer nen
                   available() luon tra 1 va StreamDecoder doc qua phan du lieu.
                b. Server tra ve mot dong ky tu chu va so.
                c. Sap xep TANG DAN cac ky tu theo ma (Arrays.sort tren char[]).
                d. Gui chuoi da sap xep + "\\n" roi flush.""",
                () -> {
                    String s = Gen.alnum(Gen.i(12, 24));
                    char[] c = s.toCharArray();
                    Arrays.sort(c);
                    return new Task(s, new String(c));
                }));

        p.add(new Problem("TG02B64R", Flavor.TCP_GZIP,
                "Dao chuoi va ma hoa Base64", """
                a. Mo Socket. Boc GZIPOutputStream(socket.getOutputStream(), true) - BAT BUOC syncFlush = true.
                   Gui "studentCode;qCode" + "\\n" roi flush. Sau do moi mo GZIPInputStream(socket.getInputStream()).
                   LUU Y: doc bang gin.read(byte[]) THO. Boc BufferedReader quanh GZIPInputStream se an
                   loi "Unexpected end of ZLIB input stream", vi luong syncFlush chua co trailer nen
                   available() luon tra 1 va StreamDecoder doc qua phan du lieu.
                b. Server tra ve mot dong van ban ASCII.
                c. Dao nguoc chuoi, roi ma hoa Base64 CHUOI DA DAO.
                d. Gui ve "<chuoi da dao>|<base64 cua chuoi da dao>" + "\\n" roi flush.""",
                () -> {
                    String s = Gen.alnum(Gen.i(10, 20));
                    String rev = new StringBuilder(s).reverse().toString();
                    String b64 = Base64.getEncoder().encodeToString(rev.getBytes(StandardCharsets.UTF_8));
                    return new Task(s, rev + "|" + b64);
                }));

        // ====================== 2211 - NIO frame (4 byte len) ======================

        p.add(new Problem("TN01JSON", Flavor.TCP_NIO,
                "Trich xuat JSON tu 2 frame", """
                a. Dung SocketChannel. Moi frame = 4 byte do dai (int, big-endian) + payload UTF-8.
                   Gui 1 frame chua "studentCode;qCode".
                b. Server tra ve DUNG 2 FRAME; noi lien tiep 2 frame lai se duoc mot chuoi JSON dang
                   {"event":"...","user":"...","ok":true}
                c. Trich 3 truong event, user, ok. Voi ok: true -> 1, false -> 0.
                d. Gui ve 1 frame chua "event=<event>;user=<user>;ok=<0|1>".""",
                () -> {
                    String ev = Gen.pick("login", "logout", "purchase", "signup", "refund");
                    String user = Gen.lower(Gen.i(4, 8));
                    boolean ok = Gen.bool();
                    String json = "{\"event\":\"" + ev + "\",\"user\":\"" + user + "\",\"ok\":" + ok + "}";
                    return new Task(split(json, 2),
                                    "event=" + ev + ";user=" + user + ";ok=" + (ok ? 1 : 0));
                }));

        p.add(new Problem("TN02HTTP", Flavor.TCP_NIO,
                "Trich xuat HTTP request tu 3 frame", """
                a. Dung SocketChannel. Moi frame = 4 byte do dai (int, big-endian) + payload UTF-8.
                   Gui 1 frame chua "studentCode;qCode".
                b. Server tra ve DUNG 3 FRAME; noi lien tiep lai se duoc mot HTTP request tho
                   (cac dong cach nhau boi CRLF).
                c. Lay method va path tu dong dau, lay gia tri cua header Host.
                d. Gui ve 1 frame chua "<method>;<path>;<host>".""",
                () -> {
                    String method = Gen.pick("GET", "POST", "PUT", "DELETE");
                    String path = "/" + Gen.lower(Gen.i(3, 7)) + "/" + Gen.lower(Gen.i(3, 6));
                    String host = Gen.lower(Gen.i(4, 8)) + ".vn";
                    String http = method + " " + path + " HTTP/1.1\r\n"
                            + "Host: " + host + "\r\n"
                            + "User-Agent: sandbox/" + Gen.i(1, 9) + "." + Gen.i(0, 9) + "\r\n"
                            + "Accept: */*\r\n"
                            + "Connection: close\r\n\r\n";
                    return new Task(split(http, 3), method + ";" + path + ";" + host);
                }));

        return p;
    }

    // ---------- tien ich ----------

    private static int gcd(int a, int b) {
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        return Math.abs(a);
    }

    /** Chia chuoi thanh dung k manh tai cac diem cat ngau nhien. */
    private static List<String> split(String s, int k) {
        int[] cuts = new int[k - 1];
        for (int i = 0; i < k - 1; i++) cuts[i] = Gen.i(1, s.length() - 1);
        Arrays.sort(cuts);
        List<String> out = new ArrayList<>(k);
        int prev = 0;
        for (int c : cuts) {
            out.add(s.substring(prev, c));
            prev = c;
        }
        out.add(s.substring(prev));
        return out;
    }
}
