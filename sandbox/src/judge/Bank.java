package judge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Tap hop 48 de: 12 TCP + 12 UDP + 12 RMI + 12 SOAP. */
public final class Bank {

    private Bank() {}

    private static List<Problem> cache;

    public static synchronized List<Problem> all() {
        if (cache == null) {
            List<Problem> out = new ArrayList<>();
            out.addAll(BankTcp.all());
            out.addAll(BankUdp.all());
            out.addAll(BankRmi.all());
            out.addAll(BankWs.all());
            checkUnique(out);
            cache = out;
        }
        return cache;
    }

    private static void checkUnique(List<Problem> ps) {
        Set<String> seen = new LinkedHashSet<>();
        for (Problem p : ps) {
            if (!seen.add(p.id.toUpperCase())) {
                throw new IllegalStateException("id bi trung trong bank: " + p.id);
            }
        }
    }


    /**
     * Gan cho moi de mot qCode RANDOM 8 ky tu, dinh dang giong may thi that.
     * Goi dung mot lan khi mo phien: moi lan chay sandbox la mot bo ma khac, nen
     * khong the de san file bai lam voi qCode co dinh, cung khong tra lai dap an
     * cu theo ma. Ma trong danh muc (Problem.id) khong doi, --q= van dung id.
     */
    public static List<Problem> issueCodes(List<Problem> ps) {
        Set<String> used = new LinkedHashSet<>();
        List<Problem> out = new ArrayList<>(ps.size());
        for (Problem p : ps) {
            String c;
            do {
                c = Gen.qcode();
            } while (!used.add(c.toUpperCase()));
            out.add(p.withQCode(c));
        }
        return out;
    }

    public static List<Problem> of(Proto proto) {
        List<Problem> out = new ArrayList<>();
        for (Problem p : all()) if (p.proto() == proto) out.add(p);
        return out;
    }

    public static Problem byCode(String id) {
        for (Problem p : all()) if (p.id.equalsIgnoreCase(id.trim())) return p;
        return null;
    }

    /** Nhom de theo dang, giu thu tu khai bao. */
    public static Map<Flavor, List<Problem>> byFlavor(Proto proto) {
        Map<Flavor, List<Problem>> out = new LinkedHashMap<>();
        for (Problem p : of(proto)) out.computeIfAbsent(p.flavor, k -> new ArrayList<>()).add(p);
        return out;
    }

    /**
     * Mot "de thi": 3 TCP (3 dang KHAC NHAU) + 1 UDP + 1 RMI + 1 SOAP.
     * Random lai moi lan chay nen khong on duoc bo de.
     */
    public static List<Problem> exam() {
        List<Problem> out = new ArrayList<>();
        out.addAll(pickDistinctFlavors(Proto.TCP, 3));
        out.addAll(pickDistinctFlavors(Proto.UDP, 1));
        out.addAll(pickDistinctFlavors(Proto.RMI, 1));
        out.addAll(pickDistinctFlavors(Proto.WS, 1));
        return out;
    }

    private static List<Problem> pickDistinctFlavors(Proto proto, int n) {
        List<Flavor> flavors = new ArrayList<>(byFlavor(proto).keySet());
        List<Flavor> order = Gen.shuffled(flavors);
        List<Problem> out = new ArrayList<>();
        for (int i = 0; i < n && i < order.size(); i++) {
            out.add(Gen.pick(byFlavor(proto).get(order.get(i))));
        }
        return out;
    }
}
