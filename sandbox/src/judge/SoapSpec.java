package judge;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Khai bao hop dong SOAP. JDK 26 da bo JAX-WS nen sandbox tu dung WSDL + tu doc
 * SOAP envelope; tat ca duoc sinh ra tu bang khai bao nay, nen them operation moi
 * chi la them mot dong.
 *
 * Ten service / portType / operation lay dung theo cac client mau trong WS/ va SOAP/
 * (new DataService().getSoapDataServicePort(), port.getData(...), ...) de wsimport
 * sinh ra dung nhung class ma bai lam cua ban dang goi.
 */
public final class SoapSpec {

    public static final String TNS = "http://soap/";

    /** Kieu du lieu xuat hien tren day: tra ve cua request*, hoac tham so thu 3 cua submit*. */
    public enum XT { NONE, STRING, INT_LIST, DOUBLE_LIST, STRING_LIST, BEAN, BEAN_LIST }

    public record Field(String name, String xsd) {}

    public record Bean(String name, List<Field> fields) {
        /** Ten complexType trong XSD - JAXB viet thuong chu dau. */
        public String xmlType() {
            return Character.toLowerCase(name.charAt(0)) + name.substring(1);
        }
    }

    public record Op(String name, XT ret, String retBean, XT arg, String argBean) {
        public static Op req(String name, XT ret)              { return new Op(name, ret, null, XT.NONE, null); }
        public static Op reqBean(String name, XT ret, String b) { return new Op(name, ret, b, XT.NONE, null); }
        public static Op sub(String name, XT arg)               { return new Op(name, XT.NONE, null, arg, null); }
        public static Op subBean(String name, XT arg, String b) { return new Op(name, XT.NONE, null, arg, b); }

        public boolean isSubmit() { return ret == XT.NONE; }
    }

    public record Svc(String path, String portType, String serviceName, List<Op> ops) {
        public String bindingName() { return portType + "PortBinding"; }
        public String portName()    { return portType + "Port"; }

        public Op op(String name) {
            for (Op o : ops) if (o.name().equals(name)) return o;
            return null;
        }
    }

    // ---------- bean ----------

    private static Field f(String n, String t) { return new Field(n, t); }

    public static final Map<String, Bean> BEANS = new LinkedHashMap<>();

    private static void bean(String name, Field... fs) {
        BEANS.put(name, new Bean(name, List.of(fs)));
    }

    static {
        bean("EmployeeY",
                f("id", "string"), f("name", "string"),
                f("startDate", "date"), f("workingDays", "int"));

        bean("CustomerY",
                f("customerId", "string"), f("name", "string"),
                f("totalSpent", "double"), f("purchaseCount", "int"),
                f("lastTransactionDate", "date"), f("status", "string"));

        bean("OrderY",
                f("orderId", "string"), f("customerId", "string"),
                f("amount", "double"), f("orderDate", "date"),
                f("status", "string"), f("discount", "double"));

        bean("StudentY",
                f("studentId", "string"), f("name", "string"),
                f("subject", "string"), f("score", "double"));

        bean("ProductY",
                f("id", "string"), f("name", "string"), f("price", "double"),
                f("taxRate", "double"), f("discount", "double"), f("finalPrice", "double"));

        bean("Project",
                f("projectId", "string"), f("projectName", "string"),
                f("completionPercentage", "double"), f("dueDate", "date"),
                f("priority", "string"));
    }

    // ---------- service ----------

    public static final Svc DATA = new Svc("/DataService", "SoapDataService", "DataService", List.of(
            Op.req("getData",                XT.INT_LIST),
            Op.req("getDataDouble",          XT.DOUBLE_LIST),
            Op.sub("submitDataString",       XT.STRING),
            Op.sub("submitDataStringArray",  XT.STRING_LIST),
            Op.sub("submitDataIntArray",     XT.INT_LIST)
    ));

    public static final Svc CHAR = new Svc("/CharacterService", "SoapCharacterService", "CharacterService", List.of(
            Op.req("requestString",               XT.STRING),
            Op.req("requestCharacter",            XT.STRING),
            Op.req("requestStringArray",          XT.STRING_LIST),
            Op.sub("submitString",                XT.STRING),
            Op.sub("submitStringArray",           XT.STRING_LIST),
            Op.sub("submitCharacterString",       XT.STRING),
            Op.sub("submitCharacterStringArray",  XT.STRING_LIST),
            Op.sub("submitCharacterCharArray",    XT.STRING_LIST)
    ));

    public static final Svc OBJ = new Svc("/ObjectService", "SoapObjectService", "ObjectService", List.of(
            Op.reqBean("requestEmployee",      XT.BEAN,      "EmployeeY"),
            Op.subBean("submitEmployee",       XT.BEAN,      "EmployeeY"),
            Op.reqBean("requestProductY",      XT.BEAN,      "ProductY"),
            Op.subBean("submitProductY",       XT.BEAN,      "ProductY"),
            Op.reqBean("requestListEmployeeY", XT.BEAN_LIST, "EmployeeY"),
            Op.subBean("submitListEmployeeY",  XT.BEAN_LIST, "EmployeeY"),
            Op.reqBean("requestListCustomerY", XT.BEAN_LIST, "CustomerY"),
            Op.subBean("submitListCustomerY",  XT.BEAN_LIST, "CustomerY"),
            Op.reqBean("requestListOrderY",    XT.BEAN_LIST, "OrderY"),
            Op.subBean("submitListOrderY",     XT.BEAN_LIST, "OrderY"),
            Op.reqBean("requestListStudentY",  XT.BEAN_LIST, "StudentY"),
            Op.subBean("submitListStudentY",   XT.BEAN_LIST, "StudentY"),
            Op.reqBean("requestListProject",   XT.BEAN_LIST, "Project"),
            Op.subBean("submitListProject",    XT.BEAN_LIST, "Project")
    ));

    public static final List<Svc> ALL = List.of(DATA, CHAR, OBJ);

    public static Svc of(Flavor f) {
        return switch (f) {
            case WS_DATA   -> DATA;
            case WS_CHAR   -> CHAR;
            case WS_OBJECT -> OBJ;
            default        -> throw new IllegalArgumentException("khong phai dang SOAP: " + f);
        };
    }

    private SoapSpec() {}
}
