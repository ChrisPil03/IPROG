import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.event.MouseEvent;

public class GameView extends JPanel{
    
    private static final int SQUARE_SIZE = 64;
    private static final Color LIGHT = new Color(240, 217,181);
    private static final Color DARK = new Color(181, 136, 99);
    private static final Color HIGHLIGHT = new Color(247, 247, 105, 180);

    private final ChessClient client;
    private final boolean isWhite;

    private final SquarePanel[][] squares = new SquarePanel[8][8];
    private int[][] pendingBoard = new int[8][8];
    private int pendingRow = 0;

    private String selectedFrom = null;
    private boolean myTurn = false;
    private boolean gameOver = false;

    private JLabel statusLabel;
    private JTextArea chatArea;
    private BufferedImage spriteSheet;

    public GameView(ChessClient client, boolean isWhite) {
        this.client  = client;
        this.isWhite = isWhite;
        loadSpriteSheet();
        buildUI();
    }

    private void loadSpriteSheet() {
        try {
        spriteSheet = ImageIO.read(new File("Chess_Pieces_SpriteSheet.png"));
        } catch (Exception e) {
            System.err.println("Failed to load chess pieces: " + e.getMessage());
        }
    }

    private void buildUI() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
 
        // --- Chess board ---
        JPanel boardPanel = new JPanel(new GridLayout(8, 8));
        boardPanel.setPreferredSize(new Dimension(SQUARE_SIZE * 8, SQUARE_SIZE * 8));
 
        // If player is black, flip the board so black pieces are at bottom
        if (isWhite) {
            for (int row = 7; row >= 0; row--)
                for (int col = 0; col < 8; col++)
                    boardPanel.add(createSquare(row, col));
        } else {
            for (int row = 0; row < 8; row++)
                for (int col = 7; col >= 0; col--)
                    boardPanel.add(createSquare(row, col));
        }
 
        statusLabel = new JLabel("Waiting for game to start...", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
 
        JPanel leftSection = new JPanel(new BorderLayout(5, 5));
        leftSection.add(boardPanel,   BorderLayout.CENTER);
        leftSection.add(statusLabel,  BorderLayout.SOUTH);
 
        // --- Chat panel ---
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setPreferredSize(new Dimension(220, 0));
 
        JTextField chatInput = new JTextField();
        JButton    sendBtn   = new JButton("Send");
 
        ActionListener sendAction = e -> {
            String text = chatInput.getText().trim();
            if (!text.isEmpty()) {
                client.sendChat(text);
                chatInput.setText("");
            }
        };
        sendBtn.addActionListener(sendAction);
        chatInput.addActionListener(sendAction);
 
        JPanel chatBottom = new JPanel(new BorderLayout(4, 0));
        chatBottom.add(chatInput, BorderLayout.CENTER);
        chatBottom.add(sendBtn,   BorderLayout.EAST);
 
        JPanel chatPanel = new JPanel(new BorderLayout(5, 5));
        chatPanel.add(new JLabel("Chat"), BorderLayout.NORTH);
        chatPanel.add(chatScroll,          BorderLayout.CENTER);
        chatPanel.add(chatBottom,          BorderLayout.SOUTH);
 
        add(leftSection, BorderLayout.CENTER);
        add(chatPanel,   BorderLayout.EAST);
    }
 
    /**
     * Skapar en SquarePanel för given rad och kolumn.
     */
    private SquarePanel createSquare(int row, int col) {
        SquarePanel sq = new SquarePanel(row, col);
        squares[row][col] = sq;
        return sq;
    }

    public void startBoardUpdate() {
        pendingBoard = new int[8][8];
        pendingRow   = 0;
    }

    public void addBoardRow(int[] row) {
        if (pendingRow < 8) {
            pendingBoard[pendingRow] = row;
            pendingRow++;
        }
    }
    
    public void finishBoardUpdate() {
        SwingUtilities.invokeLater(() -> {
            for (int r = 0; r < 8; r++)
                for (int c = 0; c < 8; c++)
                    squares[r][c].setPiece(cropPiece(pendingBoard[r][c]));
            repaint();
        });
    }

