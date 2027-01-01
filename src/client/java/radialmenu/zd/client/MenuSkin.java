package radialmenu.zd.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;

public enum MenuSkin {
    CLASSIC("zd.skin.classic") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            double angle = 2 * Math.PI * i / count - Math.PI / 2;
            int size = 24;
            return new int[]{
                    cx + (int) Math.round(radius * Math.cos(angle)) - size / 2,
                    cy + (int) Math.round(radius * Math.sin(angle)) - size / 2,
                    size, size};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            if (SectorConfig.smoothUI) {
                SmoothGfx.roundedRect(ctx, x, y, x + w, y + h, 4, color);
            } else {
                ctx.fill(x, y, x + w, y + h, color);
            }
            drawContour(ctx, OutlineKind.RECT, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            double dx = mx - cx;
            double dy = my - cy;
            if (dx * dx + dy * dy < 30 * 30) return -1;
            double a = normAngle(dx, dy);
            return (int) (a / (2 * Math.PI / count)) % count;
        }
    },
    HEX("zd.skin.hex") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            int r = hexRadius(count, radius);
            double step = 2.0 * r + 4;
            double centerX = cx + (i - (count - 1) / 2.0) * step;
            int h = hexHeight(r);
            return new int[]{(int) Math.round(centerX - r), cy - h / 2, 2 * r, h};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            double cx = x + w / 2.0;
            double cy = y + h / 2.0;
            double r = w / 2.0;
            if (SectorConfig.smoothUI) {
                fillHexSmooth(ctx, cx, cy, r + 2, fadeColor(0xFF000000, i));
                fillHexSmooth(ctx, cx, cy, r, color);
            } else {
                drawHex(ctx, cx, cy, r + 3, fadeColor(0xFF000000, i));
                drawHex(ctx, cx, cy, r, color);
            }
            drawContour(ctx, OutlineKind.HEX, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            int r = hexRadius(count, radius);
            return new int[]{cx, cy + hexHeight(r) / 2 + 12};
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return (w - 80) / 2;
        }
    },
    CUSTOM("zd.skin.custom") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            SectorConfig.CustomCell c = cell(i, count);
            return new int[]{cx + c.dx, cy + c.dy, c.w, c.h};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            SectorConfig.CustomCell c = cell(i, count);
            boolean hover = color == HOVER_MARK;
            int col = fadeColor(ZdRgb.live(c.color), i);

            boolean[][] mask = maskFor(c);
            if (mask != null) {
                drawMask(ctx, c, x, y, w, h, hover, i, mask);
                drawContourMask(ctx, x, y, w, h, mask);
                return;
            }

            String shape = c.shape == null ? "rect" : c.shape;
            double ccx = x + w / 2.0;
            double ccy = y + h / 2.0;
            double r = Math.min(w, h) / 2.0;

            if (SectorConfig.smoothUI) {
                switch (shape) {
                    case "hex" -> {
                        fillHexSmooth(ctx, ccx, ccy, r + 2, fadeColor(0xFF000000, i));
                        fillHexSmooth(ctx, ccx, ccy, r, col);
                        if (hover) fillHexSmooth(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                    }
                    case "disc" -> {
                        SmoothGfx.disc(ctx, ccx, ccy, r + 1, fadeColor(0x30000000, i));
                        SmoothGfx.disc(ctx, ccx, ccy, r, col);
                        if (hover) SmoothGfx.disc(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                    }
                    case "diamond" -> {
                        fillDiamondSmooth(ctx, ccx, ccy, r + 2, fadeColor(0xFFFFFFFF, i));
                        fillDiamondSmooth(ctx, ccx, ccy, r, col);
                        if (hover) fillDiamondSmooth(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                    }
                    case "triangle" -> {
                        fillTriSmooth(ctx, ccx, ccy, r + 2, fadeColor(0xFFFFFFFF, i));
                        fillTriSmooth(ctx, ccx, ccy, r, col);
                        if (hover) fillTriSmooth(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                    }
                    default -> {
                        SmoothGfx.roundedRect(ctx, x, y, x + w, y + h, 4, fadeColor(0xFF000000, i));
                        SmoothGfx.roundedRect(ctx, x + 1.5, y + 1.5, x + w - 1.5, y + h - 1.5, 3, col);
                        if (hover) {
                            SmoothGfx.roundedRect(ctx, x + 1.5, y + 1.5, x + w - 1.5, y + h - 1.5, 3,
                                    withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                        }
                    }
                }
            } else {
                switch (shape) {
                    case "hex" -> {
                        drawHex(ctx, ccx, ccy, r + 2, fadeColor(0xFF000000, i));
                        drawHex(ctx, ccx, ccy, r, col);
                        if (hover) drawHex(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                    }
                    case "disc" -> {
                        drawDisc(ctx, ccx, ccy, r + 1, fadeColor(0x30000000, i));
                        drawDisc(ctx, ccx, ccy, r, col);
                        if (hover) drawDisc(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                    }
                    case "diamond" -> {
                        drawDiamond(ctx, ccx, ccy, r + 2, fadeColor(0xFFFFFFFF, i));
                        drawDiamond(ctx, ccx, ccy, r, col);
                        if (hover) drawDiamond(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                    }
                    case "triangle" -> {
                        drawTriangle(ctx, ccx, ccy, r + 2, fadeColor(0xFFFFFFFF, i));
                        drawTriangle(ctx, ccx, ccy, r, col);
                        if (hover) drawTriangle(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                    }
                    default -> {
                        ctx.fill(x, y, x + w, y + h, col);
                        if (hover) ctx.fill(x, y, x + w, y + h, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                    }
                }
            }

            OutlineKind kind = switch (shape) {
                case "hex" -> OutlineKind.HEX;
                case "disc" -> OutlineKind.DISC;
                case "diamond" -> OutlineKind.DIAMOND;
                case "triangle" -> OutlineKind.TRI;
                default -> OutlineKind.RECT;
            };
            drawContour(ctx, kind, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            for (int i = count - 1; i >= 0; i--) {
                SectorConfig.CustomCell c = cell(i, count);
                int px = cx + c.dx;
                int py = cy + c.dy;
                boolean[][] mask = maskFor(c);
                if (mask != null) {
                    if (hitMask(mask, c.w, c.h, px, py, mx, my)) return i;
                    continue;
                }
                if (ShapeHits.hit(c, px, py, mx, my)) return i;
            }
            return -1;
        }
    },
    RING("zd.skin.ring") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            double angle = 2 * Math.PI * i / count - Math.PI / 2;
            int size = 26;
            return new int[]{
                    cx + (int) Math.round(radius * Math.cos(angle)) - size / 2,
                    cy + (int) Math.round(radius * Math.sin(angle)) - size / 2,
                    size, size};
        }

        @Override
        public void drawBackground(DrawContext ctx, int count, int cx, int cy, int radius) {
            if (SectorConfig.smoothUI) {
                SmoothGfx.disc(ctx, cx, cy, radius - 22, fadeColor(0xE01C1C1C, 0));
            } else {
                drawDisc(ctx, cx, cy, radius - 22, fadeColor(0xE01C1C1C, 0));
            }
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int r = w / 2;
            if (SectorConfig.smoothUI) {
                SmoothGfx.disc(ctx, x + r, y + h / 2.0, r + 1, fadeColor(0xFF000000, i));
                SmoothGfx.disc(ctx, x + r, y + h / 2.0, r, color);
            } else {
                drawDisc(ctx, x + r, y + h / 2, r + 1, fadeColor(0xFF000000, i));
                drawDisc(ctx, x + r, y + h / 2, r, color);
            }
            drawContour(ctx, OutlineKind.DISC, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            double dx = mx - cx;
            double dy = my - cy;
            if (dx * dx + dy * dy < 30 * 30) return -1;
            double a = normAngle(dx, dy);
            return (int) (a / (2 * Math.PI / count)) % count;
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            return new int[]{cx, cy - 4};
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return Math.max(85, count * 9);
        }
    },
    BUBBLES("zd.skin.bubbles") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            double angle = 2 * Math.PI * i / count - Math.PI / 2;
            int size = 40;
            return new int[]{
                    cx + (int) Math.round(radius * Math.cos(angle)) - size / 2,
                    cy + (int) Math.round(radius * Math.sin(angle)) - size / 2,
                    size, size};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int r = w / 2;
            int bx = x + r;
            int by = y + h / 2;
            if (SectorConfig.smoothUI) {
                SmoothGfx.disc(ctx, bx, by, r + 1, fadeColor(0x30000000, i));
                SmoothGfx.disc(ctx, bx, by, r, color);
                if (color == HOVER_MARK) {
                    SmoothGfx.disc(ctx, bx, by, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                }
            } else {
                drawDisc(ctx, bx, by, r + 1, fadeColor(0x30000000, i));
                drawDisc(ctx, bx, by, r, color);
                if (color == HOVER_MARK) {
                    drawDisc(ctx, bx, by, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                }
            }
            drawContour(ctx, OutlineKind.DISC, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            for (int i = 0; i < count; i++) {
                int[] p = sectorTopLeft(i, count, cx, cy, radius);
                int dx = mx - (p[0] + p[2] / 2);
                int dy = my - (p[1] + p[3] / 2);
                int r = p[2] / 2;
                if (dx * dx + dy * dy <= r * r) return i;
            }
            return -1;
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return 75;
        }
    },
    ROMB("zd.skin.romb") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            double angle = 2 * Math.PI * i / count - Math.PI / 2;
            int size = 36;
            return new int[]{
                    cx + (int) Math.round(radius * Math.cos(angle)) - size / 2,
                    cy + (int) Math.round(radius * Math.sin(angle)) - size / 2,
                    size, size};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            double ccx = x + w / 2.0;
            double ccy = y + h / 2.0;
            double r = Math.min(w, h) / 2.0;
            if (SectorConfig.smoothUI) {
                fillDiamondSmooth(ctx, ccx, ccy, r + 1, fadeColor(0xFFFFFFFF, i));
                fillDiamondSmooth(ctx, ccx, ccy, r, color);
            } else {
                drawDiamond(ctx, ccx, ccy, r + 1, fadeColor(0xFFFFFFFF, i));
                drawDiamond(ctx, ccx, ccy, r, color);
            }
            if (color == HOVER_MARK) {
                if (SectorConfig.smoothUI) {
                    fillDiamondSmooth(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                } else {
                    drawDiamond(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                }
            }
            drawContour(ctx, OutlineKind.DIAMOND, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }
    },
    TRI("zd.skin.tri") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            double angle = 2 * Math.PI * i / count - Math.PI / 2;
            int size = 40;
            return new int[]{
                    cx + (int) Math.round(radius * Math.cos(angle)) - size / 2,
                    cy + (int) Math.round(radius * Math.sin(angle)) - size / 2,
                    size, size};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            double ccx = x + w / 2.0;
            double ccy = y + h / 2.0;
            double r = Math.min(w, h) / 2.0;
            if (SectorConfig.smoothUI) {
                fillTriSmooth(ctx, ccx, ccy, r + 2, fadeColor(0xFFFFFFFF, i));
                fillTriSmooth(ctx, ccx, ccy, r, color);
            } else {
                drawTriangle(ctx, ccx, ccy, r + 2, fadeColor(0xFFFFFFFF, i));
                drawTriangle(ctx, ccx, ccy, r, color);
            }
            if (color == HOVER_MARK) {
                if (SectorConfig.smoothUI) {
                    fillTriSmooth(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                } else {
                    drawTriangle(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                }
            }
            drawContour(ctx, OutlineKind.TRI, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }
    },
    DONUT("zd.skin.donut") {
        static final int SEG_COLOR = 0xC81C1C1C;
        static final int SEG_HOVER = 0xFF4A4A4A;

        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            int rIn = innerRadius(radius);
            int rOut = outerRadius(count, radius);
            int rMid = midRadius(rIn, rOut);
            double rr = inSubmenu ? (rMid + rOut) / 2.0 : (rIn + rOut) / 2.0;
            double theta = (i + 0.5) * 2 * Math.PI / count - Math.PI / 2;
            int px = cx + (int) Math.round(rr * Math.cos(theta));
            int py = cy + (int) Math.round(rr * Math.sin(theta));
            return new int[]{px - 8, py - 8, 16, 16};
        }

        @Override
        public void drawAt(DrawContext ctx, int i, int count, int cx, int cy, int radius, int color) {
            int rIn = innerRadius(radius);
            int rOut = outerRadius(count, radius);
            double step = 2 * Math.PI / count;
            double gap = count > 1 ? 0.05 : 0;
            double a0 = i * step + gap / 2;
            double a1 = (i + 1) * step - gap / 2;
            int lo = inSubmenu ? midRadius(rIn, rOut) : rIn;

            if (color == HOVER_MARK) {
                if (SectorConfig.smoothUI) {
                    SmoothGfx.ringWedge(ctx, cx, cy, lo, rOut, a0, a1,
                            withAlpha(SEG_HOVER, hoverAlpha(0xFF, i)),
                            withAlpha(SEG_HOVER, hoverAlpha(0xFF, i)));
                } else {
                    drawWedge(ctx, cx, cy, lo, rOut, a0, a1,
                            withAlpha(SEG_HOVER, hoverAlpha(0xFF, i)));
                }
                drawRingContour(ctx, cx, cy, lo, rOut, a0, a1);
                return;
            }

            int[] grad = wheelGradient(i, count, rIn, rOut, lo);
            if (grad != null) {
                drawWedgeGradient(ctx, cx, cy, lo, rOut, a0, a1,
                        fadeColor(grad[0], i), fadeColor(grad[1], i));
            } else if (SectorConfig.smoothUI) {
                SmoothGfx.ringWedge(ctx, cx, cy, lo, rOut, a0, a1,
                        fadeColor(SEG_COLOR, i), fadeColor(SEG_COLOR, i));
            } else {
                drawWedge(ctx, cx, cy, lo, rOut, a0, a1, fadeColor(SEG_COLOR, i));
            }
            drawRingContour(ctx, cx, cy, lo, rOut, a0, a1);
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            double dx = mx - cx;
            double dy = my - cy;
            double d2 = dx * dx + dy * dy;
            int rIn = innerRadius(radius);
            int rOut = outerRadius(count, radius);
            int rMid = midRadius(rIn, rOut);
            if (inSubmenu) {
                if (d2 < (double) rMid * rMid || d2 > (double) rOut * rOut) return -1;
            } else {
                if (d2 < (double) rIn * rIn || d2 > (double) rOut * rOut) return -1;
            }
            return wedgeIndex(dx, dy, count);
        }

        @Override
        public boolean hasOuterRing() {
            return true;
        }

        @Override
        public int pickOuterIndex(int mx, int my, int count, int cx, int cy, int radius) {
            double dx = mx - cx;
            double dy = my - cy;
            double d2 = dx * dx + dy * dy;
            int rIn = innerRadius(radius);
            int rOut = outerRadius(count, radius);
            int rMid = midRadius(rIn, rOut);
            if (d2 < (double) rIn * rIn || d2 >= (double) rMid * rMid) return -1;
            return wedgeIndex(dx, dy, count);
        }

        @Override
        public void drawOuter(DrawContext ctx, int i, int count, int cx, int cy, int radius,
                              boolean hover, ItemStack icon) {
            int rIn = innerRadius(radius);
            int rOut = outerRadius(count, radius);
            int rMid = midRadius(rIn, rOut);
            double step = 2 * Math.PI / count;
            double gap = count > 1 ? 0.05 : 0;
            double a0 = i * step + gap / 2;
            double a1 = (i + 1) * step - gap / 2;
            int col = fadeColor(PALETTE[i % PALETTE.length], i);
            if (SectorConfig.smoothUI) {
                SmoothGfx.ringWedge(ctx, cx, cy, rIn, rMid, a0, a1, col, col);
                if (hover) {
                    int ov = withAlpha(0xFFFFFF, hoverAlpha(0x40, i));
                    SmoothGfx.ringWedge(ctx, cx, cy, rIn, rMid, a0, a1, ov, ov);
                }
            } else {
                drawWedge(ctx, cx, cy, rIn, rMid, a0, a1, col);
                if (hover) {
                    drawWedge(ctx, cx, cy, rIn, rMid, a0, a1, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                }
            }
            if (icon != null && !icon.isEmpty()) {
                double rr = (rIn + rMid) / 2.0;
                double theta = (i + 0.5) * 2 * Math.PI / count - Math.PI / 2;
                int px = cx + (int) Math.round(rr * Math.cos(theta));
                int py = cy + (int) Math.round(rr * Math.sin(theta));
                ctx.drawItem(icon, px - 8, py - 8);
            }
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            return new int[]{cx, cy - 4};
        }

        @Override
        public int labelColor() {
            return 0xFFFF5555;
        }

        @Override
        public int accentColor() {
            return 0xFF3BC46B;
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return Math.max(70, Math.min(Math.min(w, h) / 2 - 40, 110));
        }
    },
    NEON("zd.skin.neon") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            double angle = 2 * Math.PI * i / count - Math.PI / 2;
            int size = 34;
            return new int[]{
                    cx + (int) Math.round(radius * Math.cos(angle)) - size / 2,
                    cy + (int) Math.round(radius * Math.sin(angle)) - size / 2,
                    size, size};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int r = w / 2;
            int bx = x + r;
            int by = y + h / 2;
            int rgb = ZdRgb.live(PALETTE[i % PALETTE.length] & 0xFFFFFF);
            if (SectorConfig.smoothUI) {
                SmoothGfx.disc(ctx, bx, by, r + 3, fadeColor(withAlpha(rgb, 0x35), i));
                SmoothGfx.disc(ctx, bx, by, r, fadeColor(withAlpha(rgb, 0xFF), i));
                SmoothGfx.disc(ctx, bx, by, r - 3, fadeColor(0xE0101418, i));
                if (color == HOVER_MARK) {
                    SmoothGfx.disc(ctx, bx, by, r + 2, withAlpha(rgb, hoverAlpha(0x55, i)));
                    SmoothGfx.disc(ctx, bx, by, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                }
            } else {
                drawDisc(ctx, bx, by, r + 3, fadeColor(withAlpha(rgb, 0x35), i));
                drawDisc(ctx, bx, by, r, fadeColor(withAlpha(rgb, 0xFF), i));
                drawDisc(ctx, bx, by, r - 3, fadeColor(0xE0101418, i));
                if (color == HOVER_MARK) {
                    drawDisc(ctx, bx, by, r + 2, withAlpha(rgb, hoverAlpha(0x55, i)));
                    drawDisc(ctx, bx, by, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                }
            }
            drawContour(ctx, OutlineKind.DISC, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return 80;
        }
    },
    PIXEL("zd.skin.pixel") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            double angle = 2 * Math.PI * i / count - Math.PI / 2;
            int size = 30;
            return new int[]{
                    cx + (int) Math.round(radius * Math.cos(angle)) - size / 2,
                    cy + (int) Math.round(radius * Math.sin(angle)) - size / 2,
                    size, size};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int rgb = ZdRgb.live(PALETTE[i % PALETTE.length] & 0xFFFFFF);
            if (SectorConfig.smoothUI) {
                SmoothGfx.roundedRect(ctx, x, y, x + w, y + h, 4, fadeColor(0xFF101018, i));
                SmoothGfx.roundedRect(ctx, x + 2, y + 2, x + w - 2, y + h - 2, 3,
                        fadeColor(withAlpha(rgb, 0xC0), i));
                if (color == HOVER_MARK) {
                    SmoothGfx.roundedRect(ctx, x + 2, y + 2, x + w - 2, y + h - 2, 3,
                            withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                }
            } else {
                ctx.fill(x, y, x + w, y + h, fadeColor(0xFF101018, i));
                ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, fadeColor(withAlpha(rgb, 0xC0), i));
                ctx.fill(x + 2, y + 2, x + w - 2, y + 4, fadeColor(withAlpha(0xFFFFFF, 0x45), i));
                ctx.fill(x + 2, y + 2, x + 4, y + h - 2, fadeColor(withAlpha(0xFFFFFF, 0x45), i));
                ctx.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, fadeColor(withAlpha(0x000000, 0x60), i));
                ctx.fill(x + w - 4, y + 2, x + w - 2, y + h - 2, fadeColor(withAlpha(0x000000, 0x60), i));
                if (color == HOVER_MARK) {
                    ctx.fill(x, y, x + w, y + h, withAlpha(0xFFFFFF, hoverAlpha(0x40, i)));
                }
            }
            drawContour(ctx, OutlineKind.RECT, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return 75;
        }
    },
    GTA("zd.skin.gta") {
        static final int GTA_BLUE = 0xFF3FA0D8;
        static final int SEG_ARGB = 0xB0141820;

        static int gtaInner(int radius) {
            return Math.max(30, (int) (radius * 0.30));
        }

        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            double theta = (i + 0.5) * 2 * Math.PI / count - Math.PI / 2;
            int rr = radius - 24;
            int px = cx + (int) Math.round(rr * Math.cos(theta));
            int py = cy + (int) Math.round(rr * Math.sin(theta));
            return new int[]{px - 10, py - 10, 20, 20};
        }

        static void outline(DrawContext ctx, int cx, int cy, int rIn, int rOut,
                            double a0, double a1, int color) {
            SmoothGfx.ringWedge(ctx, cx, cy, rOut - 1, rOut + 1, a0, a1, color, color);
            SmoothGfx.ringWedge(ctx, cx, cy, rIn - 1, rIn, a0, a1, color, color);
            SmoothGfx.ringWedge(ctx, cx, cy, rIn, rOut, a0, a0 + 0.02, color, color);
            SmoothGfx.ringWedge(ctx, cx, cy, rIn, rOut, a1 - 0.02, a1, color, color);
        }

        @Override
        public void drawAt(DrawContext ctx, int i, int count, int cx, int cy, int radius, int color) {
            int rIn = gtaInner(radius);
            int rOut = radius;
            double step = 2 * Math.PI / count;
            double gap = count > 1 ? 0.05 : 0;
            double a0 = i * step + gap / 2;
            double a1 = (i + 1) * step - gap / 2;
            boolean hover = color == HOVER_MARK;

            if (!SectorConfig.smoothUI) {
                if (hover) {
                    int fill = withAlpha(GTA_BLUE, hoverAlpha(0x80, i));
                    drawWedge(ctx, cx, cy, rIn, rOut, a0, a1, fill);
                    drawWedge(ctx, cx, cy, rOut - 4, rOut + 1, a0, a1,
                            withAlpha(GTA_BLUE, hoverAlpha(0xE0, i)));
                    return;
                }
                if (animActive()) {
                    drawWedge(ctx, cx, cy, rIn, rOut, a0, a1, fadeColor(0x1EFFFFFF, i));
                    return;
                }
                Runs r = runsFor("GTA|" + cx + "|" + cy + "|" + rIn + "|" + rOut + "|" + i + "|" + count,
                        () -> {
                            ArrayList<int[]> ops = new ArrayList<>();
                            annulusOps(cx, cy, rIn, rOut, a0, a1, 0x1EFFFFFF, ops);
                            return ops;
                        });
                replay(ctx, r.ops);
                return;
            }

            int fill = fadeColor(SEG_ARGB, i);
            if (hover || animActive()) {
                SmoothGfx.ringWedge(ctx, cx, cy, rIn, rOut, a0, a1, fill, fill);
                outline(ctx, cx, cy, rIn, rOut, a0, a1, fadeColor(0x90FFFFFF, i));
            } else {
                Runs r = runsFor("GTA6|" + cx + "|" + cy + "|" + rIn + "|" + rOut + "|" + i + "|" + count,
                        () -> {
                            ArrayList<int[]> ops = new ArrayList<>();
                            annulusOps(cx, cy, rIn, rOut, a0, a1, SEG_ARGB, ops);
                            return ops;
                        });
                replay(ctx, r.ops);
                replayGtaOutline(ctx, cx, cy, rIn, rOut, a0, a1, 0x90FFFFFF);
            }

            if (hover) {
                float hp = hoverProgress(i);
                int tint = MenuSkin.hoverTint();
                int colIn = withAlpha(tint, (int) (0x28 * hp));
                int colOut = withAlpha(mixColor(tint, 0xFFFFFFFF, 0.45), (int) (0xD8 * hp));
                SmoothGfx.ringWedge(ctx, cx, cy, rIn, rOut, a0, a1, colIn, colOut);
                replayGtaOutline(ctx, cx, cy, rIn, rOut, a0, a1, withAlpha(0xFFFFFF, (int) (0xE8 * hp)));
            }
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
        }

        @Override
        public void drawBackground(DrawContext ctx, int count, int cx, int cy, int radius) {
            int rIn = gtaInner(radius);
            if (SectorConfig.smoothUI) {
                SmoothGfx.pie(ctx, cx, cy, rIn - 1, 0, 2 * Math.PI,
                        fadeColor(0x5A3A4046, 0), fadeColor(0xB60D0F12, 0));
                SmoothGfx.ringWedge(ctx, cx, cy, rIn - 2, rIn - 1, 0, 2 * Math.PI,
                        fadeColor(0x40FFFFFF, 0), fadeColor(0x40FFFFFF, 0));
            } else {
                drawWedge(ctx, cx, cy, radius - 1, radius + 1, 0, 2 * Math.PI, fadeColor(0x60FFFFFF, 0));
            }
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            double dx = mx - cx;
            double dy = my - cy;
            double d2 = dx * dx + dy * dy;
            int rIn = gtaInner(radius);
            if (d2 < (double) rIn * rIn || d2 > (double) radius * radius) return -1;
            return wedgeIndex(dx, dy, count);
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            return new int[]{cx, cy - 6};
        }

        @Override
        public int labelColor() {
            return 0xFFFFFFFF;
        }

        @Override
        public String displayNameKey() {
            return SectorConfig.smoothUI ? "zd.skin.gta6" : label;
        }

        @Override
        public int accentColor() {
            return GTA_BLUE;
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return Math.max(70, Math.min(Math.min(w, h) / 2 - 40, 110));
        }

    },
    GRID("zd.skin.grid") {
        static int[] gridGeom(int count, int cx, int cy, int radius) {
            int cols = count <= 4 ? 2 : (count <= 9 ? 3 : 4);
            int rows = (count + cols - 1) / cols;
            int cell = Math.max(34, Math.min(64, radius * 2 / Math.max(cols, rows)));
            int gap = 8;
            int totalW = cols * cell + (cols - 1) * gap;
            int totalH = rows * cell + (rows - 1) * gap;
            return new int[]{cell, gap, cols, rows, cx - totalW / 2, cy - totalH / 2, totalW, totalH};
        }

        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            int[] g = gridGeom(count, cx, cy, radius);
            int col = i % g[2];
            int row = i / g[2];
            return new int[]{g[4] + col * (g[0] + g[1]), g[5] + row * (g[0] + g[1]), g[0], g[0]};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int rgb = ZdRgb.live(PALETTE[i % PALETTE.length] & 0xFFFFFF);
            if (SectorConfig.smoothUI) {
                SmoothGfx.roundedRect(ctx, x, y, x + w, y + h, 5, fadeColor(0xFF101418, i));
                SmoothGfx.roundedRect(ctx, x + 2, y + 2, x + w - 2, y + h - 2, 4,
                        fadeColor(withAlpha(rgb, 0xC8), i));
                if (color == HOVER_MARK) {
                    SmoothGfx.roundedRect(ctx, x + 2, y + 2, x + w - 2, y + h - 2, 4,
                            withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            } else {
                ctx.fill(x, y, x + w, y + h, fadeColor(0xFF101418, i));
                ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, fadeColor(withAlpha(rgb, 0xC8), i));
                if (color == HOVER_MARK) {
                    ctx.fill(x, y, x + w, y + h, withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            }
            drawContour(ctx, OutlineKind.RECT, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            int[] g = gridGeom(count, cx, cy, radius);
            return new int[]{cx, g[5] + g[7] + 14};
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            int cols = count <= 4 ? 2 : (count <= 9 ? 3 : 4);
            return Math.max(45, w / (cols * 2 + 1));
        }
    },
        BAR("zd.skin.bar") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            int gap = 8;
            int availW = Math.max(80, cx * 2 - 24);
            int cellW = Math.max(20, (availW - (count - 1) * gap) / Math.max(1, count));
            int offsetY = Math.max(20, Math.min(radius, (int) (cy * 0.5)));
            int availH = Math.max(20, cy - offsetY);
            int cell = Math.min(64, Math.min(cellW, availH));
            int totalW = count * cell + (count - 1) * gap;
            int x0 = cx - totalW / 2;
            return new int[]{x0 + i * (cell + gap), cy + offsetY, cell, cell};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int rgb = ZdRgb.live(PALETTE[i % PALETTE.length] & 0xFFFFFF);
            if (SectorConfig.smoothUI) {
                SmoothGfx.roundedRect(ctx, x, y, x + w, y + h, 6, fadeColor(0xFF101418, i));
                SmoothGfx.roundedRect(ctx, x + 2, y + 2, x + w - 2, y + h - 2, 5,
                        fadeColor(withAlpha(rgb, 0xC0), i));
                if (color == HOVER_MARK) {
                    SmoothGfx.roundedRect(ctx, x + 2, y + 2, x + w - 2, y + h - 2, 5,
                            withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            } else {
                ctx.fill(x, y, x + w, y + h, fadeColor(0xFF101418, i));
                ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, fadeColor(withAlpha(rgb, 0xC0), i));
                if (color == HOVER_MARK) {
                    ctx.fill(x, y, x + w, y + h, withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            }
            drawContour(ctx, OutlineKind.RECT, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            int[] p = sectorTopLeft(0, count, cx, cy, radius);
            return new int[]{cx, p[1] - 14};
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return Math.max(40, Math.min(80, (w - 40) / 2));
        }
    },
    FAN("zd.skin.fan") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            int size = Math.max(30, Math.min(46, radius / 2));
            double pivotY = cy + radius * 0.9;
            double t0 = Math.PI + Math.PI * 0.15;
            double t1 = 2 * Math.PI - Math.PI * 0.15;
            double theta = count == 1 ? (t0 + t1) / 2
                    : t0 + (t1 - t0) * i / (double) (count - 1);
            int px = cx + (int) Math.round(radius * Math.cos(theta));
            int py = (int) Math.round(pivotY + radius * Math.sin(theta));
            return new int[]{px - size / 2, py - size / 2, size, size};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int rgb = ZdRgb.live(PALETTE[i % PALETTE.length] & 0xFFFFFF);
            if (SectorConfig.smoothUI) {
                SmoothGfx.roundedRect(ctx, x, y, x + w, y + h, 6, fadeColor(0xFF000000, i));
                SmoothGfx.roundedRect(ctx, x + 1.5, y + 1.5, x + w - 1.5, y + h - 1.5, 5,
                        fadeColor(withAlpha(rgb, 0xB8), i));
                if (color == HOVER_MARK) {
                    SmoothGfx.roundedRect(ctx, x + 1.5, y + 1.5, x + w - 1.5, y + h - 1.5, 5,
                            withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            } else {
                ctx.fill(x, y, x + w, y + h, fadeColor(0xFF000000, i));
                ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, fadeColor(withAlpha(rgb, 0xB8), i));
                if (color == HOVER_MARK) {
                    ctx.fill(x, y, x + w, y + h, withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            }
            drawContour(ctx, OutlineKind.RECT, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            return new int[]{cx, cy - radius - 6};
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return Math.max(60, Math.min(w / 2 - 30, h / 2 + 20));
        }
    },
    DUAL("zd.skin.dual") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            int outer = Math.max(3, count - count / 2);
            int inner = count - outer;
            int size = 28;
            if (i < outer) {
                double angle = 2 * Math.PI * i / outer - Math.PI / 2;
                return new int[]{
                        cx + (int) Math.round(radius * Math.cos(angle)) - size / 2,
                        cy + (int) Math.round(radius * Math.sin(angle)) - size / 2,
                        size, size};
            }
            int j = i - outer;
            double angle = 2 * Math.PI * j / Math.max(1, inner) - Math.PI / 2
                    + Math.PI / Math.max(1, inner);
            int r = (int) Math.max(34, radius * 0.55);
            return new int[]{
                    cx + (int) Math.round(r * Math.cos(angle)) - size / 2,
                    cy + (int) Math.round(r * Math.sin(angle)) - size / 2,
                    size, size};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int r = w / 2;
            int bx = x + r;
            int by = y + h / 2;
            int rgb = ZdRgb.live(PALETTE[i % PALETTE.length] & 0xFFFFFF);
            if (SectorConfig.smoothUI) {
                SmoothGfx.disc(ctx, bx, by, r + 1, fadeColor(0x30000000, i));
                SmoothGfx.disc(ctx, bx, by, r, fadeColor(withAlpha(rgb, 0xE0), i));
                SmoothGfx.disc(ctx, bx, by, r - 3, fadeColor(0xE0101418, i));
                if (color == HOVER_MARK) {
                    SmoothGfx.disc(ctx, bx, by, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                }
            } else {
                drawDisc(ctx, bx, by, r + 1, fadeColor(0x30000000, i));
                drawDisc(ctx, bx, by, r, fadeColor(withAlpha(rgb, 0xE0), i));
                drawDisc(ctx, bx, by, r - 3, fadeColor(0xE0101418, i));
                if (color == HOVER_MARK) {
                    drawDisc(ctx, bx, by, r, withAlpha(0xFFFFFF, hoverAlpha(0x50, i)));
                }
            }
            drawContour(ctx, OutlineKind.DISC, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return Math.max(75, Math.min(Math.min(w, h) / 2 - 40, 110));
        }
    },
    LIST("zd.skin.list") {
        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            int gap = 6;
            int maxW = Math.max(90, Math.min(170, radius + 60));
            int availW = Math.max(60, cx - 40);
            int w = Math.min(maxW, availW);
            int maxTotalH = Math.max(60, cy * 2 - 24);
            int h = Math.max(12, Math.min(34, (maxTotalH - (count - 1) * gap) / Math.max(1, count)));
            int totalH = count * h + (count - 1) * gap;
            int y0 = cy - totalH / 2;
            return new int[]{cx + 30, y0 + i * (h + gap), w, h};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            int rgb = ZdRgb.live(PALETTE[i % PALETTE.length] & 0xFFFFFF);
            if (SectorConfig.smoothUI) {
                SmoothGfx.roundedRect(ctx, x, y, x + w, y + h, 4, fadeColor(0xFF101418, i));
                SmoothGfx.roundedRect(ctx, x + 2, y + 2, x + w - 2, y + h - 2, 3,
                        fadeColor(withAlpha(rgb, 0xA8), i));
                if (color == HOVER_MARK) {
                    SmoothGfx.roundedRect(ctx, x + 2, y + 2, x + w - 2, y + h - 2, 3,
                            withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            } else {
                ctx.fill(x, y, x + w, y + h, fadeColor(0xFF101418, i));
                ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, fadeColor(withAlpha(rgb, 0xA8), i));
                if (color == HOVER_MARK) {
                    ctx.fill(x, y, x + w, y + h, withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            }
            drawContour(ctx, OutlineKind.RECT, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            return new int[]{cx, cy - radius - 6};
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return Math.max(55, Math.min(90, h / 3));
        }
    },
    MOSAIC("zd.skin.mosaic") {
        static int[] mosaicGeom(int count, int cx, int cy, int radius) {
            int cols = count <= 2 ? Math.max(1, count) : (count <= 9 ? 3 : 4);
            int r = hexRadius(cols, radius);
            int step = 2 * r + 4;
            int rowH = Math.max(14, (int) Math.round(hexHeight(r) * 0.78));
            int rows = (count + cols - 1) / cols;
            int totalH = rows * rowH;
            return new int[]{r, step, rowH, cols, rows, cx, cy - totalH / 2 + rowH / 2, totalH};
        }

        @Override
        public int[] sectorTopLeft(int i, int count, int cx, int cy, int radius) {
            int[] g = mosaicGeom(count, cx, cy, radius);
            int col = i % g[3];
            int row = i / g[3];
            int xoff = (row % 2 == 1 && g[3] > 1) ? (g[0] + 2) : 0;
            int x = cx - g[3] * g[1] / 2 + col * g[1] + xoff;
            int y = g[6] + row * g[2];
            int h = hexHeight(g[0]);
            return new int[]{x - g[0], y - h / 2, 2 * g[0], h};
        }

        @Override
        public void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color) {
            double ccx = x + w / 2.0;
            double ccy = y + h / 2.0;
            double r = w / 2.0;
            int rgb = ZdRgb.live(PALETTE[i % PALETTE.length] & 0xFFFFFF);
            if (SectorConfig.smoothUI) {
                fillHexSmooth(ctx, ccx, ccy, r + 2, fadeColor(0xFF000000, i));
                fillHexSmooth(ctx, ccx, ccy, r, fadeColor(withAlpha(rgb, 0xD0), i));
                if (color == HOVER_MARK) {
                    fillHexSmooth(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            } else {
                drawHex(ctx, ccx, ccy, r + 3, fadeColor(0xFF000000, i));
                drawHex(ctx, ccx, ccy, r, fadeColor(withAlpha(rgb, 0xD0), i));
                if (color == HOVER_MARK) {
                    drawHex(ctx, ccx, ccy, r, withAlpha(0xFFFFFF, hoverAlpha(0x45, i)));
                }
            }
            drawContour(ctx, OutlineKind.HEX, x, y, w, h);
        }

        @Override
        public int pickIndex(int mx, int my, int count, int cx, int cy, int radius) {
            return boxPick(mx, my, count, cx, cy, radius);
        }

        @Override
        public int[] infoPos(int count, int cx, int cy, int radius) {
            int[] g = mosaicGeom(count, cx, cy, radius);
            return new int[]{cx, g[6] + g[7] / 2 + 12};
        }

        @Override
        public int layoutRadius(int count, int w, int h) {
            return (w - 80) / 2;
        }
    };

    public static final int HOVER_MARK = 0x80FFFFFF;

    public static final int TINT_COMMAND = 0xFF3FA0D8;
    public static final int TINT_SUBMENU = 0xFF3BC46B;
    public static final int TINT_KEY = 0xFFFF5555;

    public static String hoverSectorType = "command";

    public static long openStartMs = 0L;
    public static long closeStartMs = 0L;

    private static int hoverIndexPrev = -1;
    private static int hoverIndexOld = -1;
    private static long hoverStartMs = 0L;

    public static final int[] PALETTE = {
            0xFF4FA3E3, 0xFF3BC46B, 0xFFFF8A2A, 0xFFE8434F,
            0xFF9B59D0, 0xFF39C2D7, 0xFFF2C12E, 0xFF5B6B8C
    };

    public static final int[] SWATCHES = {
            0x60808080, 0x40202020, 0xC81C1C1C, 0x80FFFFFF,
            0xFFFF5555, 0xFFE8434F, 0xFFFF8A2A, 0xFFF2C12E,
            0xFF3BC46B, 0xFF39C2D7, 0xFF4FA3E3, 0xFF9B59D0
    };

    public static boolean inSubmenu = false;
    public static boolean compactOuter = false;

    public final String label;

    MenuSkin(String label) {
        this.label = label;
    }

    private static final class Runs {
        final ArrayList<int[]> ops;
        Runs(ArrayList<int[]> ops) {
            this.ops = ops;
        }
    }

    private static final LinkedHashMap<String, Runs> RUNS_CACHE = new LinkedHashMap<>(64, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Runs> eldest) {
            return size() > 64;
        }
    };

    private static Runs runsFor(String key, Supplier<ArrayList<int[]>> build) {
        if (SectorConfig.rgbCycleEnabled) {
            return new Runs(build.get());
        }
        Runs r = RUNS_CACHE.get(key);
        if (r == null) {
            r = new Runs(build.get());
            RUNS_CACHE.put(key, r);
        }
        return r;
    }

    static int gradientSteps() {
        if (SectorConfig.lowPowerMode) return 4;
        switch (SectorConfig.gradientQuality) {
            case 0: return 8;
            case 2: return 32;
            default: return 16;
        }
    }

    static boolean animActive() {
        return SectorConfig.animationsEnabled && openStartMs != 0L
                && System.currentTimeMillis() - openStartMs < speedMs(250);
    }

    private static void replay(DrawContext ctx, ArrayList<int[]> ops) {
        for (int[] o : ops) {
            ctx.fill(o[0], o[1], o[2], o[1] + 1, o[3]);
        }
    }

    private static void replayColor(DrawContext ctx, ArrayList<int[]> ops, int color) {
        for (int[] o : ops) {
            ctx.fill(o[0], o[1], o[2], o[1] + 1, color);
        }
    }

    private static void addOp(ArrayList<int[]> ops, int x, int y, int color) {
        if (color == 0) return;
        if (!ops.isEmpty()) {
            int[] last = ops.get(ops.size() - 1);
            if (last[1] == y && last[2] == x && last[3] == color) {
                last[2] = x + 1;
                return;
            }
        }
        ops.add(new int[]{x, y, x + 1, color});
    }

    private static void annulusOps(int cx, int cy, int rIn, int rOut, double a0, double a1,
                                   int color, ArrayList<int[]> ops) {
        if (rOut <= rIn) return;
        double span = a1 - a0;
        boolean useCross = span > 1e-6 && span < Math.PI * 0.999;
        double t0 = a0 - Math.PI / 2;
        double t1 = a1 - Math.PI / 2;
        double b0x = Math.cos(t0), b0y = Math.sin(t0);
        double b1x = Math.cos(t1), b1y = Math.sin(t1);
        for (int y = cy - rOut; y < cy + rOut; y++) {
            double dy = y + 0.5 - cy;
            if (Math.abs(dy) > rOut) continue;
            int runStart = Integer.MIN_VALUE;
            for (int x = cx - rOut; x <= cx + rOut; x++) {
                double dx = x + 0.5 - cx;
                double d2 = dx * dx + dy * dy;
                boolean in = d2 >= (double) rIn * rIn && d2 <= (double) rOut * rOut;
                if (in && useCross) {
                    in = (b0x * dy - b0y * dx) >= 0 && (b1x * dy - b1y * dx) <= 0;
                } else if (in) {
                    in = normAngle(dx, dy) >= a0 && normAngle(dx, dy) <= a1;
                }
                if (in && runStart == Integer.MIN_VALUE) {
                    runStart = x;
                } else if (!in && runStart != Integer.MIN_VALUE) {
                    ops.add(new int[]{runStart, y, x, color});
                    runStart = Integer.MIN_VALUE;
                }
            }
            if (runStart != Integer.MIN_VALUE) {
                ops.add(new int[]{runStart, y, cx + rOut, color});
            }
        }
    }

    private static String contourKeySuffix() {
        return SectorConfig.contourEnabled + "|" + SectorConfig.contourStart + "|" + SectorConfig.contourEnd;
    }

    private static ArrayList<int[]> ringContourOps(int cx, int cy, int rIn, int rOut,
                                                   double a0, double a1) {
        ArrayList<int[]> ops = new ArrayList<>();
        double step = 0.02;
        for (double a = a0; a < a1; a += step) {
            double b = Math.min(a + step, a1);
            double m = (a + b) / 2 - Math.PI / 2;
            int c = contourColorAt(cx, cy,
                    cx + Math.cos(m) * (rOut + 1), cy + Math.sin(m) * (rOut + 1));
            if (c == 0) continue;
            annulusOps(cx, cy, rOut, rOut + 1, a, b, c, ops);
            annulusOps(cx, cy, rIn - 1, rIn, a, b, c, ops);
        }
        double m0 = a0 - Math.PI / 2;
        double m1 = a1 - Math.PI / 2;
        int c0 = contourColorAt(cx, cy, cx + Math.cos(m0) * rOut, cy + Math.sin(m0) * rOut);
        int c1 = contourColorAt(cx, cy, cx + Math.cos(m1) * rOut, cy + Math.sin(m1) * rOut);
        annulusOps(cx, cy, rIn, rOut, a0 - 0.012, a0, c0, ops);
        annulusOps(cx, cy, rIn, rOut, a1, a1 + 0.012, c1, ops);
        return ops;
    }

    static void drawRingContour(DrawContext ctx, int cx, int cy, int rIn, int rOut,
                                double a0, double a1) {
        if (!contourOn()) return;
        Runs r = runsFor("RC|" + cx + "|" + cy + "|" + rIn + "|" + rOut + "|" + a0 + "|" + a1
                        + "|" + contourKeySuffix(),
                () -> ringContourOps(cx, cy, rIn, rOut, a0, a1));
        replay(ctx, r.ops);
    }

    private static void replayGtaOutline(DrawContext ctx, int cx, int cy, int rIn, int rOut,
                                         double a0, double a1, int color) {
        Runs r = runsFor("GO|" + cx + "|" + cy + "|" + rIn + "|" + rOut + "|" + a0 + "|" + a1,
                () -> {
                    ArrayList<int[]> ops = new ArrayList<>();
                    annulusOps(cx, cy, rOut - 1, rOut + 1, a0, a1, 0, ops);
                    annulusOps(cx, cy, rIn - 1, rIn, a0, a1, 0, ops);
                    annulusOps(cx, cy, rIn, rOut, a0, a0 + 0.02, 0, ops);
                    annulusOps(cx, cy, rIn, rOut, a1 - 0.02, a1, 0, ops);
                    return ops;
                });
        replayColor(ctx, r.ops, color);
    }

    enum OutlineKind { RECT, HEX, DISC, DIAMOND, TRI }

    static boolean contourOn() {
        return SectorConfig.contourEnabled
                && SectorConfig.contourStart != 0
                && SectorConfig.contourEnd != 0;
    }

    static int contourColorAt(double ccx, double ccy, double px, double py) {
        if (!contourOn()) return 0;
        int s = ZdRgb.live(SectorConfig.contourStart);
        int e = ZdRgb.live(SectorConfig.contourEnd);
        if (s == e) return s;
        double a = normAngle(px - ccx, py - ccy);
        return mixColor(s, e, a / (2 * Math.PI));
    }

    static void drawContour(DrawContext ctx, OutlineKind kind, int x, int y, int w, int h) {
        if (!contourOn()) return;
        double ccx = x + w / 2.0;
        double ccy = y + h / 2.0;
        double r = Math.min(w, h) / 2.0;
        switch (kind) {
            case RECT -> outlineRect(ctx, ccx, ccy, x, y, w, h);
            case HEX -> outlineHex(ctx, ccx, ccy, r);
            case DISC -> outlineDisc(ctx, ccx, ccy, r);
            case DIAMOND -> outlineDiamond(ctx, ccx, ccy, r);
            case TRI -> outlineTri(ctx, ccx, ccy, r);
        }
    }

    static void outlineRect(DrawContext ctx, double ccx, double ccy, int x, int y, int w, int h) {
        if (!contourOn()) return;
        if (animActive()) {
            ArrayList<int[]> ops = new ArrayList<>();
            rectOps(ccx, ccy, x, y, w, h, ops);
            replay(ctx, ops);
            return;
        }
        Runs r = runsFor("R|" + x + "|" + y + "|" + w + "|" + h + "|" + contourKeySuffix(),
                () -> {
                    ArrayList<int[]> ops = new ArrayList<>();
                    rectOps(ccx, ccy, x, y, w, h, ops);
                    return ops;
                });
        replay(ctx, r.ops);
    }

    private static void rectOps(double ccx, double ccy, int x, int y, int w, int h, ArrayList<int[]> ops) {
        for (int px = x - 1; px <= x + w; px++) {
            int c = contourColorAt(ccx, ccy, px + 0.5, y - 0.5);
            addOp(ops, px, y - 1, c);
            c = contourColorAt(ccx, ccy, px + 0.5, y + h + 0.5);
            addOp(ops, px, y + h, c);
        }
        for (int py = y; py < y + h; py++) {
            int c = contourColorAt(ccx, ccy, x - 0.5, py + 0.5);
            addOp(ops, x - 1, py, c);
            c = contourColorAt(ccx, ccy, x + w + 0.5, py + 0.5);
            addOp(ops, x + w, py, c);
        }
    }

    static void outlineBand(DrawContext ctx, String kind, double cx, double cy,
                            double dyMax, DoubleUnaryOperator wOut, DoubleUnaryOperator wIn) {
        if (!contourOn()) return;
        if (animActive()) {
            ArrayList<int[]> ops = new ArrayList<>();
            bandOps(cx, cy, dyMax, wOut, wIn, ops);
            replay(ctx, ops);
            return;
        }
        Runs r = runsFor("B|" + kind + "|" + cx + "|" + cy + "|" + dyMax + "|" + contourKeySuffix(),
                () -> {
                    ArrayList<int[]> ops = new ArrayList<>();
                    bandOps(cx, cy, dyMax, wOut, wIn, ops);
                    return ops;
                });
        replay(ctx, r.ops);
    }

    private static void bandOps(double cx, double cy, double dyMax,
                                DoubleUnaryOperator wOut, DoubleUnaryOperator wIn, ArrayList<int[]> ops) {
        int y0 = (int) Math.floor(cy - dyMax);
        int y1 = (int) Math.ceil(cy + dyMax);
        for (int y = y0; y <= y1; y++) {
            double ady = Math.abs(y + 0.5 - cy);
            if (ady > dyMax) continue;
            double wo = wOut.applyAsDouble(ady);
            if (wo <= 0) continue;
            double wi = Math.max(0, wIn.applyAsDouble(ady));
            int x0 = (int) Math.round(cx - wo);
            int x1 = (int) Math.round(cx + wo);
            for (int x = x0; x <= x1; x++) {
                double dx = Math.abs(x + 0.5 - cx);
                if (dx > wo || dx <= wi) continue;
                int c = contourColorAt(cx, cy, x + 0.5, y + 0.5);
                if (c == 0) continue;
                addOp(ops, x, y, c);
            }
        }
    }

    static void outlineDisc(DrawContext ctx, double cx, double cy, double r) {
        if (!contourOn()) return;
        double rOut = r + 1;
        outlineBand(ctx, "DISC", cx, cy, rOut,
                dy -> Math.sqrt(Math.max(0, rOut * rOut - dy * dy)),
                dy -> dy <= r ? Math.sqrt(Math.max(0, r * r - dy * dy)) : 0);
    }

    static void outlineHex(DrawContext ctx, double cx, double cy, double r) {
        if (!contourOn()) return;
        double halfH = r * 0.8660254;
        double halfHO = (r + 1) * 0.8660254;
        outlineBand(ctx, "HEX", cx, cy, halfHO,
                dy -> (r + 1) - dy / 1.7320508,
                dy -> dy <= halfH ? Math.max(0, r - dy / 1.7320508) : 0);
    }

    static void outlineDiamond(DrawContext ctx, double cx, double cy, double r) {
        if (!contourOn()) return;
        outlineBand(ctx, "DIAMOND", cx, cy, r + 1,
                dy -> (r + 1) - dy,
                dy -> dy <= r ? r - dy : 0);
    }

    static void outlineTri(DrawContext ctx, double cx, double cy, double r) {
        if (!contourOn()) return;
        if (animActive()) {
            ArrayList<int[]> ops = new ArrayList<>();
            triOps(cx, cy, r, ops);
            replay(ctx, ops);
            return;
        }
        Runs r2 = runsFor("T|" + cx + "|" + cy + "|" + r + "|" + contourKeySuffix(),
                () -> {
                    ArrayList<int[]> ops = new ArrayList<>();
                    triOps(cx, cy, r, ops);
                    return ops;
                });
        replay(ctx, r2.ops);
    }

    private static void triOps(double cx, double cy, double r, ArrayList<int[]> ops) {
        int y0 = (int) Math.floor(cy - r - 1);
        int y1 = (int) Math.ceil(cy + r);
        for (int y = y0; y <= y1; y++) {
            double dy = y + 0.5 - cy;
            double wOut = dy + r + 1;
            if (wOut <= 0) continue;
            double wIn = dy >= -r ? Math.max(0, dy + r) : 0;
            int x0 = (int) Math.round(cx - wOut);
            int x1 = (int) Math.round(cx + wOut);
            for (int x = x0; x <= x1; x++) {
                double dx = Math.abs(x + 0.5 - cx);
                if (dx > wOut || dx <= wIn) continue;
                int c = contourColorAt(cx, cy, x + 0.5, y + 0.5);
                if (c == 0) continue;
                addOp(ops, x, y, c);
            }
        }
    }

    static void drawContourMask(DrawContext ctx, int x, int y, int w, int h, boolean[][] mask) {
        if (!contourOn() || mask == null || mask.length == 0) return;
        int n = mask.length;
        if (n < 4 || n > 64) return;
        if (animActive()) {
            ArrayList<int[]> ops = new ArrayList<>();
            maskContourOps(x, y, w, h, mask, ops);
            replay(ctx, ops);
            return;
        }
        Runs r = runsFor("MC|" + x + "|" + y + "|" + w + "|" + h + "|"
                        + maskKey(mask) + "|" + n + "|" + contourKeySuffix(),
                () -> {
                    ArrayList<int[]> ops = new ArrayList<>();
                    maskContourOps(x, y, w, h, mask, ops);
                    return ops;
                });
        replay(ctx, r.ops);
    }

    private static int maskKey(boolean[][] mask) {
        return mask == null ? 0 : Arrays.deepHashCode(mask);
    }

    public static void invalidateGeometryCache() {
        RUNS_CACHE.clear();
    }

    private static void maskContourOps(int x, int y, int w, int h, boolean[][] mask, ArrayList<int[]> ops) {
        int n = mask.length;
        double cw = w / (double) n;
        double ch = h / (double) n;
        if (cw <= 0 || ch <= 0) return;
        double ccx = x + w / 2.0;
        double ccy = y + h / 2.0;
        for (int gy = 0; gy < n; gy++) {
            for (int gx = 0; gx < n; gx++) {
                if (gx >= mask[gy].length || !mask[gy][gx]) continue;
                boolean edge = false;
                for (int d = 0; d < 4 && !edge; d++) {
                    int nx = gx + (d == 0 ? 1 : d == 1 ? -1 : 0);
                    int ny = gy + (d == 2 ? 1 : d == 3 ? -1 : 0);
                    if (nx < 0 || ny < 0 || nx >= n || ny >= n) {
                        edge = true;
                    } else if (nx >= mask[ny].length || !mask[ny][nx]) {
                        edge = true;
                    }
                }
                if (!edge) continue;
                int c = contourColorAt(ccx, ccy, x + (gx + 0.5) * cw, y + (gy + 0.5) * ch);
                if (c == 0) continue;
                addOp(ops, x + (int) Math.floor(gx * cw), y + (int) Math.floor(gy * ch), c);
            }
        }
    }

    public static void markOpen() {
        if (SectorConfig.animationsEnabled) {
            openStartMs = System.currentTimeMillis();
            hoverIndexPrev = -1;
            hoverIndexOld = -1;
        }
        closeStartMs = 0L;
    }

    public static void clearClose() {
        closeStartMs = 0L;
    }

    public static void markClose() {
        closeStartMs = System.currentTimeMillis();
    }

    public static void hoverChanged(int index) {
        if (index != hoverIndexPrev) {
            hoverIndexOld = hoverIndexPrev;
            hoverIndexPrev = index;
            hoverStartMs = System.currentTimeMillis();
        }
    }

    private static long openElapsed() {
        if (!SectorConfig.animationsEnabled || openStartMs == 0L) return Long.MAX_VALUE;
        return System.currentTimeMillis() - openStartMs;
    }

    static int speedMs(int base) {
        int sp = SectorConfig.animationSpeed;
        if (sp < 50) sp = 50;
        if (sp > 200) sp = 200;
        return (int) Math.max(1, Math.round(base * 100.0 / sp));
    }

    static int fadeColor(int color, int i) {
        long e = openElapsed();
        if (e == Long.MAX_VALUE) return color;
        float p = (e - i * speedMs(30)) / (float) speedMs(180);
        p = Math.max(0f, Math.min(1f, p));
        p = p * p * (3 - 2 * p);
        int a = (int) (((color >>> 24) & 0xFF) * p);
        return (a << 24) | (color & 0xFFFFFF);
    }

    static float smooth01(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3 - 2 * t);
    }

    static float hoverProgress(int i) {
        if (i < 0) return 0f;
        if (!SectorConfig.animationsEnabled) return i == hoverIndexPrev ? 1f : 0f;
        float t = (System.currentTimeMillis() - hoverStartMs) / (float) speedMs(140);
        if (i == hoverIndexPrev) return smooth01(t);
        if (i == hoverIndexOld) return 1f - smooth01(t);
        return 0f;
    }

    public static int hoverPrevious() {
        return (hoverIndexOld >= 0 && hoverProgress(hoverIndexOld) > 0.02f) ? hoverIndexOld : -1;
    }

    static int hoverAlpha(int alpha, int i) {
        return (int) (alpha * hoverProgress(i));
    }

    public static float openScale() {
        long e = openElapsed();
        if (e >= speedMs(240)) return 1f;
        float t = Math.max(0f, e / (float) speedMs(240));
        return 0.92f + 0.08f * smooth01(t);
    }

    public static float closeScale() {
        if (closeStartMs == 0L) return Float.NaN;
        if (!SectorConfig.animationsEnabled || SectorConfig.lowPowerMode) return 0f;
        long e = System.currentTimeMillis() - closeStartMs;
        long dur = speedMs(160);
        if (e >= dur) return 0f;
        return 1f - 0.12f * smooth01(e / (float) dur);
    }

    public static float closeAlpha() {
        if (closeStartMs == 0L) return Float.NaN;
        if (!SectorConfig.animationsEnabled || SectorConfig.lowPowerMode) return 0f;
        long e = System.currentTimeMillis() - closeStartMs;
        long dur = speedMs(160);
        if (e >= dur) return 0f;
        return 1f - smooth01(e / (float) dur);
    }

    public static int hoverTint() {
        return switch (hoverSectorType) {
            case "submenu" -> TINT_SUBMENU;
            case "key" -> TINT_KEY;
            default -> TINT_COMMAND;
        };
    }

    static int[] wheelGradient(int i, int count, int rIn, int rOut, int lo) {
        int gs = ZdRgb.live(SectorConfig.gradientStart);
        int ge = ZdRgb.live(SectorConfig.gradientEnd);
        if (gs == 0 || ge == 0) return null;
        if ("CIRCULAR".equals(SectorConfig.gradientMode)) {
            double t = count <= 1 ? 0.0 : i / (double) (count - 1);
            int c = mixColor(gs, ge, t);
            return new int[]{c, c};
        }
        double span = Math.max(1, rOut - rIn);
        double t = Math.max(0.0, Math.min(1.0, (lo - rIn) / span));
        return new int[]{mixColor(gs, ge, t), ge};
    }

    static void drawWedgeGradient(DrawContext ctx, int cx, int cy,
                                  int rIn, int rOut, double a0, double a1,
                                  int cIn, int cOut) {
        if (rOut <= rIn) {
            drawWedge(ctx, cx, cy, rIn, rOut, a0, a1, cIn);
            return;
        }
        int steps = gradientSteps();
        double dr = (rOut - rIn) / (double) steps;
        for (int s = 0; s < steps; s++) {
            int r0 = rIn + (int) Math.round(dr * s);
            int r1 = rIn + (int) Math.round(dr * (s + 1));
            if (r1 <= r0) continue;
            double t = (s + 0.5) / steps;
            drawWedge(ctx, cx, cy, r0, r1, a0, a1, mixColor(cIn, cOut, t));
        }
    }

    public String displayNameKey() {
        return label;
    }

    public int accentColor() {
        return 0xFF4FA3E3;
    }

    public abstract int[] sectorTopLeft(int i, int count, int cx, int cy, int radius);

    public abstract void drawSector(DrawContext ctx, int i, int count, int x, int y, int w, int h, int color);

    public void drawAt(DrawContext ctx, int i, int count, int cx, int cy, int radius, int color) {
        int[] p = sectorTopLeft(i, count, cx, cy, radius);
        int c = color == HOVER_MARK
                ? withAlpha(color, (int) (0x80 * hoverProgress(i)))
                : fadeColor(color, i);
        drawSector(ctx, i, count, p[0], p[1], p[2], p[3], c);
    }

    public void drawBackground(DrawContext ctx, int count, int cx, int cy, int radius) {
    }

    public abstract int pickIndex(int mx, int my, int count, int cx, int cy, int radius);

    public boolean hasOuterRing() {
        return false;
    }

    public int pickOuterIndex(int mx, int my, int count, int cx, int cy, int radius) {
        return -1;
    }

    public void drawOuter(DrawContext ctx, int i, int count, int cx, int cy, int radius,
                          boolean hover, ItemStack icon) {
    }

    public int[] infoPos(int count, int cx, int cy, int radius) {
        return new int[]{cx, cy};
    }

    public int layoutRadius(int count, int w, int h) {
        return count > 6 ? 90 : 70;
    }

    public int labelColor() {
        return 0xFFE0E0E0;
    }

    public static int withAlpha(int argb, int alpha) {
        return (argb & 0x00FFFFFF) | (alpha << 24);
    }

    public static int mixColor(int c0, int c1, double t) {
        int a0 = (c0 >>> 24) & 0xFF, r0 = (c0 >>> 16) & 0xFF, g0 = (c0 >>> 8) & 0xFF, b0 = c0 & 0xFF;
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a = (int) Math.round(a0 + (a1 - a0) * t);
        int r = (int) Math.round(r0 + (r1 - r0) * t);
        int g = (int) Math.round(g0 + (g1 - g0) * t);
        int b = (int) Math.round(b0 + (b1 - b0) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    static void fillHexSmooth(DrawContext ctx, double cx, double cy, double r, int color) {
        if (r < 1) return;
        double halfH = r * 0.8660254;
        SmoothGfx.polygon(ctx,
                new double[]{cx - r, cx - r / 2, cx + r / 2, cx + r, cx + r / 2, cx - r / 2},
                new double[]{cy, cy - halfH, cy - halfH, cy, cy + halfH, cy + halfH},
                color);
    }

    static void fillDiamondSmooth(DrawContext ctx, double cx, double cy, double r, int color) {
        if (r < 1) return;
        SmoothGfx.polygon(ctx,
                new double[]{cx, cx + r, cx, cx - r},
                new double[]{cy - r, cy, cy + r, cy},
                color);
    }

    static void fillTriSmooth(DrawContext ctx, double cx, double cy, double r, int color) {
        if (r < 1) return;
        SmoothGfx.polygon(ctx,
                new double[]{cx, cx + r, cx - r},
                new double[]{cy - r, cy + r, cy + r},
                color);
    }

    static int wedgeIndex(double dx, double dy, int count) {
        double step = 2 * Math.PI / count;
        double gap = count > 1 ? 0.05 : 0;
        double a = normAngle(dx, dy);
        int idx = (int) Math.floor(a / step);
        if (idx < 0) idx += count;
        double local = a - idx * step;
        if (local < gap / 2 || local > step - gap / 2) return -1;
        return idx % count;
    }

    public static MenuSkin current() {
        return byId(SectorConfig.skin);
    }

    public static MenuSkin byId(String id) {
        if (id != null) {
            for (MenuSkin s : values()) {
                if (s.name().equalsIgnoreCase(id)) return s;
            }
        }
        return CLASSIC;
    }

    static double normAngle(double dx, double dy) {
        double a = Math.atan2(dy, dx) + Math.PI / 2;
        a %= 2 * Math.PI;
        if (a < 0) a += 2 * Math.PI;
        return a;
    }

    static int boxPick(int mx, int my, int count, int cx, int cy, int radius) {
        for (int i = 0; i < count; i++) {
            int[] p = MenuSkin.current().sectorTopLeft(i, count, cx, cy, radius);
            if (mx >= p[0] && mx < p[0] + p[2] && my >= p[1] && my < p[1] + p[3]) return i;
        }
        return -1;
    }

    static SectorConfig.CustomCell cell(int i, int count) {
        SectorConfig.CustomCell[] cells = SectorConfig.customLayout;
        if (cells != null && i < cells.length && cells[i] != null) return cells[i];
        return defaultCell(i, count);
    }

    static SectorConfig.CustomCell defaultCell(int i, int count) {
        SectorConfig.CustomCell c = new SectorConfig.CustomCell();
        c.dx = (int) Math.round((i - (count - 1) / 2.0) * 70.0);
        c.dy = -40;
        c.w = 56;
        c.h = 48;
        c.color = 0x60808080;
        c.shape = "hex";
        return c;
    }

    static int hexRadius(int count, int halfWidth) {
        double r = (2.0 * halfWidth - 4.0 * (count - 1) - 16.0) / (2.0 * count);
        return Math.max(12, (int) Math.min(30, r));
    }

    static int hexHeight(int r) {
        return Math.max(16, (int) Math.round(r * 1.7320508));
    }

    static int innerRadius(int layoutRadius) {
        return Math.max(24, (int) (layoutRadius * 0.45 * SectorConfig.centerScale()));
    }

    static int outerRadius(int count, int layoutRadius) {
        return layoutRadius;
    }

    static int midRadius(int rIn, int rOut) {
        return (rIn + rOut) / 2;
    }

    static void drawDisc(DrawContext ctx, double cx, double cy, double r, int color) {
        if (r < 1) return;
        int yTop = (int) Math.floor(cy - r);
        int yBottom = (int) Math.ceil(cy + r);
        for (int y = yTop; y < yBottom; y++) {
            double dy = (y + 0.5) - cy;
            double w = Math.sqrt(Math.max(0, r * r - dy * dy));
            int x1 = (int) Math.round(cx - w);
            int x2 = (int) Math.round(cx + w);
            if (x2 > x1) {
                ctx.fill(x1, y, x2, y + 1, color);
            }
        }
    }

    static void drawWedge(DrawContext ctx, int cx, int cy, int rIn, int rOut, double a0, double a1, int color) {
        double span = a1 - a0;
        boolean useCross = span > 1e-6 && span < Math.PI * 0.999;
        double t0 = a0 - Math.PI / 2;
        double t1 = a1 - Math.PI / 2;
        double b0x = Math.cos(t0), b0y = Math.sin(t0);
        double b1x = Math.cos(t1), b1y = Math.sin(t1);
        for (int y = cy - rOut; y < cy + rOut; y++) {
            double dy = y + 0.5 - cy;
            if (Math.abs(dy) > rOut) continue;
            int runStart = Integer.MIN_VALUE;
            for (int x = cx - rOut; x <= cx + rOut; x++) {
                double dx = x + 0.5 - cx;
                double d2 = dx * dx + dy * dy;
                boolean in = d2 >= (double) rIn * rIn && d2 <= (double) rOut * rOut;
                if (in && useCross) {
                    in = (b0x * dy - b0y * dx) >= 0 && (b1x * dy - b1y * dx) <= 0;
                } else if (in) {
                    in = normAngle(dx, dy) >= a0 && normAngle(dx, dy) <= a1;
                }
                if (in && runStart == Integer.MIN_VALUE) {
                    runStart = x;
                } else if (!in && runStart != Integer.MIN_VALUE) {
                    ctx.fill(runStart, y, x, y + 1, color);
                    runStart = Integer.MIN_VALUE;
                }
            }
            if (runStart != Integer.MIN_VALUE) {
                ctx.fill(runStart, y, cx + rOut, y + 1, color);
            }
        }
    }

    static void drawDiamond(DrawContext ctx, double cx, double cy, double r, int color) {
        if (r < 1) return;
        int yTop = (int) Math.floor(cy - r);
        int yBottom = (int) Math.ceil(cy + r);
        for (int y = yTop; y < yBottom; y++) {
            double dy = Math.abs(y + 0.5 - cy);
            if (dy > r) continue;
            double w = r - dy;
            int x1 = (int) Math.round(cx - w);
            int x2 = (int) Math.round(cx + w);
            if (x2 > x1) ctx.fill(x1, y, x2, y + 1, color);
        }
    }

    static void drawTriangle(DrawContext ctx, double cx, double cy, double r, int color) {
        if (r < 1) return;
        int yTop = (int) Math.floor(cy - r);
        int yBottom = (int) Math.ceil(cy + r);
        for (int y = yTop; y < yBottom; y++) {
            double dy = y + 0.5 - cy;
            double w = dy + r;
            if (w < 0.5) continue;
            int x1 = (int) Math.round(cx - w);
            int x2 = (int) Math.round(cx + w);
            if (x2 > x1) ctx.fill(x1, y, x2, y + 1, color);
        }
    }

    private static void drawHex(DrawContext ctx, double cx, double cy, double r, int color) {
        if (r < 1) return;
        double halfH = r * 0.8660254;
        int yTop = (int) Math.floor(cy - halfH);
        int yBottom = (int) Math.ceil(cy + halfH);
        for (int y = yTop; y < yBottom; y++) {
            double dy = (y + 0.5) - cy;
            if (dy < -halfH) dy = -halfH;
            if (dy > halfH) dy = halfH;
            double w = r - Math.abs(dy) / 1.7320508;
            int x1 = (int) Math.round(cx - w);
            int x2 = (int) Math.round(cx + w);
            if (x2 > x1) {
                ctx.fill(x1, y, x2, y + 1, color);
            }
        }
    }

    static boolean[][] maskFor(SectorConfig.CustomCell c) {
        if (c.shapeRef > 0) {
            SectorConfig.CustomShape s = SectorConfig.findShape(c.shapeRef);
            if (s != null && s.mask != null) return s.mask;
        }
        return c.shapeMask;
    }

    static void drawMask(DrawContext ctx, SectorConfig.CustomCell c,
                         int x, int y, int w, int h, boolean hover, int i, boolean[][] mask) {
        if (mask == null || mask.length == 0) return;
        int n = mask.length;
        double cw = w / (double) n;
        double ch = h / (double) n;
        if (cw <= 0 || ch <= 0) return;

        for (int pass = 0; pass < 3; pass++) {
            if (pass == 2 && !hover) break;
            int fill = pass == 0 ? fadeColor(0xFF000000, i)
                    : pass == 1 ? fadeColor(c.color, i)
                    : withAlpha(0xFFFFFF, hoverAlpha(0x50, i));
            int pad = pass == 0 ? 1 : 0;
            for (int gy = 0; gy < n; gy++) {
                boolean[] row = mask[gy];
                int runStart = -1;
                for (int gx = 0; gx <= n; gx++) {
                    boolean on = gx < n && gx < row.length && row[gx];
                    if (on && runStart < 0) {
                        runStart = gx;
                    } else if (!on && runStart >= 0) {
                        int x0 = x + (int) Math.floor(runStart * cw) - pad;
                        int y0 = y + (int) Math.floor(gy * ch) - pad;
                        int x1 = x + (int) Math.ceil(gx * cw) + pad;
                        int y1 = y + (int) Math.ceil((gy + 1) * ch) + pad;
                        ctx.fill(x0, y0, x1, y1, fill);
                        runStart = -1;
                    }
                }
            }
        }
    }

    static boolean hitMask(boolean[][] mask, int w, int h, int px, int py, int mx, int my) {
        if (mask == null || mask.length == 0) return false;
        int n = mask.length;
        double cw = w / (double) n;
        double ch = h / (double) n;
        if (cw <= 0 || ch <= 0) return false;
        double u = (mx - px) / cw;
        double v = (my - py) / ch;
        if (u < 0 || v < 0 || u >= n || v >= n) return false;
        int gx = (int) u;
        int gy = (int) v;
        if (gx < mask[gy].length && mask[gy][gx]) return true;

        int r = Math.max(1, (int) Math.ceil(3.0 / Math.min(cw, ch)));
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int x = gx + dx;
                int y = gy + dy;
                if (x < 0 || y < 0 || x >= n || y >= n) continue;
                if (x >= mask[y].length || !mask[y][x]) continue;
                double rx = px + x * cw - 3;
                double ry = py + y * ch - 3;
                if (mx >= rx && mx <= rx + cw + 6 && my >= ry && my <= ry + ch + 6) return true;
            }
        }
        return false;
    }

    public static boolean glowOn() {
        return SectorConfig.glowEnabled && !SectorConfig.lowPowerMode;
    }

    private static int glowArgb() {
        return 0xFF000000 | (ZdRgb.live(0xFF000000 | (SectorConfig.glowColor & 0xFFFFFF)) & 0xFFFFFF);
    }

    private static int glowMaxAlpha() {
        return (int) (255.0 * SectorConfig.clampInt(SectorConfig.glowIntensity, 0, 100) / 100.0);
    }

    public static int[] scaledTopLeft(int[] p, double scale) {
        int cx = p[0] + p[2] / 2;
        int cy = p[1] + p[3] / 2;
        int w = (int) Math.round(p[2] * scale);
        int h = (int) Math.round(p[3] * scale);
        return new int[]{cx - w / 2, cy - h / 2, w, h};
    }

    private static void drawWedgeGlow(DrawContext ctx, int cx, int cy, int rIn, int rOut,
                                      double a0, double a1, double p) {
        if (!glowOn() || p <= 0.02f) return;
        int R = SectorConfig.clampInt(SectorConfig.glowRadius, 2, 24);
        int base = (int) (glowMaxAlpha() * p);
        int steps = SectorConfig.lowPowerMode ? 2 : 4;
        int c = glowArgb();
        for (int s = 1; s <= steps; s++) {
            int r0 = rOut + (R * (s - 1)) / steps;
            int r1 = rOut + (R * s) / steps;
            if (r1 <= r0) continue;
            int a = (int) (base * (1.0 - (double) s / (steps + 1)));
            if (a <= 0) continue;
            SmoothGfx.ringWedge(ctx, cx, cy, r0, r1, a0, a1,
                    withAlpha(c, a), withAlpha(c, a));
        }
    }

    private static void drawCellGlow(DrawContext ctx, int[] q, double p) {
        if (!glowOn() || q == null || p <= 0.02f) return;
        int bx = q[0] + q[2] / 2;
        int by = q[1] + q[3] / 2;
        int baseR = Math.max(q[2], q[3]) / 2;
        int R = SectorConfig.clampInt(SectorConfig.glowRadius, 2, 24);
        int base = (int) (glowMaxAlpha() * p);
        int steps = SectorConfig.lowPowerMode ? 2 : 4;
        int c = glowArgb();
        for (int s = 1; s <= steps; s++) {
            double r = baseR + R * (s / (double) steps);
            int a = (int) (base * (1.0 - (double) s / (steps + 1)));
            if (a <= 0) continue;
            SmoothGfx.disc(ctx, bx, by, r, withAlpha(c, a));
        }
    }

    public static void drawSectorGlow(DrawContext ctx, MenuSkin skin, int i, int count,
                                      int cx, int cy, int radius) {
        if (!glowOn()) return;
        double p = hoverProgress(i);
        if (p <= 0.02f) return;
        if (skin == MenuSkin.DONUT) {
            int rIn = innerRadius(radius);
            int rOut = outerRadius(count, radius);
            double step = 2 * Math.PI / count;
            double gap = count > 1 ? 0.05 : 0;
            double a0 = i * step + gap / 2;
            double a1 = (i + 1) * step - gap / 2;
            drawWedgeGlow(ctx, cx, cy, rIn, rOut, a0, a1, p);
        } else if (skin == MenuSkin.GTA) {
            int rIn = Math.max(30, (int) (radius * 0.30));
            double step = 2 * Math.PI / count;
            double gap = count > 1 ? 0.05 : 0;
            double a0 = i * step + gap / 2;
            double a1 = (i + 1) * step - gap / 2;
            drawWedgeGlow(ctx, cx, cy, rIn, radius, a0, a1, p);
        } else {
            drawCellGlow(ctx, skin.sectorTopLeft(i, count, cx, cy, radius), p);
        }
    }
}
