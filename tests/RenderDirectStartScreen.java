package tests;

import client.ChineseCheckersClient;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class RenderDirectStartScreen {
    public static void main(String[] args) throws Exception {
        ChineseCheckersClient[] clientHolder = new ChineseCheckersClient[1];

        SwingUtilities.invokeAndWait(() -> {
            clientHolder[0] = new ChineseCheckersClient();
            clientHolder[0].addNotify();
            clientHolder[0].setSize(1080, 850);
            clientHolder[0].validate();
        });

        Thread.sleep(300);

        SwingUtilities.invokeAndWait(() -> {
            try {
                int w = 1080;
                int h = 850;
                BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = img.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                clientHolder[0].getContentPane().paint(g2);
                g2.dispose();

                File out = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/screen_main_menu_3d.png");
                ImageIO.write(img, "png", out);
                System.out.println("Saved screen_main_menu_3d.png: " + out.length() + " bytes");
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        System.exit(0);
    }
}
