package tests;

import client.BoardPanel;
import client.ChineseCheckersClient;
import model.BoardState;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class RenderBoardStyles {

    public static void main(String[] args) throws Exception {
        int w = 1080;
        int h = 850;

        // Render Style 1: Signature GUI Card with continuously rotating star board
        BufferedImage img1 = renderFullMenu(w, h, 1);
        File f1 = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/test_style1_card_rot.png");
        ImageIO.write(img1, "png", f1);
        System.out.println("Saved Style 1: " + f1.length() + " bytes");

        // Render Style 2: 3D Beveled Hexagonal Board matching BoardPanel
        BufferedImage img2 = renderFullMenu(w, h, 2);
        File f2 = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/test_style2_hex3d.png");
        ImageIO.write(img2, "png", f2);
        System.out.println("Saved Style 2: " + f2.length() + " bytes");

        // Render Style 3: Clean 3D Disc Turntable matching GUI
        BufferedImage img3 = renderFullMenu(w, h, 3);
        File f3 = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/test_style3_disc3d.png");
        ImageIO.write(img3, "png", f3);
        System.out.println("Saved Style 3: " + f3.length() + " bytes");

        System.exit(0);
    }

    private static BufferedImage renderFullMenu(int w, int h, int style) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // 1. Sky blue background
        GradientPaint bg = new GradientPaint(0, 0, new Color(0xBD, 0xEB, 0xFF), 0, h, new Color(0x85, 0xCD, 0xFD));
        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);

        // Background floating bubbles
        drawBubble(g2, 80, 200, 36, new Color(0x8E, 0x44, 0xE8));
        drawBubble(g2, 980, 240, 40, new Color(0xFF, 0x5F, 0xA2));
        drawBubble(g2, 50, 530, 44, new Color(0x20, 0xBF, 0xEF));
        drawBubble(g2, 990, 500, 38, new Color(0x45, 0xC8, 0x5A));
        drawBubble(g2, 120, 710, 34, new Color(0xFF, 0x8A, 0x00));
        drawBubble(g2, 950, 710, 42, new Color(0xFF, 0xD2, 0x1F));

        int cx = w / 2;

        // Top Logo
        g2.setFont(new Font("SansSerif", Font.BOLD, 42));
        String title = "CHINESE CHECKERS";
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(title);
        // Shadow
        g2.setColor(new Color(15, 23, 42, 40));
        g2.drawString(title, cx - tw / 2, 232);
        // Gradient fill
        g2.setPaint(new GradientPaint(cx - tw / 2, 200, new Color(0xFF, 0x5F, 0xA2), cx + tw / 2, 230, new Color(0x8E, 0x44, 0xE8)));
        g2.drawString(title, cx - tw / 2, 230);

        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(new Color(0xFF, 0x8A, 0x00));
        String sub = "★  JUMP  •  PLAN  •  CONQUER  ★";
        FontMetrics sfm = g2.getFontMetrics();
        g2.drawString(sub, cx - sfm.stringWidth(sub) / 2, 252);

        // Board at center: cy = 385
        int cy = 385;
        double angle = 0.45; // snapshot angle for rotation

        if (style == 1) {
            drawStyle1_RotatingCard(g2, cx, cy, 380, 250, angle);
        } else if (style == 2) {
            drawStyle2_Hex3D(g2, cx, cy, 380, 250, angle);
        } else {
            drawStyle3_Disc3D(g2, cx, cy, 380, 250, angle);
        }

        // Play Now Button
        int btnY = 535;
        drawPillButton(g2, cx - 155, btnY, 310, 52, "▶   PLAY NOW", new Color(0x8E, 0x44, 0xE8), new Color(0xFF, 0x5F, 0xA2));

        // Settings and How to Play
        int secY = 605;
        drawPillButton(g2, cx - 180, secY, 172, 42, "⚙️   SETTINGS", new Color(0x20, 0xBF, 0xEF), new Color(0x45, 0xCD, 0xF2));
        drawPillButton(g2, cx + 8, secY, 172, 42, "📖   HOW TO PLAY", new Color(0xFF, 0xD2, 0x1F), new Color(0xFF, 0xDC, 0x4D));

        g2.dispose();
        return img;
    }

    private static void drawBubble(Graphics2D g2, int x, int y, int r, Color col) {
        g2.setColor(new Color(15, 23, 42, 30));
        g2.fillOval(x - r + 3, y - r + 4, r * 2, r * 2);
        RadialGradientPaint rgp = new RadialGradientPaint(
                new Point2D.Double(x - r * 0.35, y - r * 0.35),
                (float) (r * 1.4),
                new float[]{0f, 0.45f, 1f},
                new Color[]{tint(col, 0.6f), col, shade(col, 0.45f)}
        );
        g2.setPaint(rgp);
        g2.fillOval(x - r, y - r, r * 2, r * 2);
        g2.setColor(new Color(255, 255, 255, 180));
        g2.fillOval(x - r / 2, y - r * 2 / 3, r * 2 / 3, r / 3);
    }

    private static void drawPillButton(Graphics2D g2, int x, int y, int w, int h, String text, Color c1, Color c2) {
        g2.setColor(new Color(15, 23, 42, 35));
        g2.fillRoundRect(x, y + 4, w, h, h, h);
        g2.setPaint(new GradientPaint(x, y, c1, x + w, y + h, c2));
        g2.fillRoundRect(x, y, w, h, h, h);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h + fm.getAscent() - fm.getDescent()) / 2);
    }

    // STYLE 1: Signature GUI Card with smooth rotating star board
    private static void drawStyle1_RotatingCard(Graphics2D g2, int cx, int cy, int bw, int bh, double angle) {
        // Drop shadow
        for (int i = 8; i >= 2; i -= 2) {
            g2.setColor(new Color(15, 23, 42, 12));
            g2.fillRoundRect(cx - bw / 2 - i, cy - bh / 2 - i / 2 + 8, bw + i * 2, bh + i, 36, 36);
        }

        // White card plate
        GradientPaint plate = new GradientPaint(cx, cy - bh / 2, Color.WHITE, cx, cy + bh / 2, new Color(0xF0, 0xF7, 0xFF));
        g2.setPaint(plate);
        g2.fillRoundRect(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34);

        // Candy Purple Outer Rim + Cyan Inner Rim
        g2.setColor(new Color(0x8E, 0x44, 0xE8));
        g2.setStroke(new BasicStroke(2.8f));
        g2.drawRoundRect(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34);

        g2.setColor(new Color(0x20, 0xBF, 0xEF, 140));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawRoundRect(cx - bw / 2 + 3, cy - bh / 2 + 3, bw - 6, bh - 6, 30, 30);

        // Rotating star board of 121 cells inside card
        double cs = Math.min(bw / 17.0, bh / 15.5);
        double hr = cs * 0.38;
        Color holeWell = new Color(0xE2, 0xEE, 0xF9);
        Color holeRim = new Color(0xBA, 0xE6, 0xFD);

        double cosA = Math.cos(angle);
        double sinA = Math.sin(angle);

        // Calculate centroid of star
        double starSumX = 0, starSumY = 0;
        int starPoints = 0;
        for (int r = 0; r < 17; r++) {
            for (int c = 0; c < 25; c++) {
                if (!BoardState.isValidPosition(r, c)) continue;
                starSumX += (c - 12) * (cs / 2.0);
                starSumY += (r - 8) * cs * 0.866;
                starPoints++;
            }
        }
        double origX = starSumX / starPoints;
        double origY = starSumY / starPoints;

        // 1. Draw holes
        for (int r = 0; r < 17; r++) {
            for (int c = 0; c < 25; c++) {
                if (!BoardState.isValidPosition(r, c)) continue;

                double lx = (c - 12) * (cs / 2.0) - origX;
                double ly = (r - 8) * cs * 0.866 - origY;

                // Rotate around center
                double rx = lx * cosA - ly * sinA;
                double ry = lx * sinA + ly * cosA;

                double px = cx + rx;
                double py = cy + ry;

                g2.setColor(holeWell);
                g2.fill(new Ellipse2D.Double(px - hr, py - hr, hr * 2, hr * 2));
                g2.setColor(holeRim);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new Ellipse2D.Double(px - hr, py - hr, hr * 2, hr * 2));

                // Starting Corner Marbles
                int corner = getStartingCorner(r, c);
                if (corner >= 0 && corner < BoardPanel.PALETTE.length) {
                    Color mCol = BoardPanel.PALETTE[corner];
                    double mr = hr * 0.94;

                    RadialGradientPaint rgp = new RadialGradientPaint(
                            new Point2D.Double(px - mr * 0.35, py - mr * 0.38),
                            (float) (mr * 1.45),
                            new float[]{0f, 0.40f, 1f},
                            new Color[]{tint(mCol, 0.65f), mCol, shade(mCol, 0.40f)}
                    );
                    g2.setPaint(rgp);
                    g2.fill(new Ellipse2D.Double(px - mr, py - mr, mr * 2, mr * 2));

                    g2.setColor(new Color(255, 255, 255, 185));
                    g2.fill(new Ellipse2D.Double(px - mr / 2, py - mr * 2 / 3, mr * 2 / 3, mr / 3));
                }
            }
        }
    }

    // STYLE 2: 3D Beveled Hexagonal Board matching BoardPanel
    private static void drawStyle2_Hex3D(Graphics2D g2, int cx, int cy, int bw, int bh, double angle) {
        double radius = 135;
        double tilt = Math.toRadians(32.0); // 32 degree pitch
        double cosT = Math.cos(tilt);
        double sinT = Math.sin(tilt);
        double cosA = Math.cos(angle);
        double sinA = Math.sin(angle);
        double slab = 14.0;

        // Shadow under hexagon
        g2.setColor(new Color(15, 23, 42, 35));
        g2.fillOval(cx - 150, cy + 50, 300, 75);

        // Calculate 6 vertices of regular hexagon in 3D
        double[][] topPts = new double[6][2];
        double[][] botPts = new double[6][2];
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(60 * i + 30);
            double lx = radius * Math.cos(a);
            double lz = radius * Math.sin(a);

            // Rotate around Y
            double rx = lx * cosA + lz * sinA;
            double rz = -lx * sinA + lz * cosA;

            // Pitch top (y=0)
            double px = rx;
            double py = -rz * sinT;
            topPts[i][0] = cx + px;
            topPts[i][1] = cy + py * cosT;

            // Pitch bottom (y = -slab)
            double by = -slab * cosT - rz * sinT;
            botPts[i][0] = cx + px;
            botPts[i][1] = cy + by * cosT + slab;
        }

        // Draw side facets facing viewer
        for (int i = 0; i < 6; i++) {
            int next = (i + 1) % 6;
            // Cross product normal to test facing
            double dx1 = topPts[next][0] - topPts[i][0];
            double dy1 = topPts[next][1] - topPts[i][1];
            double dx2 = botPts[i][0] - topPts[i][0];
            double dy2 = botPts[i][1] - topPts[i][1];
            double cross = dx1 * dy2 - dy1 * dx2;
            if (cross > 0) { // facing camera
                Polygon poly = new Polygon();
                poly.addPoint((int) topPts[i][0], (int) topPts[i][1]);
                poly.addPoint((int) topPts[next][0], (int) topPts[next][1]);
                poly.addPoint((int) botPts[next][0], (int) botPts[next][1]);
                poly.addPoint((int) botPts[i][0], (int) botPts[i][1]);

                double midX = (topPts[i][0] + topPts[next][0]) / 2.0 - cx;
                double light = Math.max(0.2, Math.min(1.0, 0.6 - midX / 250.0));
                g2.setColor(new Color((int) (210 * light), (int) (225 * light), (int) (245 * light)));
                g2.fillPolygon(poly);
                g2.setColor(new Color(0x8E, 0x44, 0xE8, 180));
                g2.drawPolygon(poly);
            }
        }

        // Draw top face
        Polygon topPoly = new Polygon();
        for (int i = 0; i < 6; i++) {
            topPoly.addPoint((int) topPts[i][0], (int) topPts[i][1]);
        }
        g2.setPaint(new GradientPaint(cx, cy - 80, Color.WHITE, cx, cy + 80, new Color(0xEE, 0xF5, 0xFF)));
        g2.fillPolygon(topPoly);
        g2.setColor(new Color(0x8E, 0x44, 0xE8));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawPolygon(topPoly);

        // Project and draw 121 cells & marbles on top of hexagon
        double cs = 14.0;
        double hr = cs * 0.38;
        Color holeWell = new Color(0xE2, 0xEE, 0xF9);
        Color holeRim = new Color(0xBA, 0xE6, 0xFD);

        for (int r = 0; r < 17; r++) {
            for (int c = 0; c < 25; c++) {
                if (!BoardState.isValidPosition(r, c)) continue;

                double lx = (c - 12) * (cs / 2.0);
                double lz = (r - 8) * cs * 0.866;

                double rx = lx * cosA + lz * sinA;
                double rz = -lx * sinA + lz * cosA;

                double px = cx + rx;
                double py = cy + (-rz * sinT) * cosT;

                g2.setColor(holeWell);
                g2.fill(new Ellipse2D.Double(px - hr, py - hr * cosT, hr * 2, hr * 2 * cosT));
                g2.setColor(holeRim);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new Ellipse2D.Double(px - hr, py - hr * cosT, hr * 2, hr * 2 * cosT));

                int corner = getStartingCorner(r, c);
                if (corner >= 0 && corner < BoardPanel.PALETTE.length) {
                    Color mCol = BoardPanel.PALETTE[corner];
                    double mr = hr * 0.95;

                    RadialGradientPaint rgp = new RadialGradientPaint(
                            new Point2D.Double(px - mr * 0.35, py - mr * 0.45 * cosT),
                            (float) (mr * 1.45),
                            new float[]{0f, 0.40f, 1f},
                            new Color[]{tint(mCol, 0.65f), mCol, shade(mCol, 0.40f)}
                    );
                    g2.setPaint(rgp);
                    g2.fill(new Ellipse2D.Double(px - mr, py - mr * cosT, mr * 2, mr * 2 * cosT));

                    g2.setColor(new Color(255, 255, 255, 185));
                    g2.fill(new Ellipse2D.Double(px - mr / 2, py - mr * 0.6 * cosT, mr * 2 / 3, mr * 0.35 * cosT));
                }
            }
        }
    }

    // STYLE 3: 3D Round Disc Platform
    private static void drawStyle3_Disc3D(Graphics2D g2, int cx, int cy, int bw, int bh, double angle) {
        double rx = 150;
        double ry = 88;
        int slab = 14;

        // Soft drop shadow
        g2.setColor(new Color(15, 23, 42, 35));
        g2.fillOval((int) (cx - rx), (int) (cy - ry + slab + 10), (int) (rx * 2), (int) (ry * 2));

        // Side cylinder rim
        for (int y = slab; y >= 0; y--) {
            float ratio = (float) y / slab;
            Color rim = blend(new Color(0xEE, 0xF4, 0xFC), new Color(0xC5, 0xD8, 0xF0), ratio);
            g2.setColor(rim);
            g2.fillOval((int) (cx - rx), (int) (cy - ry + y), (int) (rx * 2), (int) (ry * 2));
        }
        g2.setColor(new Color(0x8E, 0x44, 0xE8, 140));
        g2.drawOval((int) (cx - rx), (int) (cy - ry + slab), (int) (rx * 2), (int) (ry * 2));

        // Top disc face
        g2.setPaint(new GradientPaint(cx, (float) (cy - ry), Color.WHITE, cx, (float) (cy + ry), new Color(0xF2, 0xF7, 0xFF)));
        g2.fillOval((int) (cx - rx), (int) (cy - ry), (int) (rx * 2), (int) (ry * 2));
        g2.setColor(new Color(0x8E, 0x44, 0xE8));
        g2.setStroke(new BasicStroke(2.8f));
        g2.drawOval((int) (cx - rx), (int) (cy - ry), (int) (rx * 2), (int) (ry * 2));

        // Inner Cyan ring
        g2.setColor(new Color(0x20, 0xBF, 0xEF, 140));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawOval((int) (cx - rx + 4), (int) (cy - ry + 2), (int) ((rx - 4) * 2), (int) ((ry - 2) * 2));

        // Cells and marbles projected onto disc
        double cosA = Math.cos(angle);
        double sinA = Math.sin(angle);
        double cs = 13.0;
        double hr = cs * 0.38;
        Color holeWell = new Color(0xE2, 0xEE, 0xF9);
        Color holeRim = new Color(0xBA, 0xE6, 0xFD);
        double tiltScale = (ry / rx);

        for (int r = 0; r < 17; r++) {
            for (int c = 0; c < 25; c++) {
                if (!BoardState.isValidPosition(r, c)) continue;

                double lx = (c - 12) * (cs / 2.0);
                double lz = (r - 8) * cs * 0.866;

                double rotX = lx * cosA + lz * sinA;
                double rotZ = -lx * sinA + lz * cosA;

                double px = cx + rotX;
                double py = cy + rotZ * tiltScale;

                g2.setColor(holeWell);
                g2.fill(new Ellipse2D.Double(px - hr, py - hr * tiltScale, hr * 2, hr * 2 * tiltScale));
                g2.setColor(holeRim);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new Ellipse2D.Double(px - hr, py - hr * tiltScale, hr * 2, hr * 2 * tiltScale));

                int corner = getStartingCorner(r, c);
                if (corner >= 0 && corner < BoardPanel.PALETTE.length) {
                    Color mCol = BoardPanel.PALETTE[corner];
                    double mr = hr * 0.95;

                    RadialGradientPaint rgp = new RadialGradientPaint(
                            new Point2D.Double(px - mr * 0.35, py - mr * 0.45 * tiltScale),
                            (float) (mr * 1.45),
                            new float[]{0f, 0.40f, 1f},
                            new Color[]{tint(mCol, 0.65f), mCol, shade(mCol, 0.40f)}
                    );
                    g2.setPaint(rgp);
                    g2.fill(new Ellipse2D.Double(px - mr, py - mr * tiltScale, mr * 2, mr * 2 * tiltScale));

                    g2.setColor(new Color(255, 255, 255, 185));
                    g2.fill(new Ellipse2D.Double(px - mr / 2, py - mr * 0.6 * tiltScale, mr * 2 / 3, mr * 0.35 * tiltScale));
                }
            }
        }
    }

    private static int getStartingCorner(int r, int c) {
        if (r <= 3) return 0;
        if (r >= 13) return 3;
        if (r <= 7 && c <= 6) return 5;
        if (r <= 7 && c >= 18) return 1;
        if (r >= 9 && c <= 6) return 4;
        if (r >= 9 && c >= 18) return 2;
        return -1;
    }

    private static Color tint(Color c, float factor) {
        int r = Math.min(255, (int) (c.getRed() + (255 - c.getRed()) * factor));
        int g = Math.min(255, (int) (c.getGreen() + (255 - c.getGreen()) * factor));
        int b = Math.min(255, (int) (c.getBlue() + (255 - c.getBlue()) * factor));
        return new Color(r, g, b, c.getAlpha());
    }

    private static Color shade(Color c, float factor) {
        int r = Math.max(0, (int) (c.getRed() * (1f - factor)));
        int g = Math.max(0, (int) (c.getGreen() * (1f - factor)));
        int b = Math.max(0, (int) (c.getBlue() * (1f - factor)));
        return new Color(r, g, b, c.getAlpha());
    }

    private static Color blend(Color c1, Color c2, float ratio) {
        float r = 1f - ratio;
        return new Color(
                (int) (c1.getRed() * r + c2.getRed() * ratio),
                (int) (c1.getGreen() * r + c2.getGreen() * ratio),
                (int) (c1.getBlue() * r + c2.getBlue() * ratio)
        );
    }
}
