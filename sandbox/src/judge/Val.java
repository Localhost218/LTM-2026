package judge;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Mot gia tri co kieu, dung cho dang TCP_DATA (DataInputStream/DataOutputStream).
 * t: i=int l=long d=double f=float s=UTF b=boolean y=byte h=short c=char
 */
public final class Val {
    public final char t;
    public final Object v;

    private Val(char t, Object v) {
        this.t = t;
        this.v = v;
    }

    public static Val i(int x)      { return new Val('i', x); }
    public static Val l(long x)     { return new Val('l', x); }
    public static Val d(double x)   { return new Val('d', x); }
    public static Val f(float x)    { return new Val('f', x); }
    public static Val s(String x)   { return new Val('s', x); }
    public static Val b(boolean x)  { return new Val('b', x); }
    public static Val y(byte x)     { return new Val('y', x); }
    public static Val h(short x)    { return new Val('h', x); }
    public static Val c(char x)     { return new Val('c', x); }

    /** Vo gia tri, chi mang kieu - dung de khai bao "server se doc kieu gi". */
    public static Val type(char t)  { return new Val(t, null); }

    public Val with(Object nv) { return new Val(t, nv); }

    public void write(DataOutputStream out) throws IOException {
        switch (t) {
            case 'i' -> out.writeInt((Integer) v);
            case 'l' -> out.writeLong((Long) v);
            case 'd' -> out.writeDouble((Double) v);
            case 'f' -> out.writeFloat((Float) v);
            case 's' -> out.writeUTF((String) v);
            case 'b' -> out.writeBoolean((Boolean) v);
            case 'y' -> out.writeByte((Byte) v);
            case 'h' -> out.writeShort((Short) v);
            case 'c' -> out.writeChar((Character) v);
            default  -> throw new IOException("Kieu khong ho tro: " + t);
        }
    }

    public Val read(DataInputStream in) throws IOException {
        return switch (t) {
            case 'i' -> with(in.readInt());
            case 'l' -> with(in.readLong());
            case 'd' -> with(in.readDouble());
            case 'f' -> with(in.readFloat());
            case 's' -> with(in.readUTF());
            case 'b' -> with(in.readBoolean());
            case 'y' -> with(in.readByte());
            case 'h' -> with(in.readShort());
            case 'c' -> with(in.readChar());
            default  -> throw new IOException("Kieu khong ho tro: " + t);
        };
    }

    public String typeName() {
        return switch (t) {
            case 'i' -> "int";    case 'l' -> "long";  case 'd' -> "double";
            case 'f' -> "float";  case 's' -> "UTF";   case 'b' -> "boolean";
            case 'y' -> "byte";   case 'h' -> "short"; case 'c' -> "char";
            default  -> "?";
        };
    }

    @Override public String toString() { return typeName() + "(" + v + ")"; }
}
