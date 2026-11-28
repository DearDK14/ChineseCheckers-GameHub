package tests;

import client.BoardPanel;
import model.BoardState;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class RenderAnimatedCardTest {

    public static void main(String[] args) throws Exception {
        int w = 1080;
        int h = 850;

        // Render at 4 different rotation angles (0 deg, 30 deg, 60 deg, 90 deg)
        double[] angles = {0.0, Math.PI / 6.0, Math.PI / 3.0, Math.PI / 2.0};
        for (int i = 0; i < angles.length; i++) {
            BufferedImage img = renderCardFrame(w, h, angles[i]);
            File out = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/test_rot_angle_" + i + ".png");
            ImageIO.write(img, "png", out);
            System.out.println("Saved angle " + i + ": " + out.length() + " bytes");
        }

        System.exit(0);
    }

    private static BufferedImage renderCardFrame(int w, int h, double angle) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // Sky blue background
        GradientPaint bg = new GradientPaint(0, 0, new Color(0xBD, 0xEB, 0xFF), 0, h, new Color(0x85, 0xCD, 0xFD));
        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);

        int cx = w / 2;
        int cy = 385;
        int bw = 380;
        int bh = 255;

        // 1. Soft Dimensional Multi-layer Drop Shadow
        for (int i = 10; i >= 2; i -= 2) {
            g2.setColor(new Color(15, 23, 42, 10));
            g2.fillRoundRect(cx - bw / 2 - i, cy - bh / 2 - i / 2 + 8, bw + i * 2, bh + i, 36, 36);
        }

        // 2. White candy card plate with delicate ice-blue bottom tint
        GradientPaint plate = new GradientPaint(
                cx, cy - bh / 2, Color.WHITE,
                cx, cy + bh / 2, new Color(0xF2, 0xF8, 0xFF)
        );
        g2.setPaint(plate);
        g2.fillRoundRect(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34);

        // 3. Candy Purple Outer Rim (#8E44E8) + Cyan Inner Accent (#20BFEF)
        g2.setColor(new Color(0x8E, 0x44, 0xE8));
        g2.setStroke(new BasicStroke(2.8f));
        g2.drawRoundRect(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34);

        g2.setColor(new Color(0x20, 0xBF, 0xEF, 140));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawRoundRect(cx - bw / 2 + 3, cy - bh / 2 + 3, bw - 6, bh - 6, 30, 30);

        // 4. Subtle inner corner shine
        g2.setColor(new Color(255, 255, 255, 180));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(cx - bw / 2 + 4, cy - bh / 2 + 4, bw - 8, bh - 8, 28, 28);

        // 5. Star board inside card with smooth continuous rotation
        double cs = 14.2;
        double hr = cs * 0.38;
        Color holeWell = new Color(0xE2, 0xEE, 0xF9);
        Color holeRim = new Color(0xBA, 0xE6, 0xFD);

        double cosA = Math.cos(angle);
        double sinA = Math.sin(angle);

        // Draw 121 cells
        for (int r = 0; r < 17; r++) {
            for (int c = 0; c < 25; c++) {
                if (!BoardState.isValidPosition(r, c)) continue;

                double lx = (c - 12) * (cs / 2.0);
                double ly = (r - 8) * cs * 0.866;

                double rx = lx * cosA - ly * sinA;
                double ry = lx * sinA + ly * cosA;

                double px = cx + rx;
                double py = cy + ry;

                // Hole well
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

                    // Marble 3D Sphere Radial Gradient
                    Color hi = tint(mCol, 0.65f);
                    Color sh = shade(mCol, 0.40f);
                    RadialGradientPaint rgp = new RadialGradientPaint(
                            new Point2D.Double(px - mr * 0.35, py - mr * 0.38),
                            (float) (mr * 1.45),
                            new float[]{0f, 0.40f, 1f},
                            new Color[]{hi, mCol, sh}
                    );
                    g2.setPaint(rgp);
                    g2.fill(new Ellipse2D.Double(px - mr, py - mr, mr * 2, mr * 2));

                    // Specular Highlight
                    g2.setColor(new Color(255, 255, 255, 185));
                    g2.fill(new Ellipse2D.Double(px - mr / 2, py - mr * 2 / 3, mr * 2 / 3, mr / 3));
                }
            }
        }

        // 6. Play Now button directly below board
        int btnY = 535;
        drawPillButton(g2, cx - 155, btnY, 310, 52, "▶   PLAY NOW", new Color(0x8E, 0x44, 0xE8), new Color(0xFF, 0x5F, 0xA2));

        // 7. Settings and How to Play below Play Now
        int secY = 605;
        drawPillButton(g2, cx - 180, secY, 172, 42, "⚙️   SETTINGS", new Color(0x20, 0xBF, 0xEF), new Color(0x45, 0xCD, 0xF2));
        drawPillButton(g2, cx + 8, secY, 172, 42, "📖   HOW TO PLAY", new Color(0xFF, 0xD2, 0x1F), new Color(0xFF, 0xDC, 0x4D));

        g2.dispose();
        return img;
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
}
