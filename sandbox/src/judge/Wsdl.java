package judge;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Sinh WSDL document/literal wrapped y nhu JAX-WS sinh ra, de
 * wsimport / IntelliJ "Generate Java code from WSDL" tao ra dung cac class
 * ma bai lam cua ban dang goi: DataService + getSoapDataServicePort(), ...
 */
public final class Wsdl {

    private Wsdl() {}

    public static String of(SoapSpec.Svc svc, String host, int port) {
        String tns = SoapSpec.TNS;
        StringBuilder b = new StringBuilder();

        b.append("<?xml version='1.0' encoding='UTF-8'?>\n");
        b.append("<definitions xmlns:wsu='http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd'")
         .append(" xmlns:soap='http://schemas.xmlsoap.org/wsdl/soap/'")
         .append(" xmlns:tns='").append(tns).append("'")
         .append(" xmlns:xsd='http://www.w3.org/2001/XMLSchema'")
         .append(" xmlns='http://schemas.xmlsoap.org/wsdl/'")
         .append(" targetNamespace='").append(tns).append("'")
         .append(" name='").append(svc.serviceName()).append("'>\n");

        // ---- types ----
        b.append("  <types>\n");
        b.append("    <xsd:schema targetNamespace='").append(tns).append("' version='1.0'")
         .append(" xmlns:tns='").append(tns).append("' elementFormDefault='unqualified'>\n");

        for (SoapSpec.Op op : svc.ops()) {
            b.append("      <xsd:element name='").append(op.name()).append("' type='tns:").append(op.name()).append("'/>\n");
            b.append("      <xsd:element name='").append(op.name()).append("Response' type='tns:")
             .append(op.name()).append("Response'/>\n");
        }

        for (SoapSpec.Op op : svc.ops()) {
            // wrapper request: arg0 = studentCode, arg1 = qCode, arg2 = du lieu nop (neu co)
            b.append("      <xsd:complexType name='").append(op.name()).append("'>\n        <xsd:sequence>\n");
            b.append(el("arg0", SoapSpec.XT.STRING, null));
            b.append(el("arg1", SoapSpec.XT.STRING, null));
            if (op.arg() != SoapSpec.XT.NONE) b.append(el("arg2", op.arg(), op.argBean()));
            b.append("        </xsd:sequence>\n      </xsd:complexType>\n");

            // wrapper response
            b.append("      <xsd:complexType name='").append(op.name()).append("Response'>\n        <xsd:sequence>\n");
            if (op.ret() != SoapSpec.XT.NONE) b.append(el("return", op.ret(), op.retBean()));
            b.append("        </xsd:sequence>\n      </xsd:complexType>\n");
        }

        for (String name : beansUsed(svc)) {
            SoapSpec.Bean bean = SoapSpec.BEANS.get(name);
            b.append("      <xsd:complexType name='").append(bean.xmlType()).append("'>\n        <xsd:sequence>\n");
            for (SoapSpec.Field f : bean.fields()) b.append(field(f));
            b.append("        </xsd:sequence>\n      </xsd:complexType>\n");
        }

        b.append("    </xsd:schema>\n  </types>\n");

        // ---- message ----
        for (SoapSpec.Op op : svc.ops()) {
            b.append("  <message name='").append(op.name()).append("'>\n")
             .append("    <part name='parameters' element='tns:").append(op.name()).append("'/>\n")
             .append("  </message>\n");
            b.append("  <message name='").append(op.name()).append("Response'>\n")
             .append("    <part name='parameters' element='tns:").append(op.name()).append("Response'/>\n")
             .append("  </message>\n");
        }

        // ---- portType ----
        b.append("  <portType name='").append(svc.portType()).append("'>\n");
        for (SoapSpec.Op op : svc.ops()) {
            b.append("    <operation name='").append(op.name()).append("'>\n")
             .append("      <input message='tns:").append(op.name()).append("'/>\n")
             .append("      <output message='tns:").append(op.name()).append("Response'/>\n")
             .append("    </operation>\n");
        }
        b.append("  </portType>\n");

        // ---- binding ----
        b.append("  <binding name='").append(svc.bindingName()).append("' type='tns:")
         .append(svc.portType()).append("'>\n")
         .append("    <soap:binding transport='http://schemas.xmlsoap.org/soap/http' style='document'/>\n");
        for (SoapSpec.Op op : svc.ops()) {
            b.append("    <operation name='").append(op.name()).append("'>\n")
             .append("      <soap:operation soapAction=''/>\n")
             .append("      <input><soap:body use='literal'/></input>\n")
             .append("      <output><soap:body use='literal'/></output>\n")
             .append("    </operation>\n");
        }
        b.append("  </binding>\n");

        // ---- service ----
        b.append("  <service name='").append(svc.serviceName()).append("'>\n")
         .append("    <port name='").append(svc.portName()).append("' binding='tns:")
         .append(svc.bindingName()).append("'>\n")
         .append("      <soap:address location='http://").append(host).append(':').append(port)
         .append(svc.path()).append("'/>\n")
         .append("    </port>\n  </service>\n");

        b.append("</definitions>\n");
        return b.toString();
    }

    private static Set<String> beansUsed(SoapSpec.Svc svc) {
        Set<String> out = new LinkedHashSet<>();
        for (SoapSpec.Op op : svc.ops()) {
            if (op.retBean() != null) out.add(op.retBean());
            if (op.argBean() != null) out.add(op.argBean());
        }
        return out;
    }

    private static String el(String name, SoapSpec.XT t, String beanName) {
        String type;
        boolean many = false;
        switch (t) {
            case STRING      -> type = "xsd:string";
            case INT_LIST    -> { type = "xsd:int";    many = true; }
            case DOUBLE_LIST -> { type = "xsd:double"; many = true; }
            case STRING_LIST -> { type = "xsd:string"; many = true; }
            case BEAN        -> type = "tns:" + SoapSpec.BEANS.get(beanName).xmlType();
            case BEAN_LIST   -> { type = "tns:" + SoapSpec.BEANS.get(beanName).xmlType(); many = true; }
            default          -> throw new IllegalStateException("NONE khong co element");
        }
        return "          <xsd:element name='" + name + "' type='" + type + "'"
                + (many ? " maxOccurs='unbounded'" : "") + " minOccurs='0'/>\n";
    }

    private static String field(SoapSpec.Field f) {
        String type = switch (f.xsd()) {
            case "int"    -> "xsd:int";
            case "double" -> "xsd:double";
            case "date"   -> "xsd:date";
            default       -> "xsd:string";
        };
        // int/double de bat buoc -> wsimport sinh getter kieu nguyen thuy (getWorkingDays() tra int)
        boolean optional = f.xsd().equals("string") || f.xsd().equals("date");
        return "          <xsd:element name='" + f.name() + "' type='" + type + "'"
                + (optional ? " minOccurs='0'" : "") + "/>\n";
    }
}
