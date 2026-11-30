package judge;

import java.util.function.Supplier;

public final class Problem {
    /**
     * Ma co dinh trong danh muc (vd "TB01SUMD"). Chi dung noi bo: --list, --q=, selftest.
     * KHONG phat ra cho thi sinh.
     */
    public final String id;
    /**
     * Ma de thuc su phat ra cho thi sinh: 8 ky tu chu+so, hoa lan thuong, dung dinh dang
     * may thi that (vd "0ZMKlDMc"). RANDOM lai moi phien sandbox, nen khong the chuan bi
     * san file bai lam gan cung qCode.
     */
    public final String qCode;
    public final Flavor flavor;
    public final String title;
    public final String statement;
    /** Chi dung cho SOAP: ten operation lay de / nop bai. */
    public final String reqOp;
    public final String subOp;

    private final Supplier<Task> gen;

    public Problem(String id, Flavor flavor, String title, String statement, Supplier<Task> gen) {
        this(id, id, flavor, title, statement, gen, null, null);
    }

    public Problem(String id, Flavor flavor, String title, String statement,
                   Supplier<Task> gen, String reqOp, String subOp) {
        this(id, id, flavor, title, statement, gen, reqOp, subOp);
    }

    private Problem(String id, String qCode, Flavor flavor, String title, String statement,
                    Supplier<Task> gen, String reqOp, String subOp) {
        this.id = id;
        this.qCode = qCode;
        this.flavor = flavor;
        this.title = title;
        this.statement = statement;
        this.gen = gen;
        this.reqOp = reqOp;
        this.subOp = subOp;
    }

    /** Ban sao cung de nhung mang ma de khac - dung khi phat de dau phien. */
    public Problem withQCode(String newQCode) {
        return new Problem(id, newQCode, flavor, title, statement, gen, reqOp, subOp);
    }

    public Proto proto() { return flavor.proto; }
    public int port()    { return flavor.port; }

    /** Sinh mot de MOI (input random) - goi lai la ra input khac. */
    public Task fresh() { return gen.get(); }
}
