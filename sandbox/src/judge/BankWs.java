package judge;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 12 de SOAP: 4 de cho moi service (SoapDataService, SoapCharacterService, SoapObjectService). */
public final class BankWs {

    private BankWs() {}

    private static final LocalDate MOC = LocalDate.of(2026, 1, 1);

    private static String flow(String svcClass, String portClass, String portGetter, String req, String sub) {
        return "a. " + svcClass + " service = new " + svcClass + "();\n"
             + "   " + portClass + " port = service." + portGetter + "();\n"
             + "b. Lay de: port." + req + "(studentCode, qCode)\n"
             + "d. Nop bai: port." + sub + "(studentCode, qCode, ketQua)\n"
             + "   (WSDL: http://localhost:8080/<Service>?wsdl - chay wsimport hoac IntelliJ\n"
             + "    \"Generate Java code from WSDL\" de co san cac class tren)\n";
    }

    public static List<Problem> all() {
        List<Problem> p = new ArrayList<>();

        // ==================== SoapDataService ====================

        String dStr = flow("DataService", "SoapDataService", "getSoapDataServicePort", "getData", "submitDataString");
        String dArr = flow("DataService", "SoapDataService", "getSoapDataServicePort", "getData", "submitDataIntArray");

        p.add(new Problem("WD01SUMI", Flavor.WS_DATA,
                "Tong danh sach so nguyen", dStr + """
                c. getData tra ve List<Integer>. Tinh TONG va nop duoi dang String.
                """,
                () -> {
                    int[] a = Gen.ints(Gen.i(6, 15), -500, 500);
                    long sum = 0;
                    for (int v : a) sum += v;
                    return new Task(Gen.list(a), String.valueOf(sum));
                },
                "getData", "submitDataString"));

        p.add(new Problem("WD02MAXN", Flavor.WS_DATA,
                "So lon nhat ghep tu cac so", dStr + """
                c. getData tra ve List<Integer> (tat ca deu duong). Ghep TAT CA cac so lai thanh
                   mot chuoi so sao cho gia tri LON NHAT, nop chuoi do.
                   Goi y: sap xep 2 chuoi s1, s2 theo so sanh (s2+s1) voi (s1+s2).
                   Vi du [3, 30, 34, 5, 9] -> "9534330"
                """,
                () -> {
                    int n = Gen.i(5, 10);
                    int[] a = Gen.ints(n, 1, 999);
                    List<String> ss = new ArrayList<>();
                    for (int v : a) ss.add(String.valueOf(v));
                    ss.sort((x, y) -> (y + x).compareTo(x + y));
                    return new Task(Gen.list(a), String.join("", ss));
                },
                "getData", "submitDataString"));

        p.add(new Problem("WD03ODEV", Flavor.WS_DATA,
                "Chan tang dan roi le giam dan", dArr + """
                c. getData tra ve List<Integer>. Tao danh sach moi gom:
                     - TRUOC: tat ca so CHAN, sap xep TANG DAN
                     - SAU : tat ca so LE, sap xep GIAM DAN
                   Nop bang submitDataIntArray (List<Integer>).
                """,
                () -> {
                    int[] a = Gen.ints(Gen.i(8, 16), -200, 200);
                    List<Integer> even = new ArrayList<>(), odd = new ArrayList<>();
                    for (int v : a) {
                        if (Math.abs(v % 2) == 0) even.add(v);
                        else odd.add(v);
                    }
                    even.sort(Comparator.naturalOrder());
                    odd.sort(Comparator.reverseOrder());
                    List<Integer> exp = new ArrayList<>(even);
                    exp.addAll(odd);
                    return new Task(Gen.list(a), exp);
                },
                "getData", "submitDataIntArray"));

        p.add(new Problem("WD04RDUP", Flavor.WS_DATA,
                "Loai bo gia tri trung lap", dArr + """
                c. getData tra ve List<Integer> co phan tu trung lap. Loai bo cac lan xuat hien SAU,
                   GIU NGUYEN thu tu lan dau xuat hien.
                   Vi du [4, 7, 4, 2, 7, 9] -> [4, 7, 2, 9]
                   Nop bang submitDataIntArray (List<Integer>).
                """,
                () -> {
                    int[] a = Gen.ints(Gen.i(10, 20), 1, 12);
                    Set<Integer> seen = new LinkedHashSet<>();
                    for (int v : a) seen.add(v);
                    return new Task(Gen.list(a), new ArrayList<>(seen));
                },
                "getData", "submitDataIntArray"));

        // ================== SoapCharacterService ==================

        String cStr = flow("CharacterService", "SoapCharacterService", "getSoapCharacterServicePort",
                "requestString", "submitString");
        String cArr = flow("CharacterService", "SoapCharacterService", "getSoapCharacterServicePort",
                "requestStringArray", "submitCharacterStringArray");
        String cChr = flow("CharacterService", "SoapCharacterService", "getSoapCharacterServicePort",
                "requestCharacter", "submitCharacterString");

        p.add(new Problem("WC01REVS", Flavor.WS_CHAR,
                "Dao nguoc chuoi", cStr + """
                c. requestString tra ve mot chuoi. Dao nguoc chuoi do roi nop bang submitString.
                """,
                () -> {
                    String s = Gen.words(Gen.i(2, 5), " ");
                    return new Task(s, new StringBuilder(s).reverse().toString());
                },
                "requestString", "submitString"));

        p.add(new Problem("WC02VOWG", Flavor.WS_CHAR,
                "Phan nhom tu theo so nguyen am", cArr + """
                c. requestStringArray tra ve List<String> cac tu chu thuong. Phan nhom theo SO NGUYEN AM
                   (a, e, i, o, u) trong tu:
                     - nhom co so nguyen am IT hon dung TRUOC
                     - trong cung mot nhom, sap xep theo THU TU TU DIEN
                   Ket qua la danh sach PHANG cac tu (KHONG gop thanh chuoi).
                   Nop bang submitCharacterStringArray.
                """,
                () -> {
                    int n = Gen.i(6, 12);
                    List<String> src = new ArrayList<>();
                    for (int k = 0; k < n; k++) src.add(Gen.word());
                    List<String> exp = new ArrayList<>(src);
                    exp.sort(Comparator.<String>comparingInt(BankWs::vowels).thenComparing(Comparator.naturalOrder()));
                    return new Task(src, exp);
                },
                "requestStringArray", "submitCharacterStringArray"));

        p.add(new Problem("WC03LONS", Flavor.WS_CHAR,
                "Tu dai nhat va tu ngan nhat", cArr + """
                c. requestStringArray tra ve List<String> cac tu. Tra ve danh sach DUNG 2 phan tu:
                     [ tu DAI nhat, tu NGAN nhat ]
                   Neu co nhieu tu cung do dai thi lay tu XUAT HIEN TRUOC.
                   Nop bang submitCharacterStringArray.
                """,
                () -> {
                    int n = Gen.i(5, 10);
                    List<String> src = new ArrayList<>();
                    for (int k = 0; k < n; k++) src.add(Gen.lower(Gen.i(3, 12)));
                    String lo = src.get(0), sh = src.get(0);
                    for (String w : src) {
                        if (w.length() > lo.length()) lo = w;
                        if (w.length() < sh.length()) sh = w;
                    }
                    return new Task(src, List.of(lo, sh));
                },
                "requestStringArray", "submitCharacterStringArray"));

        p.add(new Problem("WC04CASE", Flavor.WS_CHAR,
                "Dao kieu chu va che chu so", cChr + """
                c. requestCharacter tra ve mot chuoi. Bien doi:
                     - chu HOA  -> chu thuong
                     - chu thuong -> chu HOA
                     - chu so   -> dau '#'
                     - ky tu khac giu nguyen
                   Nop bang submitCharacterString.
                """,
                () -> {
                    String s = Gen.from("abcXYZ019 -_", Gen.i(12, 24));
                    StringBuilder sb = new StringBuilder(s.length());
                    for (char c : s.toCharArray()) {
                        if (Character.isUpperCase(c))      sb.append(Character.toLowerCase(c));
                        else if (Character.isLowerCase(c)) sb.append(Character.toUpperCase(c));
                        else if (Character.isDigit(c))     sb.append('#');
                        else                               sb.append(c);
                    }
                    return new Task(s, sb.toString());
                },
                "requestCharacter", "submitCharacterString"));

        // =================== SoapObjectService ===================

        p.add(new Problem("WO01EMPS", Flavor.WS_OBJECT,
                "EmployeeY: sap xep tham nien va tinh so ngay lam viec",
                flow("ObjectService", "SoapObjectService", "getSoapObjectServicePort",
                        "requestListEmployeeY", "submitListEmployeeY") + """
                c. Voi moi EmployeeY: setWorkingDays( ChronoUnit.DAYS.between(startDate, 2026-01-01) ).
                   Sau do SAP XEP danh sach theo THAM NIEN GIAM DAN, tuc startDate SOM NHAT dung DAU.
                   Nop bang submitListEmployeeY.
                """,
                () -> {
                    int n = Gen.i(4, 7);
                    List<Map<String, Object>> src = new ArrayList<>();
                    Set<String> used = new LinkedHashSet<>();
                    for (int k = 0; k < n; k++) {
                        String d;
                        do {
                            d = Gen.isoDate(2012, 2025);
                        } while (!used.add(d));
                        src.add(SoapSandbox.bean("EmployeeY",
                                "id", "NV" + Gen.digits(4),
                                "name", Gen.fullName(),
                                "startDate", d,
                                "workingDays", 0));
                    }
                    List<Map<String, Object>> exp = new ArrayList<>();
                    for (Map<String, Object> e : src) {
                        exp.add(SoapSandbox.bean("EmployeeY",
                                "id", e.get("id"), "name", e.get("name"), "startDate", e.get("startDate"),
                                "workingDays", (int) ChronoUnit.DAYS.between(
                                        LocalDate.parse((String) e.get("startDate")), MOC)));
                    }
                    exp.sort(Comparator.comparing(m -> (String) m.get("startDate")));
                    return new Task(src, exp);
                },
                "requestListEmployeeY", "submitListEmployeeY"));

        p.add(new Problem("WO02CUSY", Flavor.WS_OBJECT,
                "CustomerY: gan hang khach theo chi tieu",
                flow("ObjectService", "SoapObjectService", "getSoapObjectServicePort",
                        "requestListCustomerY", "submitListCustomerY") + """
                c. Voi moi CustomerY, dat status theo totalSpent:
                     >= 50000000           -> "VIP"
                     >= 20000000           -> "GOLD"
                     >=  5000000           -> "SILVER"
                     con lai               -> "NORMAL"
                   GIU NGUYEN thu tu danh sach va cac field khac. Nop bang submitListCustomerY.
                """,
                () -> {
                    int n = Gen.i(4, 7);
                    List<Map<String, Object>> src = new ArrayList<>();
                    List<Map<String, Object>> exp = new ArrayList<>();
                    for (int k = 0; k < n; k++) {
                        double spent = Gen.d(100_000, 80_000_000, 2);
                        Object[] base = {
                                "customerId", "KH" + Gen.digits(4),
                                "name", Gen.fullName(),
                                "totalSpent", spent,
                                "purchaseCount", Gen.i(1, 60),
                                "lastTransactionDate", Gen.isoDate(2024, 2026)
                        };
                        Map<String, Object> a = SoapSandbox.bean("CustomerY", concat(base, "status", ""));
                        String st = spent >= 50_000_000 ? "VIP"
                                  : spent >= 20_000_000 ? "GOLD"
                                  : spent >=  5_000_000 ? "SILVER" : "NORMAL";
                        Map<String, Object> b = SoapSandbox.bean("CustomerY", concat(base, "status", st));
                        src.add(a);
                        exp.add(b);
                    }
                    return new Task(src, exp);
                },
                "requestListCustomerY", "submitListCustomerY"));

        p.add(new Problem("WO03ORDY", Flavor.WS_OBJECT,
                "OrderY: tinh giam gia roi sap xep",
                flow("ObjectService", "SoapObjectService", "getSoapObjectServicePort",
                        "requestListOrderY", "submitListOrderY") + """
                c. Voi moi OrderY, dat discount theo amount:
                     >= 10000000 -> 0.15      >= 5000000 -> 0.1
                     >=  1000000 -> 0.05      con lai    -> 0.0
                   Sau do SAP XEP danh sach theo amount GIAM DAN. Nop bang submitListOrderY.
                """,
                () -> {
                    int n = Gen.i(4, 7);
                    List<Map<String, Object>> src = new ArrayList<>();
                    List<Map<String, Object>> exp = new ArrayList<>();
                    Set<Double> used = new LinkedHashSet<>();
                    for (int k = 0; k < n; k++) {
                        double amt;
                        do {
                            amt = Gen.d(100_000, 20_000_000, 2);
                        } while (!used.add(amt));
                        Object[] base = {
                                "orderId", "DH" + Gen.digits(4),
                                "customerId", "KH" + Gen.digits(4),
                                "amount", amt,
                                "orderDate", Gen.isoDate(2025, 2026),
                                "status", Gen.pick("NEW", "PAID", "SHIPPED")
                        };
                        double disc = amt >= 10_000_000 ? 0.15
                                    : amt >=  5_000_000 ? 0.1
                                    : amt >=  1_000_000 ? 0.05 : 0.0;
                        src.add(SoapSandbox.bean("OrderY", concat(base, "discount", 0d)));
                        exp.add(SoapSandbox.bean("OrderY", concat(base, "discount", disc)));
                    }
                    exp.sort(Comparator.comparingDouble(m -> -((Number) m.get("amount")).doubleValue()));
                    return new Task(src, exp);
                },
                "requestListOrderY", "submitListOrderY"));

        p.add(new Problem("WO04PRDY", Flavor.WS_OBJECT,
                "ProductY: tinh gia cuoi",
                flow("ObjectService", "SoapObjectService", "getSoapObjectServicePort",
                        "requestProductY", "submitProductY") + """
                c. requestProductY tra ve MOT doi tuong ProductY. Tinh:
                     finalPrice = price * (1 + taxRate) * (1 - discount)
                   Lam tron 2 chu so thap phan: Math.round(x * 100) / 100.0
                   Cac field khac giu nguyen. Nop bang submitProductY.
                """,
                () -> {
                    double price = Gen.d(50_000, 60_000_000, 2);
                    double tax = Gen.d(0.05, 0.12, 2);
                    double disc = Gen.d(0.0, 0.4, 2);
                    Object[] base = {
                            "id", "SP" + Gen.digits(4),
                            "name", Gen.pick("Laptop", "Man hinh", "Ban phim", "Chuot", "Docking") + " " + Gen.upper(3),
                            "price", price, "taxRate", tax, "discount", disc
                    };
                    return new Task(
                            SoapSandbox.bean("ProductY", concat(base, "finalPrice", 0d)),
                            SoapSandbox.bean("ProductY", concat(base, "finalPrice",
                                    Math.round(price * (1 + tax) * (1 - disc) * 100) / 100.0)));
                },
                "requestProductY", "submitProductY"));

        return p;
    }

    // ---------- tien ich ----------

    private static int vowels(String w) {
        int c = 0;
        for (char ch : w.toCharArray()) if ("aeiou".indexOf(ch) >= 0) c++;
        return c;
    }

    private static Object[] concat(Object[] base, Object... more) {
        Object[] out = new Object[base.length + more.length];
        System.arraycopy(base, 0, out, 0, base.length);
        System.arraycopy(more, 0, out, base.length, more.length);
        return out;
    }
}
