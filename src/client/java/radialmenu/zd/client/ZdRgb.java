package radialmenu.zd.client;

public final class ZdRgb {
    private ZdRgb() {
    }

    public static int hueShift(int argb, float offset) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        float[] hsv = rgbToHsv(r, g, b);
        float h = (hsv[0] + offset) % 1.0f;
        if (h < 0) h += 1.0f;
        int[] rgb = hsvToRgb(h, hsv[1], hsv[2]);
        return (a << 24) | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
    }

    public static int live(int argb) {
        if (!SectorConfig.rgbCycleEnabled || argb == 0) return argb;
        long t = System.currentTimeMillis();
        float speed = SectorConfig.rgbSpeed / 100.0f;
        float offset = (t % 20000L) / 20000.0f * speed;
        return hueShift(argb, offset);
    }

    private static float[] rgbToHsv(int r, int g, int b) {
        float rf = r / 255f, gf = g / 255f, bf = b / 255f;
        float max = Math.max(rf, Math.max(gf, bf));
        float min = Math.min(rf, Math.min(gf, bf));
        float d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == rf) h = ((gf - bf) / d) % 6;
            else if (max == gf) h = (bf - rf) / d + 2;
            else h = (rf - gf) / d + 4;
            h /= 6;
            if (h < 0) h += 1;
        }
        float s = max <= 0 ? 0 : d / max;
        return new float[]{h, s, max};
    }

    private static int[] hsvToRgb(float h, float s, float v) {
        int i = (int) (h * 6) % 6;
        float f = h * 6 - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        float rf, gf, bf;
        switch ((i + 6) % 6) {
            case 0: rf = v; gf = t; bf = p; break;
            case 1: rf = q; gf = v; bf = p; break;
            case 2: rf = p; gf = v; bf = t; break;
            case 3: rf = p; gf = q; bf = v; break;
            case 4: rf = t; gf = p; bf = v; break;
            default: rf = v; gf = p; bf = q; break;
        }
        return new int[]{(int) (rf * 255), (int) (gf * 255), (int) (bf * 255)};
    }
}
