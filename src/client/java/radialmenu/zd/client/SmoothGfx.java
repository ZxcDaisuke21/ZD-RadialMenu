package radialmenu.zd.client;

import net.minecraft.client.gui.DrawContext;





public final class SmoothGfx {
    private SmoothGfx() {
    }

    private static final double PI2 = Math.PI * 2;

    private static final int ALPHA_STEP = 16;

    private static double clamp01(double v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }


    private static int stepAlpha(int baseAlpha, double cov) {
        int a = (int) Math.round(baseAlpha * cov);
        a = (a + ALPHA_STEP / 2) / ALPHA_STEP * ALPHA_STEP;
        if (a <= 0) return 0;
        if (a > 255) a = 255;
        return a;
    }



    private static int[] extent(double c, double r, double a0, double a1, char axis) {
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        int steps = (int) Math.ceil((a1 - a0) / 0.1) + 1;
        for (int s = 0; s <= steps; s++) {
            double a = a0 + (a1 - a0) * s / steps;
            double v = r * (axis == 'y' ? Math.sin(a - Math.PI / 2) : Math.cos(a - Math.PI / 2));
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        return new int[]{(int) Math.floor(c + min - 2), (int) Math.ceil(c + max + 2)};
    }


    public static void ringWedge(DrawContext ctx, double cx, double cy, double rIn, double rOut,
                                 double a0, double a1, int colIn, int colOut) {
        if (rOut <= rIn) return;
        double thickness = rOut - rIn;
        int bands = (int) Math.min(32, Math.max(12, thickness / 2.0));
        int[] lut = new int[bands + 1];
        for (int b = 0; b <= bands; b++) {
            lut[b] = MenuSkin.mixColor(colIn, colOut, (double) b / bands);
        }

        boolean full = (a1 - a0) >= PI2 - 1e-6;


        boolean useCross = !full && (a1 - a0) <= Math.PI + 1e-6;
        double t0 = a0 - Math.PI / 2, t1 = a1 - Math.PI / 2;
        double b0x = Math.cos(t0), b0y = Math.sin(t0);
        double b1x = Math.cos(t1), b1y = Math.sin(t1);

        int xs = (int) Math.floor(cx - rOut - 1), xe = (int) Math.ceil(cx + rOut + 1);
        int ys = (int) Math.floor(cy - rOut - 1), ye = (int) Math.ceil(cy + rOut + 1);
        if (!full) {
            int[] ey = extent(cy, rOut, a0, a1, 'y');
            int[] ex = extent(cx, rOut, a0, a1, 'x');
            ys = Math.max(ys, ey[0]);
            ye = Math.min(ye, ey[1]);
            xs = Math.max(xs, ex[0]);
            xe = Math.min(xe, ex[1]);
        }

        for (int y = ys; y <= ye; y++) {
            double dy = y + 0.5 - cy;
            int runColor = 0;
            int runStart = -1;
            for (int x = xs; x <= xe + 1; x++) {
                int c = 0;
                if (x <= xe) {
                    double dx = x + 0.5 - cx;
                    double dist = Math.sqrt(dx * dx + dy * dy);
                    if (dist <= rOut + 0.5 && dist >= rIn - 0.5) {
                        double cov = clamp01(Math.min(dist - rIn + 0.5, rOut - dist + 0.5));
                        if (cov > 0 && !full) {
                            if (useCross) {
                                cov *= clamp01(Math.min(b0x * dy - b0y * dx + 0.5,
                                        -(b1x * dy - b1y * dx) + 0.5));
                            } else {
                                double ang = MenuSkin.normAngle(dx, dy);
                                cov *= (ang >= a0 && ang <= a1) ? 1.0 : 0.0;
                            }
                        }
                        if (cov > 0) {
                            double tt = clamp01((dist - rIn) / thickness);
                            int idx = (int) Math.min(bands, (int) (tt * bands));
                            int base = lut[idx];
                            int al = stepAlpha((base >>> 24) & 0xFF, cov);
                            if (al > 0) c = (al << 24) | (base & 0xFFFFFF);
                        }
                    }
                }
                if (c != runColor) {
                    if (runColor != 0) ctx.fill(runStart, y, x, y + 1, runColor);
                    runColor = c;
                    runStart = c != 0 ? x : -1;
                }
            }
        }
    }


    public static void pie(DrawContext ctx, double cx, double cy, double r,
                           double a0, double a1, int colIn, int colOut) {
        ringWedge(ctx, cx, cy, 0, r, a0, a1, colIn, colOut);
    }


    public static void disc(DrawContext ctx, double cx, double cy, double r, int color) {
        if (r < 0.5) return;
        int a = (color >>> 24) & 0xFF;
        int rgb = color & 0xFFFFFF;
        int ys = (int) Math.floor(cy - r - 1), ye = (int) Math.ceil(cy + r + 1);
        for (int y = ys; y <= ye; y++) {
            double dy = y + 0.5 - cy;
            double half = Math.sqrt(Math.max(0, r * r - dy * dy));
            if (half <= 0) continue;
            double left = cx - half, right = cx + half;
            int x0 = (int) Math.floor(left - 1), x1 = (int) Math.ceil(right + 1);
            int runColor = 0;
            int runStart = -1;
            for (int x = x0; x <= x1 + 1; x++) {
                int c = 0;
                if (x <= x1) {
                    double cov = clamp01(Math.min(x + 1 - left, right - x));
                    int al = stepAlpha(a, cov);
                    if (al > 0) c = (al << 24) | rgb;
                }
                if (c != runColor) {
                    if (runColor != 0) ctx.fill(runStart, y, x, y + 1, runColor);
                    runColor = c;
                    runStart = c != 0 ? x : -1;
                }
            }
        }
    }


    public static void polygon(DrawContext ctx, double[] xs, double[] ys, int color) {
        int n = Math.min(xs.length, ys.length);
        if (n < 3) return;

        double minY = ys[0], maxY = ys[0];
        for (int i = 1; i < n; i++) {
            minY = Math.min(minY, ys[i]);
            maxY = Math.max(maxY, ys[i]);
        }

        for (int y = (int) Math.floor(minY); y < Math.ceil(maxY); y++) {
            double cy = y + 0.5;
            double minX = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            boolean hit = false;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                double y0 = ys[i], y1 = ys[j];
                if ((y0 <= cy && y1 > cy) || (y1 <= cy && y0 > cy)) {
                    double t = (cy - y0) / (y1 - y0);
                    double x = xs[i] + t * (xs[j] - xs[i]);
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    hit = true;
                }
            }
            if (hit && maxX > minX) {
                ctx.fill((int) Math.round(minX), y, (int) Math.round(maxX), y + 1, color);
            }
        }
    }


