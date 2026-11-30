package judge;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class Log {
    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String E = String.valueOf((char) 27);
    private static final boolean COLOR = System.getenv("NO_COLOR") == null;

    private static String c(String code, String s) {
        return COLOR ? E + "[" + code + "m" + s + E + "[0m" : s;
    }

    public static String bold(String s)   { return c("1", s); }
    public static String dim(String s)    { return c("2", s); }
    public static String red(String s)    { return c("31;1", s); }
    public static String green(String s)  { return c("32;1", s); }
    public static String yellow(String s) { return c("33;1", s); }
    public static String blue(String s)   { return c("36;1", s); }
    public static String mag(String s)    { return c("35;1", s); }

    private static String stamp() { return dim("[" + LocalTime.now().format(HMS) + "] "); }

    public static synchronized void line(String s) { System.out.println(s); }
    public static synchronized void info(String s) { System.out.println(stamp() + s); }
    public static synchronized void conn(String s) { System.out.println(stamp() + blue("<-> ") + s); }
    public static synchronized void send(String s) { System.out.println(stamp() + mag("--> ") + s); }
    public static synchronized void recv(String s) { System.out.println(stamp() + yellow("<-- ") + s); }
    public static synchronized void ac(String s)   { System.out.println(stamp() + green("AC   ") + s); }
    public static synchronized void wa(String s)   { System.out.println(stamp() + red("WA   ") + s); }
    public static synchronized void err(String s)  { System.out.println(stamp() + red("ERR  ") + s); }

    public static String rule(int n) { return dim("-".repeat(n)); }
}
