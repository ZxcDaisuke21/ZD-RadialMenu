package radialmenu.zd.client;

 
public final class ShapeHits {

    public static final int PAD = 3;

    private ShapeHits() {
    }



    public static int pick(SectorConfig.CustomCell[] cells, int cx, int cy, int mx, int my) {
        for (int i = cells.length - 1; i >= 0; i--) {
            SectorConfig.CustomCell c = cells[i];
            if (c != null && hit(c, cx + c.dx, cy + c.dy, mx, my)) return i;
        }
        return -1;
    }


    public static boolean hit(SectorConfig.CustomCell c, int px, int py, int mx, int my) {
        if (c == null) return false;
        double cx = px + c.w / 2.0;
        double cy = py + c.h / 2.0;
        double dx = mx - cx;
        double dy = my - cy;

        String shape = c.shape == null ? "rect" : c.shape;
        if ("rect".equals(shape)) {

            return Math.abs(dx) <= c.w / 2.0 + PAD && Math.abs(dy) <= c.h / 2.0 + PAD;
        }


        double r = Math.min(c.w, c.h) / 2.0 + PAD;

        switch (shape) {
            case "disc":

                return dx * dx + dy * dy <= r * r;

            case "diamond":

                return Math.abs(dx) + Math.abs(dy) <= r;

            case "hex": {


                double halfH = r * 0.8660254;
                if (Math.abs(dy) > halfH) return false;
                double w = r - Math.abs(dy) / 1.7320508;
                return Math.abs(dx) <= w;
            }

            case "triangle": {


                if (dy < -r || dy > r) return false;
                return Math.abs(dx) <= dy + r;
            }

            default:
                return Math.abs(dx) <= c.w / 2.0 + PAD && Math.abs(dy) <= c.h / 2.0 + PAD;
        }
    }
}