    public static void roundedRect(DrawContext ctx, double x0, double y0, double x1, double y1,
                                   double r, int color) {
        if (x1 <= x0 || y1 <= y0) return;
        r = Math.min(r, Math.min(x1 - x0, y1 - y0) / 2);
        int a = (color >>> 24) & 0xFF;
        int rgb = color & 0xFFFFFF;
        int ys = (int) Math.ceil(y0), ye = (int) Math.ceil(y1);
        for (int y = ys; y < ye; y++) {
            double yF = y + 0.5;
            if (yF <= y0 || yF >= y1) continue;
            double leftX = x0, rightX = x1;
            if (yF < y0 + r) {
                double dy = (y0 + r) - yF;
                double inset = r - Math.sqrt(Math.max(0, r * r - dy * dy));
                leftX = x0 + inset;
                rightX = x1 - inset;
            } else if (yF > y1 - r) {
                double dy = yF - (y1 - r);
                double inset = r - Math.sqrt(Math.max(0, r * r - dy * dy));
                leftX = x0 + inset;
                rightX = x1 - inset;
            }

            boolean corner = leftX > x0 + 0.001 || rightX < x1 - 0.001;
            if (!corner) {
                ctx.fill((int) Math.round(leftX), y, (int) Math.round(rightX), y + 1, color);
            } else {
                int xs2 = (int) Math.floor(leftX - 1), xe2 = (int) Math.ceil(rightX + 1);
                int runColor = 0;
                int runStart = -1;
                for (int x = xs2; x <= xe2 + 1; x++) {
                    int c = 0;
                    if (x <= xe2) {
                        double cov = clamp01(Math.min(x + 1 - leftX, rightX - x));
                        int al = stepAlpha(a, cov);
                        if (al > 0) c = (al << 24) | rgb;
                    }
                    if (c != runColor) {
                        if (runColor != 0) ctx.fill(runStart, y, x, y + 1, runColor);
                        runColor = c;
                        runStart = c != 0 ? x : -1;
                    }
                }
            }
        }
    }
}
