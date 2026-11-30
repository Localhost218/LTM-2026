package judge;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * SOAP 1.1 document/literal tu viet tren com.sun.net.httpserver - JDK 26 khong con
 * JAX-WS nen khong the Endpoint.publish(). Doi lai: khong can mot jar ngoai nao.
 *
 *   GET  http://localhost:8080/DataService?wsdl   -> WSDL de wsimport
 *   POST http://localhost:8080/DataService        -> goi operation
 */
public final class SoapSandbox {

    private static final String ENV = "http://schemas.xmlsoap.org/soap/envelope/";

    private SoapSandbox() {}

    public static HttpServer start(Judge j, Collection<Flavor> flavors, int port) throws Exception {
        boolean any = false;
        for (Flavor f : flavors) if (f.proto == Proto.WS) any = true;
        if (!any) return null;

        HttpServer http = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        for (SoapSpec.Svc svc : SoapSpec.ALL) {
            http.createContext(svc.path(), ex -> handle(j, svc, ex, port));
        }
        http.setExecutor(Executors.newCachedThreadPool());
        http.start();

        Log.info("SOAP " + Log.bold("0.0.0.0:" + port) + "  " + Log.dim("/DataService  /CharacterService  /ObjectService"));
        for (SoapSpec.Svc svc : SoapSpec.ALL) {
            Log.line("        wsdl: " + Log.dim("http://localhost:" + port + svc.path() + "?wsdl"));
        }
        return http;
    }

    private static Flavor flavorOf(SoapSpec.Svc svc) {
        if (svc == SoapSpec.DATA) return Flavor.WS_DATA;
        if (svc == SoapSpec.CHAR) return Flavor.WS_CHAR;
        return Flavor.WS_OBJECT;
    }

    private static String key(String sc, String qc) {
        return "WS|" + sc + "|" + (qc == null ? "" : qc.trim().toUpperCase());
    }

    // ---------- HTTP ----------

