import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import java.awt.event.MouseEvent;

public class GameView extends JPanel{
    
    private static final int SQUARE_SIZE = 64;
    private static final Color LIGHT = new Color(240, 217,181);
    private static final Color DARK = new Color(181, 136, 99);
    private static final Color HIGHLIGHT = new Color(247, 247, 105, 180);
    private static final Color LEGAL_MOVE = new Color(0, 180, 0, 120);
    private static final Color LEGAL_CAP = new Color(200, 0, 0, 120);
    private static final Color LABEL_BG   = new Color(100, 70, 40);
    private static final Font  TIMER_FONT = new Font("Monospaced", Font.BOLD, 18);

    private final ChessClient client;
    private final boolean isWhite;
    private final String ownName;
    private final String opponentName;

    private final SquarePanel[][] squares = new SquarePanel[8][8];
    private int[][] currentBoard = new int[8][8];
    private ChessBoard localBoard = new ChessBoard();
    private int[][] pendingBoard = new int[8][8];
    private int pendingRow = 0;

    private String selectedFrom = null;
    private boolean myTurn = false;
    private boolean gameOver = false;
    private JButton resignButton;
    private JLayeredPane boardLayeredPane;

    private JLabel statusLabel;
    private JTextArea chatArea;
    private BufferedImage spriteSheet;

    private DefaultListModel<String> moveListModel = new DefaultListModel<>();
    private JList<String> historyList;
    private int fullMoveNumber = 1;
    private boolean whiteMovedThisTurn = false;

    private JLabel whiteTimerLabel;
    private JLabel blackTimerLabel;
    private int whiteSeconds;
    private int blackSeconds;
    private javax.swing.Timer swingTimer;
    private static final int TIMER_SECONDS = 10 * 60;

    public GameView(ChessClient client, boolean isWhite, String ownName, String opponentName) {
        this.client  = client;
        this.isWhite = isWhite;
        this.ownName = ownName;
        this.opponentName = opponentName;
        loadSpriteSheet();
        buildUI();
        initTimer();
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
 
        add(buildBoardSection(), BorderLayout.CENTER);
        add(buildRightPanel(),   BorderLayout.EAST);
    }

    private JLabel makeNameLabel(String name) {
        JLabel lbl = new JLabel(name, SwingConstants.LEFT);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        lbl.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        return lbl;
    }

