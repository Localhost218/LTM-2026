package judge;

import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;

/** So sanh dap an + in du lieu ra log. Tach rieng vi moi transport deu dung lai. */
public final class Cmp {

    private static final double EPS = 1e-6;
    private static final int MAX_SHOW = 400;

    private Cmp() {}

    /** Chuan hoa chuoi thi sinh gui ve: bo BOM, bo CR, bo khoang trang 2 dau. */
    public static String norm(String s) {
        if (s == null) return null;
        return s.replace("﻿", "").replace("\r", "").trim();
    }

    public static boolean eq(Object exp, Object got) {
        if (exp == got) return true;
        if (exp == null || got == null) return false;

        if (exp instanceof Val a && got instanceof Val b) return a.t == b.t && eq(a.v, b.v);

        if (exp instanceof Number a && got instanceof Number b) {
            if (isFloaty(a) || isFloaty(b)) {
                double x = a.doubleValue(), y = b.doubleValue();
                return Math.abs(x - y) <= EPS * Math.max(1.0, Math.max(Math.abs(x), Math.abs(y)));
            }
            return a.longValue() == b.longValue();
        }

        if (exp instanceof CharSequence a && got instanceof CharSequence b) {
            return a.toString().equals(b.toString());
        }

        if (exp instanceof byte[] a && got instanceof byte[] b)   return Arrays.equals(a, b);
        if (exp instanceof int[] a && got instanceof int[] b)     return Arrays.equals(a, b);
        if (exp instanceof long[] a && got instanceof long[] b)   return Arrays.equals(a, b);
        if (exp instanceof char[] a && got instanceof char[] b)   return Arrays.equals(a, b);
        if (exp instanceof double[] a && got instanceof double[] b) {
            if (a.length != b.length) return false;
            for (int i = 0; i < a.length; i++) if (!eq(a[i], b[i])) return false;
            return true;
        }
        if (exp.getClass().isArray() && got.getClass().isArray()) {
            Object[] a = (Object[]) exp, b = (Object[]) got;
            if (a.length != b.length) return false;
            for (int i = 0; i < a.length; i++) if (!eq(a[i], b[i])) return false;
            return true;
        }

        if (exp instanceof java.util.Map<?, ?> ma && got instanceof java.util.Map<?, ?> mb) {
            if (!ma.keySet().equals(mb.keySet())) return false;
            for (java.util.Map.Entry<?, ?> e : ma.entrySet()) {
                if (!eq(e.getValue(), mb.get(e.getKey()))) return false;
            }
            return true;
        }

        if (exp instanceof Collection<?> a && got instanceof Collection<?> b) {
            if (a.size() != b.size()) return false;
            Iterator<?> ia = a.iterator(), ib = b.iterator();
            while (ia.hasNext()) if (!eq(ia.next(), ib.next())) return false;
            return true;
        }

        if (exp instanceof Boolean || exp instanceof Character) return exp.equals(got);

        // Bean nguoi dung (code.TCP.Laptop, code.UDP.Student, ...) -> so sanh tung field
        if (exp.getClass() == got.getClass() && !exp.getClass().getName().startsWith("java.")) {
            return Reflect.diff(exp, got) == null;
        }
        return exp.equals(got);
    }

    private static boolean isFloaty(Number n) {
        return n instanceof Double || n instanceof Float;
    }

    public static String show(Object o) {
        String s = raw(o);
        return s.length() <= MAX_SHOW ? s : s.substring(0, MAX_SHOW) + "... (" + s.length() + " ky tu)";
    }

    private static String raw(Object o) {
        if (o == null) return "null";
        if (o instanceof byte[] b) {
            StringBuilder sb = new StringBuilder("byte[" + b.length + "]{");
            for (int i = 0; i < b.length; i++) {
                if (i > 0) sb.append(' ');
                sb.append(String.format("%02X", b[i] & 0xFF));
            }
            return sb.append('}').toString();
        }
        if (o instanceof int[] a)    return Arrays.toString(a);
        if (o instanceof long[] a)   return Arrays.toString(a);
        if (o instanceof double[] a) return Arrays.toString(a);
        if (o instanceof char[] a)   return new String(a);
        if (o.getClass().isArray())  return Arrays.deepToString((Object[]) o);
        if (o instanceof java.util.Map<?, ?> m) {
            StringBuilder sb = new StringBuilder("{");
            boolean one = true;
            for (java.util.Map.Entry<?, ?> e : m.entrySet()) {
                if (!one) sb.append(", ");
                one = false;
                sb.append(e.getKey()).append("=").append(raw(e.getValue()));
            }
            return sb.append("}").toString();
        }
        if (o instanceof Collection<?> c) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object x : c) {
                if (!first) sb.append(", ");
                first = false;
                sb.append(raw(x));
            }
            return sb.append(']').toString();
        }
        if (!o.getClass().getName().startsWith("java.")
                && !(o instanceof Val)
                && !o.getClass().isEnum()
                && !hasToString(o.getClass())) {
            return Reflect.dump(o);
        }
        return String.valueOf(o);
    }

    private static boolean hasToString(Class<?> c) {
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            try {
                k.getDeclaredMethod("toString");
                return true;
            } catch (NoSuchMethodException ignored) { /* len lop cha */ }
        }
        return false;
    }
}