    private static void handle(Judge j, SoapSpec.Svc svc, HttpExchange ex, int port) {
        try (ex) {
            String method = ex.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                String q = ex.getRequestURI().getQuery();
                if (q != null && q.toLowerCase().contains("wsdl")) {
                    String host = hostOf(ex, port);
                    reply(ex, 200, Wsdl.of(svc, host, port));
                } else {
                    reply(ex, 200, "<html><body>" + svc.serviceName()
                            + " dang chay. WSDL: <a href='?wsdl'>?wsdl</a></body></html>");
                }
                return;
            }
            if (!"POST".equalsIgnoreCase(method)) {
                reply(ex, 405, "chi ho tro GET (wsdl) va POST (soap)");
                return;
            }

            byte[] body;
            try (InputStream in = ex.getRequestBody()) {
                body = in.readAllBytes();
            }
            String who = ex.getRemoteAddress().getAddress().getHostAddress();
            reply(ex, 200, dispatch(j, svc, body, who));
        } catch (Fault f) {
            try {
                reply(ex, 500, fault(f.getMessage()));
            } catch (Exception ignored) {
                // client da ngat ket noi
            }
        } catch (Exception e) {
            Log.err("soap " + svc.path() + ": " + e.getClass().getSimpleName() + " " + e.getMessage());
            try {
                reply(ex, 500, fault(e.getClass().getSimpleName() + ": " + e.getMessage()));
            } catch (Exception ignored) {
                // client da ngat ket noi
            }
        }
    }

    private static String hostOf(HttpExchange ex, int port) {
        String h = ex.getRequestHeaders().getFirst("Host");
        if (h == null || h.isBlank()) return "localhost:" + port;
        return h;
    }

    private static void reply(HttpExchange ex, int code, String xml) throws Exception {
        byte[] out = xml.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/xml; charset=utf-8");
        ex.sendResponseHeaders(code, out.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(out);
        }
    }

    /** Loi nghiep vu -> SOAP Fault, client nhan duoc dung cau thong bao. */
    private static final class Fault extends RuntimeException {
        Fault(String m) { super(m); }
    }

    // ---------- dispatch ----------

    private static String dispatch(Judge j, SoapSpec.Svc svc, byte[] body, String who) throws Exception {
        Element opEl = bodyOp(body);
        String opName = local(opEl);
        SoapSpec.Op op = svc.op(opName);
        if (op == null) {
            throw new Fault("operation '" + opName + "' khong co tren " + svc.portType());
        }

        List<Element> args = children(opEl);
        if (args.size() < 2) throw new Fault("thieu tham so studentCode / qCode");
        String sc = text(args.get(0));
        String qc = text(args.get(1));
        String by = sc + "@" + who + " via " + opName;

        Problem p = j.find(qc);
        if (p == null) {
            j.reject(qc, by, "qCode khong thuoc phien nay");
            throw new Fault("qCode '" + qc + "' khong thuoc phien sandbox nay");
        }
        if (p.flavor != flavorOf(svc)) {
            String right = SoapSpec.of(p.flavor).portType();
            j.reject(qc, by, "sai service, phai goi " + right);
            throw new Fault("qCode '" + qc + "' thuoc " + right + ", khong phai " + svc.portType());
        }

        if (!op.isSubmit()) {
            if (p.reqOp != null && !opName.equals(p.reqOp)) {
                j.reject(qc, by, "sai operation lay de, phai goi " + p.reqOp);
                throw new Fault("de " + qc + " phai lay bang " + p.reqOp + "(), khong phai " + opName + "()");
            }
            Judge.Issued is = j.issue(key(sc, qc), p);
            j.onRequest(p, by, is.task.payload);
            return envelope(render(op.name() + "Response", op.ret(), op.retBean(), is.task.payload));
        }

        if (p.subOp != null && !opName.equals(p.subOp)) {
            j.reject(qc, by, "sai operation nop bai, phai goi " + p.subOp);
            throw new Fault("de " + qc + " phai nop bang " + p.subOp + "(), khong phai " + opName + "()");
        }
        Judge.Issued is = j.take(key(sc, qc));
        if (is == null) {
            j.reject(qc, by, "chua lay de (hoac da nop roi) - hay goi " + p.reqOp + "() truoc");
            throw new Fault("chua co de dang mo cho " + qc + " - goi " + p.reqOp + "() truoc roi nop lai");
        }
        Object got = readArg(op, args.subList(2, args.size()));
        j.grade(is.problem, by, is.task.expected, got);
        return envelope("<ns2:" + op.name() + "Response xmlns:ns2='" + SoapSpec.TNS + "'/>");
    }

    // ---------- doc tham so ----------

    private static Object readArg(SoapSpec.Op op, List<Element> rest) {
        switch (op.arg()) {
            case STRING:
                return rest.isEmpty() ? "" : Cmp.norm(text(rest.get(0)));
            case STRING_LIST: {
                List<String> out = new ArrayList<>();
                for (Element e : rest) out.add(Cmp.norm(text(e)));
                return out;
            }
            case INT_LIST: {
                List<Integer> out = new ArrayList<>();
                for (Element e : rest) out.add(asInt(text(e)));
                return out;
            }
            case DOUBLE_LIST: {
                List<Double> out = new ArrayList<>();
                for (Element e : rest) out.add(asDouble(text(e)));
                return out;
            }
            case BEAN:
                return rest.isEmpty() ? null : readBean(op.argBean(), rest.get(0));
            case BEAN_LIST: {
                List<Map<String, Object>> out = new ArrayList<>();
                for (Element e : rest) out.add(readBean(op.argBean(), e));
                return out;
            }
            default:
                return null;
        }
    }

    private static Map<String, Object> readBean(String beanName, Element el) {
        SoapSpec.Bean bean = SoapSpec.BEANS.get(beanName);
        Map<String, String> raw = new LinkedHashMap<>();
        for (Element c : children(el)) raw.put(local(c), text(c));

        Map<String, Object> out = new LinkedHashMap<>();
        for (SoapSpec.Field f : bean.fields()) {
            String v = raw.get(f.name());
            out.put(f.name(), coerce(f.xsd(), v));
        }
        return out;
    }

    private static Object coerce(String xsd, String v) {
        return switch (xsd) {
            case "int"    -> asInt(v);
            case "double" -> asDouble(v);
            // XMLGregorianCalendar co the kem timezone (2024-03-15+07:00) -> giu lai yyyy-MM-dd
            case "date"   -> v == null ? null : (v.trim().length() >= 10 ? v.trim().substring(0, 10) : v.trim());
            default       -> v == null ? null : v;
        };
    }

    private static int asInt(String s) {
        if (s == null || s.isBlank()) return 0;
        try {
            return (int) Math.round(Double.parseDouble(s.trim()));
        } catch (NumberFormatException e) {
            throw new Fault("khong phai so nguyen: '" + s + "'");
        }
    }

    private static double asDouble(String s) {
        if (s == null || s.isBlank()) return 0d;
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            throw new Fault("khong phai so thuc: '" + s + "'");
        }
    }

    // ---------- sinh response ----------

    private static String render(String wrapper, SoapSpec.XT t, String beanName, Object payload) {
        StringBuilder b = new StringBuilder();
        b.append("<ns2:").append(wrapper).append(" xmlns:ns2='").append(SoapSpec.TNS).append("'>");
        switch (t) {
            case STRING -> b.append(ret(esc(String.valueOf(payload))));
            case INT_LIST, DOUBLE_LIST, STRING_LIST -> {
                for (Object o : asList(payload)) b.append(ret(esc(String.valueOf(o))));
            }
            case BEAN -> b.append("<return>").append(beanXml(beanName, payload)).append("</return>");
            case BEAN_LIST -> {
                for (Object o : asList(payload)) {
                    b.append("<return>").append(beanXml(beanName, o)).append("</return>");
                }
            }
            default -> { /* void */ }
        }
        return b.append("</ns2:").append(wrapper).append('>').toString();
    }

    private static String ret(String v) { return "<return>" + v + "</return>"; }

    @SuppressWarnings("unchecked")
    private static String beanXml(String beanName, Object o) {
        SoapSpec.Bean bean = SoapSpec.BEANS.get(beanName);
        Map<String, Object> m = (Map<String, Object>) o;
        StringBuilder b = new StringBuilder();
        for (SoapSpec.Field f : bean.fields()) {
            Object v = m.get(f.name());
            if (v == null) continue;
            b.append('<').append(f.name()).append('>')
             .append(esc(String.valueOf(v)))
             .append("</").append(f.name()).append('>');
        }
        return b.toString();
    }

    private static List<?> asList(Object o) {
        if (o instanceof List<?> l) return l;
        List<Object> one = new ArrayList<>();
        one.add(o);
        return one;
    }

    private static String envelope(String bodyXml) {
        return "<?xml version='1.0' encoding='UTF-8'?>"
                + "<S:Envelope xmlns:S='" + ENV + "'><S:Body>"
                + bodyXml
                + "</S:Body></S:Envelope>";
    }

    private static String fault(String msg) {
        return "<?xml version='1.0' encoding='UTF-8'?>"
                + "<S:Envelope xmlns:S='" + ENV + "'><S:Body><S:Fault>"
                + "<faultcode>S:Server</faultcode>"
                + "<faultstring>" + esc(msg == null ? "loi khong ro" : msg) + "</faultstring>"
                + "</S:Fault></S:Body></S:Envelope>";
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    // ---------- DOM ----------

    private static Element bodyOp(byte[] xml) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        dbf.setExpandEntityReferences(false);
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.parse(new ByteArrayInputStream(xml));

        Element env = doc.getDocumentElement();
        if (env == null) throw new Fault("body rong, khong phai SOAP");
        Element body = null;
        for (Element e : children(env)) if ("Body".equals(local(e))) body = e;
        if (body == null) throw new Fault("khong tim thay S:Body");
        List<Element> ops = children(body);
        if (ops.isEmpty()) throw new Fault("S:Body rong");
        return ops.get(0);
    }

    private static List<Element> children(Element e) {
        List<Element> out = new ArrayList<>();
        NodeList nl = e.getChildNodes();
        for (int i = 0; i < nl.getLength(); i++) {
            Node n = nl.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE) out.add((Element) n);
        }
        return out;
    }

    private static String local(Node n) {
        String l = n.getLocalName();
        if (l != null) return l;
        String name = n.getNodeName();
        int c = name.indexOf(':');
        return c < 0 ? name : name.substring(c + 1);
    }

    private static String text(Element e) {
        String t = e.getTextContent();
        return t == null ? "" : t;
    }

    // ---------- tien ich cho de bai ----------

    /** Dung mot bean SOAP du het field khai bao (thieu field thi so sanh se lech keySet). */
    public static Map<String, Object> bean(String beanName, Object... kv) {
        SoapSpec.Bean bean = SoapSpec.BEANS.get(beanName);
        if (bean == null) throw new IllegalArgumentException("khong co bean " + beanName);
        Map<String, Object> given = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) given.put(String.valueOf(kv[i]), kv[i + 1]);

        Map<String, Object> out = new LinkedHashMap<>();
        for (SoapSpec.Field f : bean.fields()) {
            Object v = given.containsKey(f.name()) ? given.get(f.name()) : defaultFor(f.xsd());
            out.put(f.name(), normalizeFor(f.xsd(), v));
        }
        for (String k : given.keySet()) {
            if (!out.containsKey(k)) throw new IllegalArgumentException(beanName + " khong co field '" + k + "'");
        }
        return out;
    }

    private static Object defaultFor(String xsd) {
        return switch (xsd) {
            case "int"    -> 0;
            case "double" -> 0d;
            default       -> null;
        };
    }

    private static Object normalizeFor(String xsd, Object v) {
        if (v == null) return defaultFor(xsd);
        return switch (xsd) {
            case "int"    -> v instanceof Number n ? n.intValue() : asInt(String.valueOf(v));
            case "double" -> v instanceof Number n ? n.doubleValue() : asDouble(String.valueOf(v));
            default       -> String.valueOf(v);
        };
    }
}
