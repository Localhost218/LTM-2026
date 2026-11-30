package judge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 12 de UDP: 4 de cho moi dang (du lieu so @2207, chuoi @2208, object @2209). */
public final class BankUdp {

    private BankUdp() {}

    /** Doan mo dau giong nhau cho moi de UDP dang text. */
    private static final String TEXT_FLOW = """
            a. Tao DatagramSocket, gui goi ";studentCode;qCode" toi server.
            b. Nhan goi tra ve co dang "requestId;data" - tach o dau ';' DAU TIEN
               (requestId dai dung 8 ky tu).""";

    private static final String TEXT_SEND = """
            d. Gui ve goi "requestId;<ket qua>" - PHAI kem lai requestId vua nhan, neu khong
               sandbox khong biet dang cham bo du lieu nao.""";

    public static List<Problem> all() {
        List<Problem> p = new ArrayList<>();

        // ======================= 2207 - du lieu so =======================

        p.add(new Problem("UD01DGSM", Flavor.UDP_DATATYPE,
                "Tong cac chu so", TEXT_FLOW + """

                c. data la mot so nguyen rat lon (chuoi chu so). Tinh TONG cac chu so cua no.
                """ + TEXT_SEND,
                () -> {
                    String num = Gen.digits(Gen.i(20, 40));
                    int sum = 0;
                    for (char c : num.toCharArray()) sum += c - '0';
                    return new Task(num, String.valueOf(sum));
                }));

        p.add(new Problem("UD02MEDI", Flavor.UDP_DATATYPE,
                "Trung vi cua day so", TEXT_FLOW + """

                c. data la cac so nguyen cach nhau boi ','. Tinh TRUNG VI:
                     - so luong LE  -> in so o giua duoi dang so nguyen, vi du 42
                     - so luong CHAN -> trung binh 2 so giua, in voi DUNG 2 chu so thap phan
                       (String.format(Locale.US, "%.2f", x)), vi du 41.50
                """ + TEXT_SEND,
                () -> {
                    int n = Gen.i(7, 16);
                    int[] a = Gen.ints(n, -200, 200);
                    int[] s = a.clone();
                    Arrays.sort(s);
                    String ans = (n % 2 == 1)
                            ? String.valueOf(s[n / 2])
                            : String.format(Locale.US, "%.2f", (s[n / 2 - 1] + s[n / 2]) / 2.0);
                    return new Task(Gen.join(a, ","), ans);
                }));

        p.add(new Problem("UD03WCHK", Flavor.UDP_DATATYPE,
                "Weighted checksum", TEXT_FLOW + """

                c. data la cac so nguyen cach nhau boi ','. Tinh
                     checksum = ( sum( (i+1) * a[i] ) ) mod 100000, voi i tinh tu 0.
                   Dung bien long khi cong de khong tran so.
                """ + TEXT_SEND,
                () -> {
                    int n = Gen.i(8, 20);
                    int[] a = Gen.ints(n, 1, 9999);
                    long sum = 0;
                    for (int i = 0; i < n; i++) sum += (long) (i + 1) * a[i];
                    return new Task(Gen.join(a, ","), String.valueOf(sum % 100000));
                }));

        p.add(new Problem("UD04MIS1", Flavor.UDP_DATATYPE,
                "Gia tri con thieu", TEXT_FLOW + """

                c. data la cac so nguyen cach nhau boi ','. Day la mot hoan vi cua 1..N nhung
                   BI THIEU DUNG MOT SO (nen chi con N-1 phan tu). Tim so bi thieu do.
                """ + TEXT_SEND,
                () -> {
                    int n = Gen.i(12, 30);
                    int missing = Gen.i(1, n);
                    List<Integer> xs = new ArrayList<>();
                    for (int v = 1; v <= n; v++) if (v != missing) xs.add(v);
                    return new Task(Gen.join(Gen.shuffled(xs), ","), String.valueOf(missing));
                }));

        // ========================= 2208 - chuoi =========================

        p.add(new Problem("US01CFRQ", Flavor.UDP_STRING,
                "So lan xuat hien cua tung ky tu", TEXT_FLOW + """

                c. Voi moi ky tu trong data, in ra "<so lan><ky tu>" theo thu tu LAN DAU xuat hien,
                   noi lien nhau khong dau phan cach. Dem CA dau cach.
                   Vi du "abca" -> "2a1b1c"
                """ + TEXT_SEND,
                () -> {
                    String s = Gen.from("abcde", Gen.i(10, 20));
                    Map<Character, Integer> cnt = new LinkedHashMap<>();
                    for (char c : s.toCharArray()) cnt.merge(c, 1, Integer::sum);
                    StringBuilder sb = new StringBuilder();
                    for (Map.Entry<Character, Integer> e : cnt.entrySet()) {
                        sb.append(e.getValue()).append(e.getKey());
                    }
                    return new Task(s, sb.toString());
                }));

        p.add(new Problem("US02SLUG", Flavor.UDP_STRING,
                "Chuan hoa thanh slug URL", TEXT_FLOW + """

                c. Chuyen data thanh slug:
                     1) ve chu thuong
                     2) moi ky tu KHONG phai [a-z0-9] thanh dau '-'
                     3) gop nhieu dau '-' lien tiep thanh mot
                     4) bo dau '-' o dau va cuoi chuoi
                   Vi du "  Lap Trinh  Mang!! 2026 " -> "lap-trinh-mang-2026"
                """ + TEXT_SEND,
                () -> {
                    StringBuilder src = new StringBuilder();
                    int n = Gen.i(3, 5);
                    for (int k = 0; k < n; k++) {
                        if (k > 0) src.append(Gen.pick("  ", " - ", "!! ", ", ", " / "));
                        src.append(Gen.bool() ? Gen.word().toUpperCase() : Gen.word());
                    }
                    src.append(" ").append(Gen.i(1000, 9999));
                    String raw = src.toString();
                    String slug = raw.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
                    return new Task(raw, slug);
                }));

        p.add(new Problem("US03MASK", Flavor.UDP_STRING,
                "Khong che thong tin nhay cam", TEXT_FLOW + """

                c. data gom nhieu email cach nhau boi ','. Voi moi email, KHONG CHE phan truoc dau '@':
                   giu ky tu DAU va ky tu CUOI, cac ky tu giua thay bang '*'. Giu nguyen phan sau '@'.
                   Neu phan truoc '@' chi dai 1-2 ky tu thi giu nguyen.
                   Vi du "nguyenvan@ptit.edu.vn" -> "n*******n@ptit.edu.vn"
                d. Noi lai bang ',' roi gui ve goi "requestId;<ket qua>".""",
                () -> {
                    int n = Gen.i(3, 6);
                    List<String> src = new ArrayList<>();
                    List<String> out = new ArrayList<>();
                    for (int k = 0; k < n; k++) {
                        String local = Gen.lower(Gen.i(1, 12));
                        String dom = Gen.pick("ptit.edu.vn", "gmail.com", "hust.edu.vn", "outlook.com");
                        src.add(local + "@" + dom);
                        String masked = local.length() <= 2
                                ? local
                                : local.charAt(0) + "*".repeat(local.length() - 2) + local.charAt(local.length() - 1);
                        out.add(masked + "@" + dom);
                    }
                    return new Task(String.join(",", src), String.join(",", out));
                }));

        p.add(new Problem("US04BIN2", Flavor.UDP_STRING,
                "Tong hai so nhi phan", TEXT_FLOW + """

                c. data co dang "<nhi phan 1>,<nhi phan 2>". Tinh TONG hai so do va in ket qua
                   duoi dang NHI PHAN, khong co so 0 vo nghia o dau (rieng ket qua 0 thi in "0").
                """ + TEXT_SEND,
                () -> {
                    long a = Gen.l(0, 1L << 28), b = Gen.l(0, 1L << 28);
                    String data = Long.toBinaryString(a) + "," + Long.toBinaryString(b);
                    return new Task(data, Long.toBinaryString(a + b));
                }));

        // ====================== 2209 - object serialize ======================

        String objFlow = """
                a. Tao DatagramSocket, gui goi ";studentCode;qCode" toi server.
                b. Goi tra ve: 8 BYTE DAU la requestId, phan con lai la object da serialize
                   (ByteArrayInputStream + ObjectInputStream tu byte thu 8).""";
        String objSend = """
                d. Serialize object da sua (ByteArrayOutputStream + ObjectOutputStream), roi gui goi
                   gom 8 byte requestId + mang byte cua object.""";

        p.add(new Problem("UO01STUD", Flavor.UDP_OBJECT,
                "Student: chuan hoa ten va sinh email", objFlow + """

                c. Object la code.UDP.Student (class co san trong repo). Xu ly:
                     1) name: trim, ve chu thuong, tach theo khoang trang, viet hoa chu dau moi tu,
                        noi lai bang MOT dau cach
                     2) email = <ten cuoi, chu thuong> + <chu dau cua cac tu con lai, chu thuong> + "@ptit.edu.vn"
                        Vi du "Nguyen Van Tuan" -> "tuannv@ptit.edu.vn"
                """ + objSend,
                () -> {
                    String messy = Gen.messyName();
                    Object st = Reflect.build(code.UDP.Student.class,
                            "id", String.valueOf(Gen.i(1, 999)),
                            "code", Gen.studentId(),
                            "name", messy,
                            "email", null);
                    String[] a = messy.trim().toLowerCase().split("\\s+");
                    StringBuilder nm = new StringBuilder();
                    for (String w : a) {
                        if (nm.length() > 0) nm.append(' ');
                        nm.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
                    }
                    StringBuilder em = new StringBuilder(a[a.length - 1]);
                    for (int i = 0; i < a.length - 1; i++) em.append(a[i].charAt(0));
                    Object exp = Reflect.copy(st);
                    Reflect.set(exp, "name", nm.toString());
                    Reflect.set(exp, "email", em + "@ptit.edu.vn");
                    return new Task(st, exp);
                }));

        p.add(new Problem("UO02EMPL", Flavor.UDP_OBJECT,
                "Employee: tang luong theo tham nien", objFlow + """

                c. Object la code.UDP.Employee (class co san trong repo). Can cu NAM trong hireDate
                   (dang yyyy-MM-dd) de tang luong:
                     - nam <= 2020        -> salary = salary * 1.15
                     - nam 2021 hoac 2022 -> salary = salary * 1.10
                     - nam >= 2023        -> salary = salary * 1.05
                   Lam tron salary den 2 chu so thap phan: Math.round(x * 100) / 100.0
                """ + objSend,
                () -> {
                    double sal = Gen.d(5_000_000, 40_000_000, 2);
                    String hire = Gen.isoDate(2016, 2026);
                    int year = Integer.parseInt(hire.substring(0, 4));
                    double factor = year <= 2020 ? 1.15 : (year <= 2022 ? 1.10 : 1.05);
                    Object emp = Reflect.build(code.UDP.Employee.class,
                            "id", "NV" + Gen.digits(4),
                            "name", Gen.fullName(),
                            "salary", sal,
                            "hireDate", hire);
                    Object exp = Reflect.copy(emp);
                    Reflect.set(exp, "salary", Math.round(sal * factor * 100) / 100.0);
                    return new Task(emp, exp);
                }));

        p.add(new Problem("UO03PROD", Flavor.UDP_OBJECT,
                "Product: dao ma va nhan doi so luong", objFlow + """

                c. Object la code.UDP.Product (class co san trong repo). Xu ly:
                     1) code: dao nguoc chuoi
                     2) quantity: nhan doi
                     3) name: ve CHU IN HOA toan bo
                """ + objSend,
                () -> {
                    String code = "SP" + Gen.digits(4);
                    String name = Gen.pick("Ban phim", "Chuot khong day", "Man hinh", "Tai nghe", "O cung")
                            + " " + Gen.upper(2) + Gen.digits(2);
                    int qty = Gen.i(5, 500);
                    Object pr = Reflect.build(code.UDP.Product.class,
                            "id", String.valueOf(Gen.i(1, 999)),
                            "code", code, "name", name, "quantity", qty);
                    Object exp = Reflect.copy(pr);
                    Reflect.set(exp, "code", new StringBuilder(code).reverse().toString());
                    Reflect.set(exp, "quantity", qty * 2);
                    Reflect.set(exp, "name", name.toUpperCase());
                    return new Task(pr, exp);
                }));

        p.add(new Problem("UO04PRIC", Flavor.UDP_OBJECT,
                "PricedProduct: tinh gia cuoi", objFlow + """

                c. Object la code.UDP.PricedProduct (class co san trong repo). Tinh:
                     finalPrice = basePrice * (1 + taxRate) * (1 - discountRate)
                   Lam tron den 2 chu so thap phan: Math.round(x * 100) / 100.0
                   Cac field khac giu nguyen.
                """ + objSend,
                () -> {
                    double base = Gen.d(100_000, 50_000_000, 2);
                    double tax = Gen.d(0.05, 0.12, 2);
                    double disc = Gen.d(0.0, 0.35, 2);
                    Object pp = Reflect.build(code.UDP.PricedProduct.class,
                            "id", "PP" + Gen.digits(4),
                            "name", Gen.pick("Laptop", "Tablet", "Dien thoai", "Loa", "Webcam") + " " + Gen.upper(3),
                            "basePrice", base, "taxRate", tax, "discountRate", disc, "finalPrice", 0d);
                    Object exp = Reflect.copy(pp);
                    Reflect.set(exp, "finalPrice", Math.round(base * (1 + tax) * (1 - disc) * 100) / 100.0);
                    return new Task(pp, exp);
                }));

        return p;
    }
}