    private JPanel buildBoardSection() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 4));
 
        // --- Board grid ---
        JPanel boardGrid = new JPanel(new GridLayout(8, 8));
        boardGrid.setOpaque(false);
 
        if (isWhite) {
            for (int row = 7; row >= 0; row--)
                for (int col = 0; col < 8; col++)
                    boardGrid.add(createSquare(row, col));
        } else {
            for (int row = 0; row < 8; row++)
                for (int col = 7; col >= 0; col--)
                    boardGrid.add(createSquare(row, col));
        }
 
        JPanel scalingBoard = new JPanel(null) {
            @Override
            public void doLayout() {
                int size = Math.min(getWidth(), getHeight());
                int x    = (getWidth()  - size) / 2;
                int y    = (getHeight() - size) / 2;
                boardGrid.setBounds(x, y, size, size);
                int sq = size / 8;
                for (int r = 0; r < 8; r++)
                    for (int c = 0; c < 8; c++)
                        squares[r][c].setCurrentSize(sq);
            }
        };
        scalingBoard.setBackground(LABEL_BG);
        scalingBoard.add(boardGrid);

        boardLayeredPane = new JLayeredPane() {
            @Override
            public void doLayout() {
                for (java.awt.Component c : getComponents())
                    c.setBounds(0, 0, getWidth(), getHeight());
            }
        };
        boardLayeredPane.add(scalingBoard, JLayeredPane.DEFAULT_LAYER);
 
        // --- Timer + name rows ---
        // White timer: white bg black text. Black timer: black bg white text.
        whiteTimerLabel = makeTimerLabel("White", Color.WHITE, Color.BLACK);
        blackTimerLabel = makeTimerLabel("Black", Color.BLACK, Color.WHITE);
 
        // Opponent is on top, own is on bottom
        JLabel opponentTimer = isWhite ? blackTimerLabel : whiteTimerLabel;
        JLabel ownTimer      = isWhite ? whiteTimerLabel : blackTimerLabel;
        String opponentN     = opponentName;
        String ownN          = ownName;
 
        JPanel northRow = new JPanel(new GridLayout(1, 3, 10, 10));
        northRow.add(makeNameLabel(opponentN), BorderLayout.WEST);
        northRow.add(new JLabel(), BorderLayout.CENTER);
        northRow.add(wrapTimer(opponentTimer), BorderLayout.EAST);
 
        statusLabel = new JLabel("Waiting for game to start...", SwingConstants.LEFT);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
 
        JPanel southRow = new JPanel(new GridLayout(1, 3, 10, 10));
        southRow.add(makeNameLabel(ownN), BorderLayout.WEST);
        southRow.add(statusLabel, BorderLayout.CENTER);
        southRow.add(wrapTimer(ownTimer), BorderLayout.EAST);
 
        wrapper.add(northRow, BorderLayout.NORTH);
        wrapper.add(boardLayeredPane, BorderLayout.CENTER);
        wrapper.add(southRow, BorderLayout.SOUTH);
        return wrapper;
    }
 
    /**
     * Right panel layout:
     *   NORTH:  opponent timer (above board level)
     *   CENTER: move history + chat
     *   SOUTH:  own timer (below board level) + "New Game" button
     *
     * Timer colors: white player = white background, black player = black background.
     * Opponent timer is always on top, own timer always on bottom.
     */
    private JPanel buildRightPanel() {
        // Move history
        JList<String> moveList = new JList<>(moveListModel);
        moveList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        historyList = moveList;
        JScrollPane moveScroll = new JScrollPane(moveList);
        moveScroll.setBorder(BorderFactory.createTitledBorder("Move history"));
        moveScroll.setPreferredSize(new Dimension(220, 150));
 
        // Chat
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createTitledBorder("Chat"));
 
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
 
        JPanel chatInputPanel = new JPanel(new BorderLayout(4, 0));
        chatInputPanel.add(chatInput, BorderLayout.CENTER);
        chatInputPanel.add(sendBtn,   BorderLayout.EAST);
 
        JPanel middlePanel = new JPanel(new BorderLayout(0, 4));
        middlePanel.add(moveScroll,     BorderLayout.NORTH);
        middlePanel.add(chatScroll,     BorderLayout.CENTER);
        middlePanel.add(chatInputPanel, BorderLayout.SOUTH);

        resignButton = new JButton("⚐ Resign");
        resignButton.setToolTipText("Forfeit the game");
        resignButton.setForeground(new Color(180, 30, 30));
        resignButton.addActionListener(e -> {
            int confirm = javax.swing.JOptionPane.showConfirmDialog(
                this, "Are you sure you want to resign?",
                "Resign", javax.swing.JOptionPane.YES_NO_OPTION);
            if (confirm == javax.swing.JOptionPane.YES_OPTION) {
                client.sendResign();
            }
        });
 
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setPreferredSize(new Dimension(230, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        panel.add(middlePanel, BorderLayout.CENTER);
        panel.add(resignButton,  BorderLayout.SOUTH);
 
        return panel;
    }
 
    private JLabel makeTimerLabel(String colorName, Color bg, Color fg) {
        JLabel lbl = new JLabel(colorName + ":  " + formatTime(TIMER_SECONDS), SwingConstants.CENTER);
        lbl.setFont(TIMER_FONT);
        lbl.setOpaque(true);
        lbl.setBackground(bg);
        lbl.setForeground(fg);
        lbl.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
        lbl.setPreferredSize(new Dimension(220, 36));
        return lbl;
    }
 
    private JPanel wrapTimer(JLabel lbl) {
        JPanel p = new JPanel(new BorderLayout());
        p.add(lbl, BorderLayout.CENTER);
        return p;
    }

    private void initTimer() {
        whiteSeconds = TIMER_SECONDS;
        blackSeconds = TIMER_SECONDS;
 
        // Swing timer ticks every second
        swingTimer = new Timer(1000, e -> tickTimer());
    }

    private void tickTimer() {
        if (myTurn) {
            if (isWhite) {
                whiteSeconds--;
                if (whiteSeconds <= 0) { whiteSeconds = 0; swingTimer.stop(); timeIsOut(); }
                whiteTimerLabel.setText("White:  " + formatTime(whiteSeconds));
            } else {
                blackSeconds--;
                if (blackSeconds <= 0) { blackSeconds = 0; swingTimer.stop(); timeIsOut(); }
                blackTimerLabel.setText("Black:  " + formatTime(blackSeconds));
            }
        } else {
            if (isWhite) {
                blackSeconds--;
                if (blackSeconds <= 0) { blackSeconds = 0; swingTimer.stop(); }
                blackTimerLabel.setText("Black:  " + formatTime(blackSeconds));
            } else {
                whiteSeconds--;
                if (whiteSeconds <= 0) { whiteSeconds = 0; swingTimer.stop(); }
                whiteTimerLabel.setText("White:  " + formatTime(whiteSeconds));
            }
        }
    }

    private void timeIsOut() {
        statusLabel.setText("Time's up! You lost on time.");
        gameOver = true;
        myTurn   = false;
    }

    private String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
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
            for (int r = 0; r < 8; r++) {
                for (int c = 0; c < 8; c++) {
                    currentBoard[r][c] = pendingBoard[r][c];
                    squares[r][c].setPiece(cropPiece(pendingBoard[r][c]));
                }
            }
            localBoard = new ChessBoard(currentBoard);
            repaint();
        });
    }

    public void addMoveToHistory(String move, boolean movedByWhite) {
        SwingUtilities.invokeLater(() -> {
            if (movedByWhite) {
                moveListModel.addElement(fullMoveNumber + ". " + move);
                whiteMovedThisTurn = true;
            } else {
                if (whiteMovedThisTurn && !moveListModel.isEmpty()) {
                    String last = moveListModel.getElementAt(moveListModel.size() - 1);
                    moveListModel.setElementAt(last + "   " + move, moveListModel.size() - 1);
                    fullMoveNumber++;
                    whiteMovedThisTurn = false;
                } else {
                    moveListModel.addElement(fullMoveNumber + ". ...   " + move);
                    fullMoveNumber++;
                }
            }
            // Auto-scroll to newest entry
            if (historyList != null && !moveListModel.isEmpty()) {
                historyList.ensureIndexIsVisible(moveListModel.size() - 1);
            }
        });
    }

    public void setTurn(boolean isMyTurn) {
        SwingUtilities.invokeLater(() -> {
            myTurn = isMyTurn && !gameOver;
            statusLabel.setText(myTurn ? "Your turn!" : "Opponents turn...");

            if (!gameOver) swingTimer.start();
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
 
    public void setGameOver(String title, String reason) {
        SwingUtilities.invokeLater(() -> {
            gameOver = true;
            myTurn   = false;
            swingTimer.stop();
            if (resignButton != null) resignButton.setEnabled(false);
            statusLabel.setText(title + " — " + reason);
            showGameOverOverlay(title, reason);
        });
    }

    private void showGameOverOverlay(String title, String reason) {
        if (boardLayeredPane == null) return;
 
        // Semi-transparent dark overlay panel
        JPanel overlay = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(0, 0, 0, 160));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        overlay.setOpaque(false);
 
        // Result card in the center of the overlay
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(new Color(30, 30, 30));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(180, 150, 80), 2),
            BorderFactory.createEmptyBorder(20, 30, 20, 30)
        ));
 
        JLabel titleLbl = new JLabel(title, SwingConstants.CENTER);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 28));
        titleLbl.setForeground(new Color(220, 190, 100));
 
        JLabel reasonLbl = new JLabel(reason, SwingConstants.CENTER);
        reasonLbl.setFont(new Font("SansSerif", Font.PLAIN, 15));
        reasonLbl.setForeground(Color.WHITE);
 
        JButton newGameBtn = new JButton("New Game");
        newGameBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        newGameBtn.setBackground(new Color(80, 140, 80));
        newGameBtn.setForeground(Color.WHITE);
        newGameBtn.setOpaque(true);
        newGameBtn.setBorderPainted(false);
        newGameBtn.setPreferredSize(new Dimension(130, 36));
        newGameBtn.addActionListener(e -> client.returnToConnectPanel());
 
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(newGameBtn);
 
        card.add(titleLbl,  BorderLayout.NORTH);
        card.add(reasonLbl, BorderLayout.CENTER);
        card.add(btnRow,    BorderLayout.SOUTH);
 
        overlay.add(card);
 
        // Add overlay on top of board in the layered pane
        overlay.setBounds(0, 0, boardLayeredPane.getWidth(), boardLayeredPane.getHeight());
        boardLayeredPane.add(overlay, JLayeredPane.POPUP_LAYER);
 
        // Keep overlay sized to layered pane when window resizes
        boardLayeredPane.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent e) {
                overlay.setBounds(0, 0, boardLayeredPane.getWidth(), boardLayeredPane.getHeight());
            }
        });
 
        boardLayeredPane.revalidate();
        boardLayeredPane.repaint();
    }

    private SquarePanel createSquare(int row, int col) {
        int leftmostCol  = isWhite ? 0 : 7;
        int bottomRow    = isWhite ? 0 : 7;
 
        String rankLabel = (col == leftmostCol) ? String.valueOf(row + 1) : null;
        String fileLabel = (row == bottomRow)   ? String.valueOf((char)(isWhite ? 'a' + col : 'h' - col)) : null;
 
        SquarePanel sq = new SquarePanel(row, col, rankLabel, fileLabel);
        squares[row][col] = sq;
        return sq;
    }

    private void onSquareClicked(int row, int col, SquarePanel pane) {
        if (!myTurn || gameOver) return;
 
        int piece = currentBoard[row][col];
 
        if (selectedFrom == null) {
            if (piece == ChessBoard.EMPTY) return;
 
            boolean clickedIsWhite = piece <= ChessBoard.WHITE_PAWN;
            if (clickedIsWhite != isWhite) return;
 
            selectedFrom = row + "," + col;
            pane.setHighlighted(true);
 
            boolean[][] legal = localBoard.getLegalMoves(row, col, isWhite);
            for (int r = 0; r < 8; r++) {
                for (int c = 0; c < 8; c++) {
                    if (legal[r][c]) {
                        // Red overlay if enemy piece there, green dot if empty
                        boolean hasEnemy = currentBoard[r][c] != ChessBoard.EMPTY;
                        squares[r][c].setLegalMove(true, hasEnemy);
                    }
                }
            }
            repaint();
 
        } else {
            // Second click
            String[] parts = selectedFrom.split(",");
            int fromRow = Integer.parseInt(parts[0]);
            int fromCol = Integer.parseInt(parts[1]);
 
            // If clicking own piece again, reselect it instead
            if (piece != ChessBoard.EMPTY) {
                boolean clickedIsWhite = piece <= ChessBoard.WHITE_PAWN;
                if (clickedIsWhite == isWhite) {
                    clearHighlights();
                    selectedFrom = null;
                    onSquareClicked(row, col, pane);
                    return;
                }
            }
 
            clearHighlights();
            selectedFrom = null;
            client.sendMove(fromRow, fromCol, row, col);
            myTurn = false;
        }
    }
 
    private void clearHighlights() {
        for (int r = 0; r < 8; r++){
            for (int c = 0; c < 8; c++){
                squares[r][c].setHighlighted(false);
                squares[r][c].setLegalMove(false, false);
            }
        }
        repaint();
    }

    private BufferedImage cropPiece(int pieceCode) {
        if (spriteSheet == null || pieceCode == ChessBoard.EMPTY) return null;
        int col   = pieceCol(pieceCode);
        int row   = pieceCode <= ChessBoard.WHITE_PAWN ? 0 : 1;
        int cellW = spriteSheet.getWidth()  / 6;
        int cellH = spriteSheet.getHeight() / 2;
        return spriteSheet.getSubimage(col * cellW, row * cellH, cellW, cellH);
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
        private final String rankLabel;
        private final String fileLabel;
        private Image piece = null;
        private boolean highlighted = false;
        private boolean legalMove = false;
        private boolean isCapture = false;
        private int currentSize     = SQUARE_SIZE;
 
        public SquarePanel(int row, int col, String rankLabel, String fileLabel) {
            this.row = row;
            this.col = col;
            this.rankLabel = rankLabel;
            this.fileLabel = fileLabel;
            setPreferredSize(new Dimension(SQUARE_SIZE, SQUARE_SIZE));
            addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    onSquareClicked(row, col, SquarePanel.this);
                }
            });
        }

        public void setCurrentSize(int size) {
            this.currentSize = size;
        }
 
        public void setPiece(Image img){ 
            this.piece = img; 
        }

        public void setHighlighted(boolean on){ 
            this.highlighted = on; 
        }

        public void setLegalMove(boolean on, boolean capture){
            this.legalMove = on; this.isCapture = capture;
        }
 
        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth();
            int h = getHeight();
 
            // 1. Background
            g.setColor((row + col) % 2 == 0 ? LIGHT : DARK);
            g.fillRect(0, 0, w, h);
 
            // 2. Yellow highlight for selected piece
            if (highlighted) {
                g.setColor(HIGHLIGHT);
                g.fillRect(0, 0, w, h);
            }
 
            // 3. Piece image centered, scaled to actual square size
            if (piece != null) {
                int margin = Math.max(2, w / 16);
                int size   = w - margin * 2;
                g.drawImage(piece, margin, margin, size, size, this);
            }
 
            // 4. Legal move indicator drawn on top of piece
            if (legalMove) {
                if (isCapture) {
                    g.setColor(LEGAL_CAP);
                    g.fillRect(0, 0, w, h);
                } else {
                    g.setColor(LEGAL_MOVE);
                    int dotSize = Math.max(8, w / 4);
                    g.fillOval((w - dotSize) / 2, (h - dotSize) / 2, dotSize, dotSize);
                }
            }
 
            // 5. Coordinate labels drawn last so they are always visible
            // Font size scales with square size - base is 11px at SQUARE_SIZE=64
            int fontSize = Math.max(8, currentSize * 11 / SQUARE_SIZE);
            g.setFont(new Font("SansSerif", Font.BOLD, fontSize));
            Color coordColor = (row + col) % 2 == 0 ? DARK : LIGHT; // contrasting color
 
            // Rank number: top-left corner of leftmost squares
            if (rankLabel != null) {
                g.setColor(coordColor);
                g.drawString(rankLabel, 3, fontSize + 1);
            }
 
            // File letter: bottom-right corner of bottom row squares
            if (fileLabel != null) {
                g.setColor(coordColor);
                int fw = g.getFontMetrics().stringWidth(fileLabel);
                g.drawString(fileLabel, w - fw - 3, h - 3);
            }
        }
    }
}
