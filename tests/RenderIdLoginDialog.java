package tests;

import client.ChineseCheckersClient;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class RenderIdLoginDialog {
    public static void main(String[] args) throws Exception {
        ChineseCheckersClient[] clientHolder = new ChineseCheckersClient[1];

        SwingUtilities.invokeAndWait(() -> {
            clientHolder[0] = new ChineseCheckersClient();
            clientHolder[0].setSize(1080, 850);
            clientHolder[0].addNotify();
            clientHolder[0].validate();
        });

        Thread.sleep(300);

        SwingUtilities.invokeLater(() -> {
            try {
                // Trigger showIdLoginDialog via reflection
                java.lang.reflect.Method m = ChineseCheckersClient.class.getDeclaredMethod("showIdLoginDialog");
                m.setAccessible(true);
                m.invoke(clientHolder[0]);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        Thread.sleep(600);

        SwingUtilities.invokeAndWait(() -> {
            try {
                // Find visible JDialog
                for (Window w : Window.getWindows()) {
                    if (w instanceof JDialog && w.isShowing()) {
                        JDialog dlg = (JDialog) w;
                        BufferedImage img = new BufferedImage(dlg.getWidth(), dlg.getHeight(), BufferedImage.TYPE_INT_ARGB);
                        Graphics2D g2 = img.createGraphics();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        dlg.paint(g2);
                        g2.dispose();

                        File out = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/screen_id_login_dialog.png");
                        ImageIO.write(img, "png", out);
                        System.out.println("Saved screen_id_login_dialog.png: " + out.length() + " bytes");
                        dlg.dispose();
                        break;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        System.exit(0);
    }
}
