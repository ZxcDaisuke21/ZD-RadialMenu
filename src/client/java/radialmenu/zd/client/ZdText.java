package radialmenu.zd.client;

public final class ZdText {
    private ZdText() {
    }



    public static String shorten(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.length() <= 8) return s;
        String cut = s.substring(0, 8);

        if (s.length() > 9 && s.charAt(8) != ' ') {
            int sp = cut.lastIndexOf(' ');
            if (sp > 0) cut = cut.substring(0, sp);
        }
        cut = cut.stripTrailing();
        return cut + "…";
    }
}
