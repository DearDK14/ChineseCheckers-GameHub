package tests;

import client.ChineseCheckersClient;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class RenderAllScreens {
    public static void main(String[] args) throws Exception {
        ChineseCheckersClient[] holder = new ChineseCheckersClient[1];

        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new ChineseCheckersClient();
            holder[0].addNotify();
            holder[0].setSize(1080, 850);
            holder[0].validate();
        });

        Thread.sleep(200);

        String[] cardNames = {
                "play_menu",
                "ai_difficulty",
                "settings",
                "connect",
                "login",
                "register",
                "lobby",
                "create_room",
                "join_room",
                "room",
                "game"
        };

        for (String card : cardNames) {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    // Access card layout
                    java.lang.reflect.Field cardsField = ChineseCheckersClient.class.getDeclaredField("cards");
                    cardsField.setAccessible(true);
                    JPanel cards = (JPanel) cardsField.get(holder[0]);

                    java.lang.reflect.Field layoutField = ChineseCheckersClient.class.getDeclaredField("cardLayout");
                    layoutField.setAccessible(true);
                    CardLayout cardLayout = (CardLayout) layoutField.get(holder[0]);

                    cardLayout.show(cards, card);
                    holder[0].validate();
                    holder[0].repaint();

                    int w = 1080;
                    int h = 850;
                    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g2 = img.createGraphics();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    holder[0].getContentPane().paint(g2);
                    g2.dispose();

                    File out = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/screen_" + card.toLowerCase() + ".png");
                    ImageIO.write(img, "png", out);
                    System.out.println("Saved screen_" + card.toLowerCase() + ".png");
                } catch (Exception e) {
                    System.err.println("Error rendering " + card + ": " + e.getMessage());
                }
            });
            Thread.sleep(100);
        }

        System.exit(0);
    }
}
