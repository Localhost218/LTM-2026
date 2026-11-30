package judge;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Sandbox khong "biet code" cua thi sinh: no chi so sanh OBJECT nhan ve voi object
 * ky vong, theo tung field. Cac model (code.TCP.Laptop, code.UDP.Student, RMI.Book, ...) nam o
 * package khac va nhieu field la private/package-private, nen moi thao tac doc/ghi
 * deu di qua reflection - nho vay them model moi khong phai sua gi o day.
 */
public final class Reflect {

    private Reflect() {}

    /** Danh sach field thuc su mang du lieu (bo static va transient), ke ca field cua lop cha. */
    public static List<Field> fields(Class<?> c) {
        List<Field> out = new ArrayList<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                int m = f.getModifiers();
                if (Modifier.isStatic(m) || Modifier.isTransient(m)) continue;
                f.setAccessible(true);
                out.add(f);
            }
        }
        return out;
    }

    /** Tao instance: uu tien constructor khong tham so, neu khong co thi dung constructor dai nhat voi gia tri mac dinh. */
    public static Object neu(Class<?> c) {
        try {
            Constructor<?> k = c.getDeclaredConstructor();
            k.setAccessible(true);
            return k.newInstance();
        } catch (NoSuchMethodException ignored) {
            // khong co ctor rong -> dung ctor nhieu tham so nhat, nhoi gia tri mac dinh
        } catch (Exception e) {
            throw new RuntimeException("Khong tao duoc " + c.getName(), e);
        }
        Constructor<?> best = null;
        for (Constructor<?> k : c.getDeclaredConstructors()) {
            if (best == null || k.getParameterCount() > best.getParameterCount()) best = k;
        }
        if (best == null) throw new RuntimeException("Khong co constructor: " + c.getName());
        best.setAccessible(true);
        Class<?>[] ps = best.getParameterTypes();
        Object[] args = new Object[ps.length];
        for (int i = 0; i < ps.length; i++) args[i] = defaultOf(ps[i]);
        try {
            return best.newInstance(args);
        } catch (Exception e) {
            throw new RuntimeException("Khong tao duoc " + c.getName(), e);
        }
    }

    private static Object defaultOf(Class<?> p) {
        if (!p.isPrimitive())        return null;
        if (p == boolean.class)      return false;
        if (p == char.class)         return (char) 0;
        if (p == byte.class)         return (byte) 0;
        if (p == short.class)        return (short) 0;
        if (p == int.class)          return 0;
        if (p == long.class)         return 0L;
        if (p == float.class)        return 0f;
        return 0d;
    }

    private static Field field(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) { /* len lop cha */ }
        }
        throw new RuntimeException("Khong co field '" + name + "' trong " + c.getName());
    }

    public static void set(Object o, String name, Object v) {
        try {
            field(o.getClass(), name).set(o, v);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public static Object get(Object o, String name) {
        try {
            return field(o.getClass(), name).get(o);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    /** Tao object va gan lien cac field theo cap (ten, gia tri). */
    public static Object build(Class<?> c, Object... pairs) {
        Object o = neu(c);
        for (int i = 0; i + 1 < pairs.length; i += 2) set(o, (String) pairs[i], pairs[i + 1]);
        return o;
    }

    /** Bang sao doc lap de khong sua vao object goc. */
    public static Object copy(Object src) {
        Object o = neu(src.getClass());
        for (Field f : fields(src.getClass())) {
            try {
                f.set(o, f.get(src));
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        return o;
    }

    /** So sanh toan bo field. Tra ve null neu khop, nguoc lai tra ve mo ta cho lech dau tien. */
    public static String diff(Object exp, Object got) {
        if (exp == null && got == null) return null;
        if (exp == null || got == null) return "mot ben null (expected=" + exp + ", got=" + got + ")";
        if (!exp.getClass().getName().equals(got.getClass().getName())) {
            return "sai kieu: expected " + exp.getClass().getName() + ", got " + got.getClass().getName();
        }
        for (Field f : fields(exp.getClass())) {
            Object a, b;
            try {
                a = f.get(exp);
                b = f.get(got);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
            if (!Cmp.eq(a, b)) {
                return "field '" + f.getName() + "': expected [" + Cmp.show(a) + "], got [" + Cmp.show(b) + "]";
            }
        }
        return null;
    }

    public static String dump(Object o) {
        if (o == null) return "null";
        StringBuilder sb = new StringBuilder(o.getClass().getSimpleName()).append("{");
        boolean first = true;
        for (Field f : fields(o.getClass())) {
            if (!first) sb.append(", ");
            first = false;
            Object v;
            try {
                v = f.get(o);
            } catch (IllegalAccessException e) {
                v = "?";
            }
            sb.append(f.getName()).append('=').append(Cmp.show(v));
        }
        return sb.append('}').toString();
    }
}
