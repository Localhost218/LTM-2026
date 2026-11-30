package judge;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 12 de RMI: 3 de cho moi service (Data, Character, Byte, Object). */
public final class BankRmi {

    private BankRmi() {}

    private static String flow(String svc, String iface, String req, String sub, String sig) {
        return "a. Registry registry = LocateRegistry.getRegistry(\"localhost\");\n"
             + "   " + iface + " service = (" + iface + ") registry.lookup(\"" + svc + "\");\n"
             + "b. Lay de: service." + req + "(studentCode, qCode)" + sig + "\n";
    }

    public static List<Problem> all() {
        List<Problem> p = new ArrayList<>();

        // ====================== RMIDataService ======================

        String dataFlow = flow("RMIDataService", "DataService", "requestData", "submitData",
                " -> Object (ep sang chuoi bang resp.toString())");
        String dataSub = "d. Nop bai: service.submitData(studentCode, qCode, ketQua);\n";

        p.add(new Problem("RD01PRIM", Flavor.RMI_DATA,
                "Cac so nguyen to khong vuot qua N", dataFlow + """
                c. Du lieu nhan ve la mot so nguyen N. Liet ke TAT CA so nguyen to <= N,
                   TANG DAN, dua vao List<Integer>.
                """ + dataSub + "   (ketQua la List<Integer>, vi du [2, 3, 5, 7])",
                () -> {
                    int n = Gen.i(20, 300);
                    List<Integer> primes = new ArrayList<>();
                    for (int v = 2; v <= n; v++) if (isPrime(v)) primes.add(v);
                    return new Task(String.valueOf(n), primes);
                }));

        p.add(new Problem("RD02KTHL", Flavor.RMI_DATA,
                "Phan tu lon thu K", dataFlow + """
                c. Du lieu nhan ve co dang "K;a,b,c,..." (cac so doi mot khac nhau).
                   Tim phan tu LON THU K (K = 1 la lon nhat).
                """ + dataSub + "   (ketQua la Integer)",
                () -> {
                    int n = Gen.i(8, 16);
                    int[] a = Gen.distinctInts(n, -500, 500);
                    int k = Gen.i(1, n);
                    int[] s = a.clone();
                    Arrays.sort(s);
                    return new Task(k + ";" + Gen.join(a, ","), s[n - k]);
                }));

        p.add(new Problem("RD03PFAC", Flavor.RMI_DATA,
                "Phan tich ra thua so nguyen to", dataFlow + """
                c. Du lieu nhan ve la mot so nguyen N >= 2. Phan tich N thanh tich cac thua so
                   nguyen to, liet ke TANG DAN va LAP LAI theo so boi.
                   Vi du N = 60 -> [2, 2, 3, 5]
                """ + dataSub + "   (ketQua la List<Integer>)",
                () -> {
                    int n = Gen.i(2, 100000);
                    List<Integer> fs = new ArrayList<>();
                    int x = n;
                    for (int d = 2; (long) d * d <= x; d++) {
                        while (x % d == 0) {
                            fs.add(d);
                            x /= d;
                        }
                    }
                    if (x > 1) fs.add(x);
                    return new Task(String.valueOf(n), fs);
                }));

        // ==================== RMICharacterService ====================

        String charFlow = flow("RMICharacterService", "CharacterService", "requestCharacter", "submitCharacter",
                " -> String");
        String charSub = "d. Nop bai: service.submitCharacter(studentCode, qCode, ketQua);  // ketQua la String\n";

        p.add(new Problem("RC01FREQ", Flavor.RMI_CHAR,
                "Tan so ky tu dang JSON", charFlow + """
                c. Dem so lan xuat hien cua TUNG ky tu (ke ca dau cach) va in ra dang JSON,
                   thu tu theo LAN DAU xuat hien:
                     {"H": 1, "e": 2, "l": 2}
                   Luu y: sau dau hai cham co MOT dau cach, giua cac cap la ", ".
                """ + charSub,
                () -> {
                    String s = Gen.words(Gen.i(2, 4), " ");
                    Map<Character, Integer> cnt = new LinkedHashMap<>();
                    for (char c : s.toCharArray()) cnt.merge(c, 1, Integer::sum);
                    List<String> items = new ArrayList<>();
                    for (Map.Entry<Character, Integer> e : cnt.entrySet()) {
                        items.add("\"" + e.getKey() + "\": " + e.getValue());
                    }
                    return new Task(s, "{" + String.join(", ", items) + "}");
                }));

        p.add(new Problem("RC02CAES", Flavor.RMI_CHAR,
                "Giai ma Caesar", charFlow + """
                c. Chuoi nhan ve co dang "K;<ban ma>". Giai ma Caesar: DICH LUI K vi tri.
                   Chi dich chu cai, GIU NGUYEN kieu chu (hoa/thuong) va moi ky tu khac.
                """ + charSub,
                () -> {
                    int k = Gen.i(1, 25);
                    StringBuilder plain = new StringBuilder();
                    int words = Gen.i(2, 4);
                    for (int i = 0; i < words; i++) {
                        if (i > 0) plain.append(' ');
                        String w = Gen.word();
                        plain.append(Gen.bool() ? Character.toUpperCase(w.charAt(0)) + w.substring(1) : w);
                    }
                    String text = plain.toString();
                    return new Task(k + ";" + caesar(text, k), text);
                }));

        p.add(new Problem("RC03ROMA", Flavor.RMI_CHAR,
                "Thap phan sang so La Ma", charFlow + """
                c. Chuoi nhan ve la mot so nguyen trong [1, 3999]. Doi sang so La Ma (chu in hoa).
                   Vi du 1994 -> MCMXCIV
                """ + charSub,
                () -> {
                    int n = Gen.i(1, 3999);
                    return new Task(String.valueOf(n), roman(n));
                }));

        // ====================== RMIByteService ======================

        String byteFlow = flow("RMIByteService", "ByteService", "requestData", "submitData", " -> byte[]");
        String byteSub = "d. Nop bai: service.submitData(studentCode, qCode, ketQua);  // ketQua la byte[]\n";

        p.add(new Problem("RB01HEXS", Flavor.RMI_BYTE,
                "byte[] sang chuoi hex", byteFlow + """
                c. Doi TUNG byte thanh 2 ky tu hex CHU THUONG (String.format("%02x", b & 0xFF)),
                   noi lien nhau thanh mot chuoi.
                d. Doi chuoi do sang byte[] (US_ASCII) roi nop.
                """ + byteSub,
                () -> {
                    byte[] data = Gen.bytes(Gen.i(8, 24));
                    StringBuilder sb = new StringBuilder();
                    for (byte b : data) sb.append(String.format("%02x", b & 0xFF));
                    return new Task(data, sb.toString().getBytes(StandardCharsets.US_ASCII));
                }));

        p.add(new Problem("RB02XORK", Flavor.RMI_BYTE,
                "XOR voi khoa nam o byte dau", byteFlow + """
                c. BYTE DAU TIEN cua mang la KHOA. Phan con lai la du lieu.
                   Ket qua = tung byte du lieu XOR voi khoa (mang ket qua ngan hon mang goc 1 byte).
                """ + byteSub,
                () -> {
                    byte[] raw = Gen.bytes(Gen.i(9, 25));
                    byte key = raw[0];
                    byte[] exp = new byte[raw.length - 1];
                    for (int i = 1; i < raw.length; i++) exp[i - 1] = (byte) (raw[i] ^ key);
                    return new Task(raw, exp);
                }));

        p.add(new Problem("RB03RLEN", Flavor.RMI_BYTE,
                "Ma hoa Run-Length", byteFlow + """
                c. Mang byte la cac chu cai ASCII. Nen theo Run-Length: moi doan cac ky tu GIONG NHAU
                   LIEN TIEP thanh "<ky tu><so lan>" (so lan in ca khi bang 1).
                   Vi du "aaabbc" -> "a3b2c1"
                d. Doi chuoi ket qua sang byte[] (US_ASCII) roi nop.
                """ + byteSub,
                () -> {
                    StringBuilder src = new StringBuilder();
                    int runs = Gen.i(5, 10);
                    for (int i = 0; i < runs; i++) {
                        char c = (char) ('a' + Gen.i(0, 4));
                        src.append(String.valueOf(c).repeat(Gen.i(1, 4)));
                    }
                    String s = src.toString();
                    StringBuilder out = new StringBuilder();
                    for (int i = 0; i < s.length(); ) {
                        int jj = i;
                        while (jj < s.length() && s.charAt(jj) == s.charAt(i)) jj++;
                        out.append(s.charAt(i)).append(jj - i);
                        i = jj;
                    }
                    return new Task(s.getBytes(StandardCharsets.US_ASCII),
                                    out.toString().getBytes(StandardCharsets.US_ASCII));
                }));

        // ===================== RMIObjectService =====================

        String objFlow = flow("RMIObjectService", "ObjectService", "requestObject", "submitObject",
                " -> Serializable (ep sang class tuong ung)");
        String objSub = "d. Nop bai: service.submitObject(studentCode, qCode, obj);\n";

        p.add(new Problem("RO01SCOD", Flavor.RMI_OBJECT,
                "Student: chuan hoa ten va sinh ma", objFlow + """
                c. Object la RMI.Student (class co san trong repo). Xu ly:
                     1) name: moi tu viet hoa chu dau, cac chu con lai ve chu thuong, noi bang MOT dau cach
                     2) code = "B" + 2 CHU SO CUOI cua enrollmentYear + TEN (tu cuoi, IN HOA)
                              + "_" + chu dau cua cac tu con lai (IN HOA)
                        Vi du "Nguyen Van Tuan", 2022 -> "B22TUAN_NV"
                """ + objSub,
                () -> {
                    String messy = Gen.messyName();
                    int year = Gen.i(2019, 2026);
                    Object st = Reflect.build(RMI.Student.class,
                            "id", "SV" + Gen.digits(4), "name", messy, "enrollmentYear", year, "code", null);
                    String[] w = messy.trim().split("\\s+");
                    StringBuilder nm = new StringBuilder();
                    for (int i = 0; i < w.length; i++) {
                        if (i > 0) nm.append(' ');
                        nm.append(Character.toUpperCase(w[i].charAt(0))).append(w[i].substring(1).toLowerCase());
                    }
                    String ys = String.valueOf(year);
                    StringBuilder ini = new StringBuilder();
                    for (int i = 0; i < w.length - 1; i++) ini.append(Character.toUpperCase(w[i].charAt(0)));
                    Object exp = Reflect.copy(st);
                    Reflect.set(exp, "name", nm.toString());
                    Reflect.set(exp, "code",
                            "B" + ys.substring(ys.length() - 2) + w[w.length - 1].toUpperCase() + "_" + ini);
                    return new Task(st, exp);
                }));

        p.add(new Problem("RO02BCOD", Flavor.RMI_OBJECT,
                "Book: sinh ma sach", objFlow + """
                c. Object la RMI.Book (class co san trong repo). Sinh code theo quy tac:
                     code = <chu dau cua moi tu trong title, IN HOA> + "-" + yearPublished + "-" + pageCount
                   Vi du title "lap trinh mang", 2024, 312 -> "LTM-2024-312"
                   Cac field khac giu nguyen.
                """ + objSub,
                () -> {
                    String title = Gen.words(Gen.i(2, 4), " ");
                    int year = Gen.i(1990, 2026);
                    int pages = Gen.i(80, 950);
                    Object bk = Reflect.build(RMI.Book.class,
                            "id", "B" + Gen.digits(4), "title", title, "author", Gen.fullName(),
                            "yearPublished", year, "pageCount", pages, "code", null);
                    StringBuilder ini = new StringBuilder();
                    for (String w : title.split("\\s+")) ini.append(Character.toUpperCase(w.charAt(0)));
                    Object exp = Reflect.copy(bk);
                    Reflect.set(exp, "code", ini + "-" + year + "-" + pages);
                    return new Task(bk, exp);
                }));

        p.add(new Problem("RO03ESAL", Flavor.RMI_OBJECT,
                "Employee: tinh luong cuoi theo kinh nghiem", objFlow + """
                c. Object la RMI.Employee (class co san trong repo). Tinh:
                     heSo = 1 + 0.05 * experienceYears, nhung KHONG VUOT QUA 2.0
                     finalSalary = baseSalary * heSo, lam tron 2 chu so thap phan
                                   (Math.round(x * 100) / 100.0)
                   Cac field khac giu nguyen.
                """ + objSub,
                () -> {
                    double base = Gen.d(6_000_000, 45_000_000, 2);
                    int exp0 = Gen.i(0, 30);
                    Object em = Reflect.build(RMI.Employee.class,
                            "id", "NV" + Gen.digits(4), "name", Gen.fullName(),
                            "baseSalary", base, "experienceYears", exp0, "finalSalary", 0d);
                    double k = Math.min(2.0, 1 + 0.05 * exp0);
                    Object exp = Reflect.copy(em);
                    Reflect.set(exp, "finalSalary", Math.round(base * k * 100) / 100.0);
                    return new Task(em, exp);
                }));

        return p;
    }

    // ---------- tien ich ----------

    private static boolean isPrime(int n) {
        if (n < 2) return false;
        for (int i = 2; (long) i * i <= n; i++) if (n % i == 0) return false;
        return true;
    }

    private static String caesar(String s, int k) {
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            if (c >= 'a' && c <= 'z')      sb.append((char) ('a' + (c - 'a' + k) % 26));
            else if (c >= 'A' && c <= 'Z') sb.append((char) ('A' + (c - 'A' + k) % 26));
            else                           sb.append(c);
        }
        return sb.toString();
    }

    private static final int[] RV = { 1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1 };
    private static final String[] RS = { "M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I" };

    private static String roman(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < RV.length; i++) {
            while (n >= RV[i]) {
                sb.append(RS[i]);
                n -= RV[i];
            }
        }
        return sb.toString();
    }
}
