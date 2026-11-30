package judge;

import java.io.Serializable;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Collection;
import java.util.List;

/**
 * RMI registry tren 1099 voi dung 4 ten binding ma cac client mau tra cuu:
 *   RMIDataService | RMICharacterService | RMIByteService | RMIObjectService
 *
 * Interface dung lai chinh file trong RMI/ cua repo (RMI.DataService, ...) nen
 * client cua ban khong phai sua gi ngoai bien host.
 */
public final class RmiSandbox {

    private RmiSandbox() {}

    /** Khoa pending cua RMI: mot (studentCode, qCode) chi giu mot de dang mo. */
    private static String key(String sc, String qc) {
        return "RMI|" + sc + "|" + (qc == null ? "" : qc.trim().toUpperCase());
    }

    public static Registry start(Judge j, Collection<Flavor> flavors) throws Exception {
        boolean any = false;
        for (Flavor f : flavors) if (f.proto == Proto.RMI) any = true;
        if (!any) return null;

        System.setProperty("java.rmi.server.hostname", "127.0.0.1");

        Registry reg;
        try {
            reg = LocateRegistry.createRegistry(1099);
        } catch (RemoteException e) {
            throw new IllegalStateException(
                    "Khong mo duoc RMI registry tren 1099 (co tien trinh khac dang giu port?): " + e.getMessage(), e);
        }

        reg.rebind("RMIDataService",      new DataImpl(j));
        reg.rebind("RMICharacterService", new CharImpl(j));
        reg.rebind("RMIByteService",      new ByteImpl(j));
        reg.rebind("RMIObjectService",    new ObjImpl(j));

        Log.info("RMI  " + Log.bold("127.0.0.1:1099") + "  " + Log.dim(
                "RMIDataService, RMICharacterService, RMIByteService, RMIObjectService"));
        return reg;
    }

    // ---------- dung chung ----------

    private static Problem resolve(Judge j, Flavor f, String sc, String qc, String op) {
        Problem p = j.find(qc);
        if (p == null) {
            j.reject(qc, sc + " via " + op, "qCode khong thuoc phien nay");
            return null;
        }
        if (p.flavor != f) {
            j.reject(qc, sc + " via " + op,
                    "qCode nay la dang " + p.flavor + " -> phai goi " + svcName(p.flavor) + ", khong phai " + op);
            return null;
        }
        return p;
    }

    private static String svcName(Flavor f) {
        return switch (f) {
            case RMI_DATA   -> "RMIDataService";
            case RMI_CHAR   -> "RMICharacterService";
            case RMI_BYTE   -> "RMIByteService";
            case RMI_OBJECT -> "RMIObjectService";
            default         -> f.name();
        };
    }

    /** Phat de + log. Tra ve payload, hoac null neu qCode khong hop le. */
    private static Object issue(Judge j, Flavor f, String sc, String qc, String op) {
        Problem p = resolve(j, f, sc, qc, op);
        if (p == null) return null;
        Judge.Issued is = j.issue(key(sc, qc), p);
        j.onRequest(p, sc + " via " + op, is.task.payload);
        return is.task.payload;
    }

    private static void accept(Judge j, Flavor f, String sc, String qc, String op, Object got) {
        Judge.Issued is = j.take(key(sc, qc));
        if (is == null) {
            j.reject(qc, sc + " via " + op, "chua goi request* cho qCode nay (hoac da nop roi) - hay request lai");
            return;
        }
        if (is.problem.flavor != f) {
            j.reject(qc, sc + " via " + op, "nop sai service: de nay thuoc " + svcName(is.problem.flavor));
            return;
        }
        j.grade(is.problem, sc + " via " + op, is.task.expected, got);
    }

    // ---------- RMIDataService ----------

    static final class DataImpl extends UnicastRemoteObject implements RMI.DataService {
        private final transient Judge j;

        DataImpl(Judge j) throws RemoteException {
            super(0);
            this.j = j;
        }

        @Override public Object requestData(String studentCode, String qCode) {
            return issue(j, Flavor.RMI_DATA, studentCode, qCode, "requestData");
        }

        @Override public void submitData(String studentCode, String qCode, Object data) {
            accept(j, Flavor.RMI_DATA, studentCode, qCode, "submitData", data);
        }
    }

    // ---------- RMICharacterService ----------

    static final class CharImpl extends UnicastRemoteObject implements RMI.CharacterService {
        private final transient Judge j;

        CharImpl(Judge j) throws RemoteException {
            super(0);
            this.j = j;
        }

        @Override public String requestCharacter(String studentCode, String qCode) {
            Object o = issue(j, Flavor.RMI_CHAR, studentCode, qCode, "requestCharacter");
            return o == null ? null : String.valueOf(o);
        }

        @Override public void submitCharacter(String studentCode, String qCode, String strSubmit) {
            accept(j, Flavor.RMI_CHAR, studentCode, qCode, "submitCharacter", Cmp.norm(strSubmit));
        }
    }

    // ---------- RMIByteService ----------

    static final class ByteImpl extends UnicastRemoteObject implements RMI.ByteService {
        private final transient Judge j;

        ByteImpl(Judge j) throws RemoteException {
            super(0);
            this.j = j;
        }

        @Override public byte[] requestData(String studentCode, String qCode) {
            Object o = issue(j, Flavor.RMI_BYTE, studentCode, qCode, "requestData(byte)");
            return (byte[]) o;
        }

        @Override public void submitData(String studentCode, String qCode, byte[] data) {
            accept(j, Flavor.RMI_BYTE, studentCode, qCode, "submitData(byte)", data);
        }
    }

    // ---------- RMIObjectService ----------

    static final class ObjImpl extends UnicastRemoteObject implements RMI.ObjectService {
        private final transient Judge j;

        ObjImpl(Judge j) throws RemoteException {
            super(0);
            this.j = j;
        }

        @Override public Serializable requestObject(String studentCode, String qCode) {
            Object o = issue(j, Flavor.RMI_OBJECT, studentCode, qCode, "requestObject");
            return (Serializable) o;
        }

        @Override public void submitObject(String studentCode, String qCode, Serializable object) {
            accept(j, Flavor.RMI_OBJECT, studentCode, qCode, "submitObject", object);
        }
    }

    /** Dung export de JVM co the thoat sach khi het 60 phut. */
    public static void unexportAll(List<Object> exported) {
        for (Object o : exported) {
            try {
                UnicastRemoteObject.unexportObject((java.rmi.Remote) o, true);
            } catch (Exception ignored) {
                // dang tat may roi, khong can bao loi
            }
        }
    }
}
