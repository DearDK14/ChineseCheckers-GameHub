package tests;

import client.BoardPanel;
import model.BoardState;
import server.games.chinesecheckers.Board;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

public class RenderMultiJumpScreen {
    public static void main(String[] args) throws Exception {
        // Setup board where a 2-stage multi-jump just executed: (4, 12) -> (8, 8)
        Board board = new Board(Arrays.asList("You", "Computer"));

        // Obstacles at (5, 11) and (7, 9)
        board.movePiece(13, 9, 5, 11);
        board.movePiece(13, 11, 7, 9);

        // Piece moved from (4, 12) to landing (8, 8)
        board.movePiece(0, 12, 8, 8);

        BoardState bState = BoardState.parse(board.getBoardState().toString());

        BoardPanel panel = new BoardPanel();
        panel.setMyUsername("You");
        panel.updateState(bState, "You");

        // Set last move indicating the multi-jump from (4, 12) to (8, 8)
        panel.setLastMove(4, 12, 8, 8);

        panel.setSize(800, 750);
        panel.doLayout();

        BufferedImage img = new BufferedImage(800, 750, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        panel.paint(g2);
        g2.dispose();

        File out = new File("C:/Users/Dinesh/.gemini/antigravity/brain/fd593024-c718-41b7-992d-53140a2d8235/screen_multijump_path.png");
        ImageIO.write(img, "png", out);
        System.out.println("Saved screen_multijump_path.png successfully: " + out.length() + " bytes");
        System.exit(0);
    }
}
