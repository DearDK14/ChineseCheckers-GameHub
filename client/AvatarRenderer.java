package client;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Vector avatar renderer for player profile pictures (Boy DP / Lady DP).
 */
public final class AvatarRenderer {

    public static final String AVATAR_BOY = "BOY";
    public static final String AVATAR_LADY = "LADY";

    private AvatarRenderer() {}

    public static void drawAvatar(Graphics2D g2, int x, int y, int size, String avatarType) {
        if (AVATAR_LADY.equalsIgnoreCase(avatarType)) {
            drawLadyAvatar(g2, x, y, size);
        } else {
            drawBoyAvatar(g2, x, y, size);
        }
    }

    public static void drawBoyAvatar(Graphics2D g2, int x, int y, int size) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.translate(x, y);

        double s = size / 100.0;
        Shape clip = new Ellipse2D.Double(2 * s, 2 * s, size - 4 * s, size - 4 * s);
        g.setClip(clip);

        // Background gradient (Ocean Azure)
        GradientPaint bg = new GradientPaint(0, 0, new Color(0x38, 0xBD, 0xF8), 0, (float) size, new Color(0x02, 0x6A, 0xA7));
        g.setPaint(bg);
        g.fillRect(0, 0, size, size);

        // Jacket & shirt
        g.setColor(new Color(0x0F, 0x2A, 0x4A));
        g.fillRoundRect((int) (16 * s), (int) (72 * s), (int) (68 * s), (int) (40 * s), (int) (24 * s), (int) (24 * s));
        g.setColor(new Color(0xEE, 0xF9, 0xFE));
        Polygon shirt = new Polygon();
        shirt.addPoint((int) (40 * s), (int) (72 * s));
        shirt.addPoint((int) (50 * s), (int) (88 * s));
        shirt.addPoint((int) (60 * s), (int) (72 * s));
        g.fillPolygon(shirt);

        // Neck & ears
        g.setColor(new Color(0xF3, 0xB6, 0x8C));
        g.fillRect((int) (44 * s), (int) (60 * s), (int) (12 * s), (int) (16 * s));

        g.setColor(new Color(0xFA, 0xC6, 0x9F));
        g.fillOval((int) (26 * s), (int) (43 * s), Math.max(3, (int) (10 * s)), Math.max(4, (int) (14 * s)));
        g.fillOval((int) (64 * s), (int) (43 * s), Math.max(3, (int) (10 * s)), Math.max(4, (int) (14 * s)));

        // Face & cheeks
        g.setColor(new Color(0xFA, 0xCE, 0xA8));
        g.fillRoundRect((int) (31 * s), (int) (30 * s), (int) (38 * s), (int) (40 * s), (int) (22 * s), (int) (26 * s));
        g.setColor(new Color(0xF4, 0x72, 0xB6, 60));
        g.fillOval((int) (33 * s), (int) (52 * s), Math.max(2, (int) (9 * s)), Math.max(2, (int) (6 * s)));
        g.fillOval((int) (58 * s), (int) (52 * s), Math.max(2, (int) (9 * s)), Math.max(2, (int) (6 * s)));

        // Eyes
        g.setColor(new Color(0x1E, 0x29, 0x3B));
        g.fillOval((int) (39 * s), (int) (46 * s), Math.max(2, (int) (5 * s)), Math.max(2, (int) (6 * s)));
        g.fillOval((int) (56 * s), (int) (46 * s), Math.max(2, (int) (5 * s)), Math.max(2, (int) (6 * s)));
        if (size >= 32) {
            g.setColor(Color.WHITE);
            g.fillOval((int) (40 * s), (int) (47 * s), Math.max(1, (int) (2 * s)), Math.max(1, (int) (2 * s)));
            g.fillOval((int) (57 * s), (int) (47 * s), Math.max(1, (int) (2 * s)), Math.max(1, (int) (2 * s)));
        }

