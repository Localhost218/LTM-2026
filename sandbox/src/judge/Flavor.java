package judge;

/**
 * Mot "dang" bai. Port duoc giu dung nhu may thi that
 * (36.50.135.242:2206-2211 cho TCP, 2207-2209 cho UDP, 1099 cho RMI).
 */
public enum Flavor {
    TCP_BYTE   (Proto.TCP, 2206, "InputStream / OutputStream (byte tho)"),
    TCP_DATA   (Proto.TCP, 2207, "DataInputStream / DataOutputStream"),
    TCP_CHAR   (Proto.TCP, 2208, "BufferedReader / BufferedWriter"),
    TCP_OBJECT (Proto.TCP, 2209, "ObjectInputStream / ObjectOutputStream"),
    TCP_GZIP   (Proto.TCP, 2210, "GZIPInputStream / GZIPOutputStream (syncFlush)"),
    TCP_NIO    (Proto.TCP, 2211, "SocketChannel + ByteBuffer, frame = 4 byte length + payload"),

    UDP_DATATYPE (Proto.UDP, 2207, "DatagramSocket - du lieu so, text framing"),
    UDP_STRING   (Proto.UDP, 2208, "DatagramSocket - chuoi, text framing"),
    UDP_OBJECT   (Proto.UDP, 2209, "DatagramSocket - 8 byte requestId + object serialize"),

    RMI_DATA   (Proto.RMI, 1099, "RMIDataService"),
    RMI_CHAR   (Proto.RMI, 1099, "RMICharacterService"),
    RMI_BYTE   (Proto.RMI, 1099, "RMIByteService"),
    RMI_OBJECT (Proto.RMI, 1099, "RMIObjectService"),

    WS_DATA   (Proto.WS, 8080, "SoapDataService"),
    WS_CHAR   (Proto.WS, 8080, "SoapCharacterService"),
    WS_OBJECT (Proto.WS, 8080, "SoapObjectService");

    public final Proto proto;
    public final int port;
    public final String how;

    Flavor(Proto proto, int port, String how) {
        this.proto = proto;
        this.port = port;
        this.how = how;
    }
}