    public void setTurn(boolean isMyTurn) {
        SwingUtilities.invokeLater(() -> {
            myTurn = isMyTurn && !gameOver;
            statusLabel.setText(myTurn ? "Your turn!" : "Opponents turn...");
        });
    }
 
    public void showStatus(String text) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(text));
    }
 
    public void appendChat(String text) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(text + "\n");
            chatArea.setCaretPosition(chatArea.getText().length());
        });
    }

    public void resetTurn() {
        SwingUtilities.invokeLater(() -> {
            myTurn = true;
            selectedFrom = null;
            clearHighlights();
        });
    }
 
    public void setGameOver() {
        SwingUtilities.invokeLater(() -> {
            gameOver = true;
            myTurn   = false;
            statusLabel.setText("Game Over");
        });
    }

    private void onSquareClicked(int row, int col, SquarePanel pane) {
        if (!myTurn || gameOver) return;
 
        String clicked = row + "," + col;
 
        if (selectedFrom == null) {
            // First click - select this square
            selectedFrom = clicked;
            pane.setHighlighted(true);
            pane.repaint();
        } else {
            // Second click - send the move
            String[] parts = selectedFrom.split(",");
            int fromRow = Integer.parseInt(parts[0]);
            int fromCol = Integer.parseInt(parts[1]);
            client.sendMove(fromRow, fromCol, row, col);
            clearHighlights();
            selectedFrom = null;
            myTurn = false; // wait for server confirmation
        }
    }
 
    private void clearHighlights() {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++)
                squares[r][c].setHighlighted(false);
        repaint();
    }

    private Image cropPiece(int pieceCode) {
        if (spriteSheet == null || pieceCode == ChessBoard.EMPTY) return null;
 
        int col = pieceCol(pieceCode);
        int row = pieceCode <= ChessBoard.WHITE_PAWN ? 0 : 1; // row 0=white, row 1=black
 
        int cellW = spriteSheet.getWidth()  / 6;
        int cellH = spriteSheet.getHeight() / 2;
 
        BufferedImage cropped = spriteSheet.getSubimage(col * cellW, row * cellH, cellW, cellH);
        return cropped.getScaledInstance(SQUARE_SIZE - 4, SQUARE_SIZE - 4, Image.SCALE_SMOOTH);
    }

    private int pieceCol(int pieceCode) {
        int normalized = pieceCode <= ChessBoard.WHITE_PAWN ? pieceCode : pieceCode - 6;
        switch (normalized) {
            case ChessBoard.WHITE_KING:   return 0;
            case ChessBoard.WHITE_QUEEN:  return 1;
            case ChessBoard.WHITE_BISHOP: return 2;
            case ChessBoard.WHITE_KNIGHT: return 3;
            case ChessBoard.WHITE_ROOK:   return 4;
            case ChessBoard.WHITE_PAWN:   return 5;
            default: return 0;
        }
    }

    private class SquarePanel extends JPanel {
 
        private final int row, col;
        private Image piece       = null;
        private boolean highlighted = false;
 
        public SquarePanel(int row, int col) {
            this.row = row;
            this.col = col;
            setPreferredSize(new Dimension(SQUARE_SIZE, SQUARE_SIZE));
            addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    onSquareClicked(row, col, SquarePanel.this);
                }
            });
        }
 
        public void setPiece(Image img)         { this.piece = img; }
        public void setHighlighted(boolean on)  { this.highlighted = on; }
 
        @Override
        protected void paintComponent(Graphics g) {
            // Background color
            g.setColor((row + col) % 2 == 0 ? LIGHT : DARK);
            g.fillRect(0, 0, getWidth(), getHeight());
 
            // Yellow highlight when selected
            if (highlighted) {
                g.setColor(HIGHLIGHT);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
 
            // Draw piece image centered in the square
            if (piece != null) {
                int x = (getWidth()  - (SQUARE_SIZE - 4)) / 2;
                int y = (getHeight() - (SQUARE_SIZE - 4)) / 2;
                g.drawImage(piece, x, y, this);
            }
        }
    }
}