        // Eyebrows & smile
        g.setColor(new Color(0x33, 0x22, 0x18));
        g.setStroke(new BasicStroke(Math.max(1.0f, (float) (2.2 * s)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) (38 * s), (int) (42 * s), (int) (45 * s), (int) (42 * s));
        g.drawLine((int) (55 * s), (int) (42 * s), (int) (62 * s), (int) (42 * s));

        g.setColor(new Color(0xB9, 0x1C, 0x1C));
        g.setStroke(new BasicStroke(Math.max(1.0f, (float) (2.2 * s)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc((int) (44 * s), (int) (54 * s), (int) (12 * s), (int) (8 * s), 200, 140);

        // Hair
        g.setColor(new Color(0x3B, 0x22, 0x13));
        Path2D.Double hair = new Path2D.Double();
        hair.moveTo(27 * s, 42 * s);
        hair.curveTo(26 * s, 22 * s, 46 * s, 16 * s, 68 * s, 20 * s);
        hair.curveTo(75 * s, 24 * s, 74 * s, 38 * s, 72 * s, 42 * s);
        hair.curveTo(68 * s, 32 * s, 64 * s, 30 * s, 54 * s, 30 * s);
        hair.curveTo(42 * s, 30 * s, 36 * s, 35 * s, 27 * s, 42 * s);
        hair.closePath();
        g.fill(hair);

        Path2D.Double tuft = new Path2D.Double();
        tuft.moveTo(32 * s, 32 * s);
        tuft.curveTo(40 * s, 28 * s, 48 * s, 32 * s, 50 * s, 37 * s);
        tuft.curveTo(44 * s, 35 * s, 38 * s, 37 * s, 32 * s, 32 * s);
        tuft.closePath();
        g.fill(tuft);

        g.setClip(null);

        g.setColor(new Color(0x02, 0x84, 0xC7));
        g.setStroke(new BasicStroke(Math.max(1.2f, (float) (2.4 * s))));
        g.drawOval(1, 1, size - 2, size - 2);

        g.setColor(new Color(255, 255, 255, 140));
        g.setStroke(new BasicStroke(Math.max(1.0f, (float) (1.5 * s))));
        g.drawArc((int) (3 * s), (int) (3 * s), (int) (size - 6 * s), (int) (size - 6 * s), 60, 65);

        g.dispose();
    }

    public static void drawLadyAvatar(Graphics2D g2, int x, int y, int size) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.translate(x, y);

        double s = size / 100.0;
        Shape clip = new Ellipse2D.Double(2 * s, 2 * s, size - 4 * s, size - 4 * s);
        g.setClip(clip);

        // Background gradient (Tropical Coral / Rose Violet)
        GradientPaint bg = new GradientPaint(0, 0, new Color(0xF4, 0x72, 0xB6), 0, (float) size, new Color(0x93, 0x33, 0xEA));
        g.setPaint(bg);
        g.fillRect(0, 0, size, size);

        // Back hair & top
        g.setColor(new Color(0x4A, 0x20, 0x14));
        g.fillRoundRect((int) (20 * s), (int) (34 * s), (int) (60 * s), (int) (62 * s), (int) (32 * s), (int) (32 * s));

        g.setColor(new Color(0xEC, 0x48, 0x99));
        g.fillRoundRect((int) (18 * s), (int) (74 * s), (int) (64 * s), (int) (36 * s), (int) (22 * s), (int) (22 * s));
        g.setColor(new Color(0xFA, 0xCE, 0xA8));
        g.fillOval((int) (38 * s), (int) (70 * s), (int) (24 * s), (int) (16 * s));

        g.setColor(new Color(0xF3, 0xB6, 0x8C));
        g.fillRect((int) (44 * s), (int) (60 * s), (int) (12 * s), (int) (15 * s));

        if (size >= 32) {
            g.setColor(Color.WHITE);
            for (int i = 0; i < 5; i++) {
                g.fillOval((int) ((41 + i * 4.5) * s), (int) (73 * s), Math.max(2, (int) (3.5 * s)), Math.max(2, (int) (3.5 * s)));
            }
        }

        // Ears + Pearl Earrings
        g.setColor(new Color(0xFA, 0xC6, 0x9F));
        g.fillOval((int) (26 * s), (int) (44 * s), Math.max(3, (int) (9 * s)), Math.max(4, (int) (13 * s)));
        g.fillOval((int) (65 * s), (int) (44 * s), Math.max(3, (int) (9 * s)), Math.max(4, (int) (13 * s)));
        g.setColor(new Color(255, 255, 255, 230));
        g.fillOval((int) (27 * s), (int) (54 * s), Math.max(2, (int) (4 * s)), Math.max(2, (int) (4 * s)));
        g.fillOval((int) (69 * s), (int) (54 * s), Math.max(2, (int) (4 * s)), Math.max(2, (int) (4 * s)));

        // Face & blush
        g.setColor(new Color(0xFA, 0xCE, 0xA8));
        g.fillRoundRect((int) (32 * s), (int) (31 * s), (int) (36 * s), (int) (38 * s), (int) (20 * s), (int) (24 * s));
        g.setColor(new Color(0xFB, 0x71, 0x85, 80));
        g.fillOval((int) (34 * s), (int) (52 * s), Math.max(2, (int) (9 * s)), Math.max(2, (int) (6 * s)));
        g.fillOval((int) (57 * s), (int) (52 * s), Math.max(2, (int) (9 * s)), Math.max(2, (int) (6 * s)));

        // Eyes & eyelashes
        g.setColor(new Color(0x1E, 0x29, 0x3B));
        g.fillOval((int) (39 * s), (int) (46 * s), Math.max(2, (int) (5 * s)), Math.max(2, (int) (6 * s)));
        g.fillOval((int) (56 * s), (int) (46 * s), Math.max(2, (int) (5 * s)), Math.max(2, (int) (6 * s)));
        if (size >= 32) {
            g.setStroke(new BasicStroke(Math.max(1.0f, (float) (1.5 * s)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine((int) (38 * s), (int) (45 * s), (int) (35 * s), (int) (44 * s));
            g.drawLine((int) (61 * s), (int) (45 * s), (int) (64 * s), (int) (44 * s));
            g.setColor(Color.WHITE);
            g.fillOval((int) (40 * s), (int) (47 * s), Math.max(1, (int) (2 * s)), Math.max(1, (int) (2 * s)));
            g.fillOval((int) (57 * s), (int) (47 * s), Math.max(1, (int) (2 * s)), Math.max(1, (int) (2 * s)));
        }

        // Eyebrows & smile
        g.setColor(new Color(0x4A, 0x20, 0x14));
        g.setStroke(new BasicStroke(Math.max(1.0f, (float) (1.8 * s)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc((int) (38 * s), (int) (40 * s), (int) (8 * s), (int) (5 * s), 20, 140);
        g.drawArc((int) (54 * s), (int) (40 * s), (int) (8 * s), (int) (5 * s), 20, 140);

        g.setColor(new Color(0xE1, 0x1D, 0x48));
        g.setStroke(new BasicStroke(Math.max(1.0f, (float) (2.2 * s)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc((int) (44 * s), (int) (54 * s), (int) (12 * s), (int) (8 * s), 200, 140);

        // Front bangs & flower
        g.setColor(new Color(0x5A, 0x27, 0x17));
        Path2D.Double bangs = new Path2D.Double();
        bangs.moveTo(27 * s, 44 * s);
        bangs.curveTo(26 * s, 21 * s, 48 * s, 17 * s, 72 * s, 22 * s);
        bangs.curveTo(76 * s, 25 * s, 74 * s, 44 * s, 72 * s, 48 * s);
        bangs.curveTo(68 * s, 36 * s, 60 * s, 33 * s, 48 * s, 33 * s);
        bangs.curveTo(36 * s, 33 * s, 30 * s, 38 * s, 27 * s, 44 * s);
        bangs.closePath();
        g.fill(bangs);

        g.setColor(new Color(0xFE, 0xF0, 0x8A));
        g.fillOval((int) (66 * s), (int) (28 * s), Math.max(3, (int) (8 * s)), Math.max(3, (int) (8 * s)));
        g.setColor(new Color(0xF4, 0x3F, 0x5E));
        g.fillOval((int) (68 * s), (int) (30 * s), Math.max(2, (int) (4 * s)), Math.max(2, (int) (4 * s)));

        g.setClip(null);

        g.setColor(new Color(0xEC, 0x48, 0x99));
        g.setStroke(new BasicStroke(Math.max(1.2f, (float) (2.4 * s))));
        g.drawOval(1, 1, size - 2, size - 2);

        g.setColor(new Color(255, 255, 255, 140));
        g.setStroke(new BasicStroke(Math.max(1.0f, (float) (1.5 * s))));
        g.drawArc((int) (3 * s), (int) (3 * s), (int) (size - 6 * s), (int) (size - 6 * s), 60, 65);

        g.dispose();
    }
}
