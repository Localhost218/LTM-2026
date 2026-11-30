package judge;

public enum Proto {
    TCP("TCP Socket"),
    UDP("UDP Datagram"),
    RMI("Java RMI"),
    WS("SOAP Web Service");

    public final String label;

    Proto(String label) {
        this.label = label;
    }
}
