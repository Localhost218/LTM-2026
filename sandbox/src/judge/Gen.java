package judge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

/**
 * Nguon input random. Day la ly do sandbox khong the bi hard-code:
 * moi lan thi sinh goi request* la mot bo du lieu moi.
 */
public final class Gen {

    private static final Random R = new Random();

    private Gen() {}

    public static void seed(long s) { R.setSeed(s); }

    public static Random rnd() { return R; }

    // ---- so ----
    public static int i(int lo, int hi)        { return lo + R.nextInt(hi - lo + 1); }
    public static long l(long lo, long hi)     { return lo + (long) (R.nextDouble() * (hi - lo + 1)); }
    public static boolean bool()               { return R.nextBoolean(); }
    public static double d(double lo, double hi, int scale) {
        double v = lo + R.nextDouble() * (hi - lo);
        double p = Math.pow(10, scale);
        return Math.round(v * p) / p;
    }

    public static int[] ints(int n, int lo, int hi) {
        int[] a = new int[n];
        for (int k = 0; k < n; k++) a[k] = i(lo, hi);
        return a;
    }

    public static int[] distinctInts(int n, int lo, int hi) {
        LinkedHashSet<Integer> set = new LinkedHashSet<>();
        while (set.size() < n) set.add(i(lo, hi));
        int[] a = new int[n];
        int k = 0;
        for (int v : set) a[k++] = v;
        return a;
    }

    public static List<Integer> list(int[] a) {
        List<Integer> out = new ArrayList<>(a.length);
        for (int v : a) out.add(v);
        return out;
    }

    public static byte[] bytes(int n) {
        byte[] b = new byte[n];
        R.nextBytes(b);
        return b;
    }

    public static byte[] asciiBytes(int n) {
        byte[] b = new byte[n];
        for (int k = 0; k < n; k++) b[k] = (byte) i(32, 126);
        return b;
    }

    // ---- chuoi ----
    private static final String LOW = "abcdefghijklmnopqrstuvwxyz";
    private static final String UPP = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String DIG = "0123456789";

    public static String from(String pool, int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int k = 0; k < n; k++) sb.append(pool.charAt(R.nextInt(pool.length())));
        return sb.toString();
    }

    public static String lower(int n)  { return from(LOW, n); }
    public static String upper(int n)  { return from(UPP, n); }
    public static String digits(int n) { return from(DIG, n); }
    public static String alnum(int n)  { return from(UPP + LOW + DIG, n); }
    public static String mixed(int n)  { return from(UPP + LOW + DIG + "      ", n); }

    /**
     * Ma de 8 ky tu chu+so, co hoa co thuong - dung dinh dang may thi that phat ra
     * (vd "0ZMKlDMc", "Dh5hji6S"). Sandbox so khop PHAN BIET hoa/thuong nhu may thi
     * that; neu chi sai case thi bao ro ma dung thay vi im lang.
     */
    public static String qcode()       { return alnum(8); }

    public static String word()        { return lower(i(3, 9)); }

    public static String words(int n, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < n; k++) {
            if (k > 0) sb.append(sep);
            sb.append(word());
        }
        return sb.toString();
    }

    // ---- ten nguoi Viet ----
    private static final String[] HO = {
        "Nguyen", "Tran", "Le", "Pham", "Hoang", "Vu", "Dang", "Bui", "Do", "Ho", "Ngo", "Duong", "Ly", "Phan"
    };
    private static final String[] DEM = {
        "Van", "Thi", "Minh", "Quang", "Thanh", "Hong", "Ngoc", "Duc", "Tuan", "Huu", "Xuan", "Bao", "Gia", "Nhat"
    };
    private static final String[] TEN = {
        "An", "Binh", "Cuong", "Dung", "Giang", "Hoa", "Hung", "Khanh", "Lan", "Linh",
        "Mai", "Nam", "Phuc", "Quyen", "Son", "Thao", "Trang", "Tu", "Vinh", "Yen"
    };

    public static String fullName() {
        return pick(HO) + " " + pick(DEM) + " " + pick(TEN);
    }

    /** Ten "ban" co hoa/thuong lon xon + khoang trang thua - dung cho bai chuan hoa ten. */
    public static String messyName() {
        String[] p = { pick(HO), pick(DEM), pick(TEN) };
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < p.length; k++) {
            if (k > 0) sb.append(" ".repeat(i(1, 3)));
            sb.append(bool() ? p[k].toUpperCase() : p[k].toLowerCase());
        }
        return (bool() ? "  " : "") + sb + (bool() ? "  " : "");
    }

    public static String studentId() { return "B2" + i(1, 4) + "DCCN" + digits(3); }

    // ---- ngay thang ----
    private static final int[] DIM = { 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 };

    /** yyyy-MM-dd */
    public static String isoDate(int y1, int y2) {
        int y = i(y1, y2), m = i(1, 12), d = i(1, DIM[m - 1]);
        return String.format("%04d-%02d-%02d", y, m, d);
    }

    /** dd-MM-yyyy */
    public static String dmyDate(int y1, int y2) {
        int y = i(y1, y2), m = i(1, 12), d = i(1, DIM[m - 1]);
        return String.format("%02d-%02d-%04d", d, m, y);
    }

    // ---- tien ich ----
    @SafeVarargs
    public static <T> T pick(T... arr) { return arr[R.nextInt(arr.length)]; }

    public static <T> T pick(List<T> arr) { return arr.get(R.nextInt(arr.size())); }

    public static <T> List<T> shuffled(List<T> src) {
        List<T> out = new ArrayList<>(src);
        Collections.shuffle(out, R);
        return out;
    }

    public static String join(int[] a, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < a.length; k++) {
            if (k > 0) sb.append(sep);
            sb.append(a[k]);
        }
        return sb.toString();
    }

    public static String join(List<?> a, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < a.size(); k++) {
            if (k > 0) sb.append(sep);
            sb.append(a.get(k));
        }
        return sb.toString();
    }
}
