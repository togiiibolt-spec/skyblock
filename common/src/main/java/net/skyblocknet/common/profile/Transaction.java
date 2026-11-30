package net.skyblocknet.common.profile;
public record Transaction(long time, String kind, long amount, String note) {
    String encode() { return time + "," + kind + "," + amount + "," + note.replace(",", ";").replace("\n", " "); }
    static Transaction decode(String s) { String[] p = s.split(",", 4);
        return new Transaction(Long.parseLong(p[0]), p[1], Long.parseLong(p[2]), p.length > 3 ? p[3] : ""); }
}
