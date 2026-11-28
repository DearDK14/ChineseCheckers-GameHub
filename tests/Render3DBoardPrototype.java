package tests;

import client.BoardPanel;
import model.BoardState;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Render3DBoardPrototype {

    public static class Rotating3DStarBoard extends JPanel {
        private double angle = 0.55; // Angle in radians
        private final double tilt = Math.toRadians(34.0); // 34 degree tilt towards viewer
        private final Timer rotateTimer;

        public Rotating3DStarBoard(int width, int height) {
            setPreferredSize(new Dimension(width, height));
            setMinimumSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
            setOpaque(false);

            rotateTimer = new Timer(25, e -> {
                angle = (angle + 0.014) % (Math.PI * 2);
                if (isShowing()) {
                    repaint();
                }
            });
            rotateTimer.start();
        }

        public void setAngle(double a) {
            this.angle = a;
        }

        private static class Point3D {
            double x, y, z;
            Point3D(double x, double y, double z) {
                this.x = x; this.y = y; this.z = z;
            }
        }

        private static class ProjPoint {
            double sx, sy, depth, scale;
            ProjPoint(double sx, double sy, double depth, double scale) {
                this.sx = sx; this.sy = sy; this.depth = depth; this.scale = scale;
            }
        }

        private ProjPoint project(Point3D p, double cx, double cy) {
            // 1. Rotate around vertical Y axis
            double cosA = Math.cos(angle);
            double sinA = Math.sin(angle);
            double rx = p.x * cosA + p.z * sinA;
            double rz = -p.x * sinA + p.z * cosA;
            double ry = p.y;

            // 2. Pitch / tilt angle around X axis
            double cosT = Math.cos(tilt);
            double sinT = Math.sin(tilt);
            double px = rx;
            double py = ry * cosT - rz * sinT;
            double pz = ry * sinT + rz * cosT;

            // 3. Perspective projection
            double dist = 420.0;
            double scale = dist / (dist - pz);
            double sx = cx + px * scale;
            double sy = cy - py * scale;

            return new ProjPoint(sx, sy, pz, scale);
        }

        private static class MarbleItem {
            ProjPoint proj;
            Color color;
            double radius;
            MarbleItem(ProjPoint proj, Color color, double radius) {
                this.proj = proj; this.color = color; this.radius = radius;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int w = getWidth();
            int h = getHeight();
            double cx = w / 2.0;
            double cy = h / 2.0 + 8.0;

            // Geometry constants
            double R_tip = 138.0;
            double R_val = R_tip / Math.sqrt(3.0); // ~79.6
            double slabH = 18.0; // Thickness of the 3D board slab

            // 1. Ground soft drop shadow below rotating board
            g2.setColor(new Color(15, 23, 42, 35));
            double shadowW = R_tip * 2.1;
            double shadowH = shadowW * Math.sin(tilt) * 0.95;
            g2.fill(new Ellipse2D.Double(cx - shadowW / 2.0, cy + 30.0, shadowW, shadowH));

            // Generate 12 star vertices for top (y = +slabH/2) and bottom (y = -slabH/2)
            Point3D[] topVerts3D = new Point3D[12];
            Point3D[] botVerts3D = new Point3D[12];
            ProjPoint[] topProj = new ProjPoint[12];
            ProjPoint[] botProj = new ProjPoint[12];

            for (int k = 0; k < 12; k++) {
                double rad = (k % 2 == 0) ? R_tip : R_val;
                double a = k * (Math.PI / 6.0) - Math.PI / 2.0;
                double bx = rad * Math.cos(a);
                double bz = rad * Math.sin(a);

                topVerts3D[k] = new Point3D(bx, slabH / 2.0, bz);
                botVerts3D[k] = new Point3D(bx, -slabH / 2.0, bz);

                topProj[k] = project(topVerts3D[k], cx, cy);
                botProj[k] = project(botVerts3D[k], cx, cy);
            }

            // 2. Draw 3D Side Facets (Thickness / Beveled Edges)
            for (int k = 0; k < 12; k++) {
                int next = (k + 1) % 12;

                ProjPoint p1 = botProj[k];
                ProjPoint p2 = botProj[next];
                ProjPoint p3 = topProj[next];
                ProjPoint p4 = topProj[k];

                // 2D Cross-product to test if facet faces the viewer
                double cross = (p2.sx - p1.sx) * (p4.sy - p1.sy) - (p2.sy - p1.sy) * (p4.sx - p1.sx);
                if (cross < 0) { // Facing viewer
                    Path2D.Double facet = new Path2D.Double();
                    facet.moveTo(p1.sx, p1.sy);
                    facet.lineTo(p2.sx, p2.sy);
                    facet.lineTo(p3.sx, p3.sy);
                    facet.lineTo(p4.sx, p4.sy);
                    facet.closePath();

                    // Directional lighting on side facet
                    double midDepth = (p1.depth + p2.depth) / 2.0;
                    double depthRatio = (midDepth + 100.0) / 200.0;
                    depthRatio = Math.max(0.0, Math.min(1.0, depthRatio));

                    Color sideBase = new Color(0x8B, 0x5C, 0xF6); // Violet slab base
                    Color sideLit = new Color(0xC4, 0xB5, 0xFD);
                    Color sideShade = new Color(0x5B, 0x21, 0xB6);

                    float fRatio = (float) depthRatio;
                    int rC = (int) (sideShade.getRed() + (sideLit.getRed() - sideShade.getRed()) * fRatio);
                    int gC = (int) (sideShade.getGreen() + (sideLit.getGreen() - sideShade.getGreen()) * fRatio);
                    int bC = (int) (sideShade.getBlue() + (sideLit.getBlue() - sideShade.getBlue()) * fRatio);

                    g2.setColor(new Color(rC, gC, bC));
                    g2.fill(facet);

                    // Edge outline
                    g2.setColor(new Color(0x4C, 0x1D, 0x95, 180));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.draw(facet);
                }
            }

            // 3. Draw Top Star Face (Glossy Porcelain / Candy Surface)
            Path2D.Double topFace = new Path2D.Double();
            topFace.moveTo(topProj[0].sx, topProj[0].sy);
            for (int k = 1; k < 12; k++) {
                topFace.lineTo(topProj[k].sx, topProj[k].sy);
            }
            topFace.closePath();

            // Gradient fill on top surface
            GradientPaint topGrad = new GradientPaint(
                    (float) (cx - 80), (float) (cy - 70), new Color(0xFF, 0xFD, 0xFA),
                    (float) (cx + 80), (float) (cy + 70), new Color(0xF3, 0xEE, 0xF8)
            );
            g2.setPaint(topGrad);
            g2.fill(topFace);

            // Double border rim on top face (Purple outer + Gold inner)
            g2.setColor(new Color(0xA8, 0x55, 0xF7));
            g2.setStroke(new BasicStroke(2.4f));
            g2.draw(topFace);

            // 4. Project and Draw 121 Holes on Top Surface
            double cellDist = 13.0; // Distance between adjacent cells
            List<MarbleItem> marbles = new ArrayList<>();

            for (int r = 0; r < BoardState.rows(); r++) {
                for (int c = 0; c < BoardState.cols(); c++) {
                    if (!BoardState.isValidPosition(r, c)) continue;

                    double hx = (c - 12) * (cellDist / 2.0);
                    double hz = (r - 8) * cellDist * 0.866;

                    Point3D holePt = new Point3D(hx, slabH / 2.0, hz);
                    ProjPoint hp = project(holePt, cx, cy);

                    double hr = 3.6 * hp.scale;
                    double hrY = hr * Math.sin(tilt);

                    // Draw recessed hole well
                    g2.setColor(new Color(0xDD, 0xDB, 0xEC));
                    g2.fill(new Ellipse2D.Double(hp.sx - hr, hp.sy - hrY, hr * 2, hrY * 2));
                    g2.setColor(new Color(0xB8, 0xB5, 0xD4));
                    g2.setStroke(new BasicStroke(0.8f));
                    g2.draw(new Ellipse2D.Double(hp.sx - hr, hp.sy - hrY, hr * 2, hrY * 2));

                    // Starting corner marble
                    int corner = getStartingCorner(r, c);
                    if (corner >= 0 && corner < BoardPanel.PALETTE.length) {
                        double mRadius = 4.8 * hp.scale;
                        Point3D marbleCenter = new Point3D(hx, slabH / 2.0 + 3.8, hz);
                        ProjPoint mp = project(marbleCenter, cx, cy);
                        marbles.add(new MarbleItem(mp, BoardPanel.PALETTE[corner], mRadius));
                    }
                }
            }

            // 5. Depth Sort Marbles (back to front) and Draw with 3D Gloss
            marbles.sort(Comparator.comparingDouble(m -> m.proj.depth));

            for (MarbleItem item : marbles) {
                ProjPoint mp = item.proj;
                double mr = item.radius;
                Color base = item.color;

                // Marble directional drop shadow on board
                g2.setColor(new Color(0, 0, 0, 75));
                g2.fill(new Ellipse2D.Double(mp.sx - mr * 0.85, mp.sy + mr * 0.45, mr * 1.7, mr * 0.85));

                // 3D Spherical Radial Gradient
                Color hi = tint(base, 0.65f);
                Color sh1 = shade(base, 0.50f);
                Color sh2 = shade(base, 0.25f);

                RadialGradientPaint rgp = new RadialGradientPaint(
                        new Point2D.Double(mp.sx - mr * 0.35, mp.sy - mr * 0.35),
                        (float) (mr * 1.45),
                        new float[]{0f, 0.40f, 0.80f, 1f},
                        new Color[]{hi, base, sh1, sh2}
                );
                g2.setPaint(rgp);
                g2.fill(new Ellipse2D.Double(mp.sx - mr, mp.sy - mr, mr * 2, mr * 2));

                // Specular Glass Reflection
                g2.setColor(new Color(255, 255, 255, 210));
                g2.fill(new Ellipse2D.Double(mp.sx - mr * 0.55, mp.sy - mr * 0.65, mr * 0.70, mr * 0.40));
            }

            g2.dispose();
        }

        private int getStartingCorner(int r, int c) {
            if (r <= 3) return 0;
            if (r >= 13) return 3;
            if (r <= 7 && c <= 6) return 5;
            if (r <= 7 && c >= 18) return 1;
            if (r >= 9 && c <= 6) return 4;
            if (r >= 9 && c >= 18) return 2;
            return -1;
        }

        private Color tint(Color c, float factor) {
            int r = Math.min(255, (int) (c.getRed() + (255 - c.getRed()) * factor));
            int g = Math.min(255, (int) (c.getGreen() + (255 - c.getGreen()) * factor));
            int b = Math.min(255, (int) (c.getBlue() + (255 - c.getBlue()) * factor));
            return new Color(r, g, b);
        }

        private Color shade(Color c, float factor) {
            int r = Math.max(0, (int) (c.getRed() * factor));
            int g = Math.max(0, (int) (c.getGreen() * factor));
            int b = Math.max(0, (int) (c.getBlue() * factor));
            return new Color(r, g, b);
        }
    }

    public static void main(String[] args) throws Exception {
        Rotating3DStarBoard board3d = new Rotating3DStarBoard(460, 310);
        board3d.setAngle(0.65); // Interesting diagonal 3D angle
        board3d.setSize(460, 310);
        board3d.doLayout();

        BufferedImage img = new BufferedImage(460, 310, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        board3d.paint(g2);
        g2.dispose();

        File out = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/test_3d_board.png");
        ImageIO.write(img, "png", out);
        System.out.println("Saved test_3d_board.png: " + out.length() + " bytes");
        System.exit(0);
    }
}
