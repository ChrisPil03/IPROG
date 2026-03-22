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
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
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

/**
 * Spelpanelerna som visas under ett pågående parti.
 * 
 * Innehåller schackbrädet med koordinater, schacktimer, chatt, draghistorik och resignknapp.
 * Brädet skalas dynamsikt med stroleken på fönstret och vänds beroende på om spelaren har vita eller svarat pjäser.
 * 
 * GameView är på klientsidan och kommunicerar inte direkt till servern.
 * 
 * Håller en lokal kopia av brädtillståndet för att uppdatera UI beroende på drag som kan göras/inte göras.
 * 
 * Majoriteten av UI:t har skapats med assistans av Claude AI för att förbättra mitt orginellt enkla UI.
 * 
 * @author Chris Pilegård
 */
public class GameView extends JPanel{
    
    // RGB-värden för alla färger är framtaget av AI med mina angivelser.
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
    private ChessBoard currentBoard = new ChessBoard();

    private int selectedFromRow = -1;
    private int selectedFromCol = -1;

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

    /**
     * Skapar spelarvyn för ett nytt parti.
     * @param client Refernes till klienten.
     * @param isWhite True om spelaren har vita pjäser.
     * @param ownName Spelarens egna namn.
     * @param opponentName Motståndarens namn.
     */
    public GameView(ChessClient client, boolean isWhite, String ownName, String opponentName) {
        this.client  = client;
        this.isWhite = isWhite;
        this.ownName = ownName;
        this.opponentName = opponentName;
        loadSpriteSheet();
        buildUI();
        initTimer();
    }

    /**
     * Laddar sprite sheet med pjäsbilder.
     */
    private void loadSpriteSheet() {
        try {
        spriteSheet = ImageIO.read(new File("Chess_Pieces_SpriteSheet.png"));
        } catch (Exception e) {
            System.err.println("Failed to load chess pieces: " + e.getMessage());
        }
    }

    /**
     * Btgger upp spelpanelens layout med bräde och höger panel.
     */
    private void buildUI() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
 
        add(buildBoardSection(), BorderLayout.CENTER);
        add(buildRightPanel(),   BorderLayout.EAST);
    }

    /**
     * Bygger brädets sektion med timers, spelarnas namn och det skalbara brädet.
     * 
     * Layout:
     *      NORTH: motståndarens namn + timer.
     *      CENTER: det skalbara brädet i en JLayeredPane.
     *      SOUTH: spelarens namn + statustext + timer.
     * 
     * Brädet läggs i en JLayeredPane så att spelavslut-overlayen kan visas ovanpå.
     * ScalingBoard beräknar den största kvadrat som ryms och centrerar brädet.
     * Koordinatbeteckningar (a-h, 1-8) ritas direkt på rutorna och vänds
     * automatiskt för svart spelares perspektiv.
     * 
     * @return JPanel med hela brädssektionen.
     */
    private JPanel buildBoardSection() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 4));
 
        JPanel boardGrid = new JPanel(new GridLayout(8, 8));
        boardGrid.setOpaque(false);
 
        if (isWhite) {
            for (int row = 7; row >= 0; row--){
                for (int col = 0; col < 8; col++){
                    boardGrid.add(createSquare(row, col));
                }
            }

        } else {
            for (int row = 0; row < 8; row++){
                for (int col = 7; col >= 0; col--){
                    boardGrid.add(createSquare(row, col));
                }
            }

        }
 
        JPanel scalingBoard = new JPanel(null) {
            @Override
            public void doLayout() {
                int size = Math.min(getWidth(), getHeight());
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                boardGrid.setBounds(x, y, size, size);
                int sq = size / 8;
                for (int r = 0; r < 8; r++){
                    for (int c = 0; c < 8; c++){
                        squares[r][c].setCurrentSize(sq);
                    }
                }
            }
        };
        scalingBoard.setBackground(LABEL_BG);
        scalingBoard.add(boardGrid);

        boardLayeredPane = new JLayeredPane() {
            @Override
            public void doLayout() {
                for (java.awt.Component c : getComponents()){
                    c.setBounds(0, 0, getWidth(), getHeight());
                }
            }
        };
        boardLayeredPane.add(scalingBoard, JLayeredPane.DEFAULT_LAYER);
 
        whiteTimerLabel = makeTimerLabel("White", Color.WHITE, Color.BLACK);
        blackTimerLabel = makeTimerLabel("Black", Color.BLACK, Color.WHITE);
 
        JLabel opponentTimer = isWhite ? blackTimerLabel : whiteTimerLabel;
        JLabel ownTimer = isWhite ? whiteTimerLabel : blackTimerLabel;
 
        JPanel northRow = new JPanel(new GridLayout(1, 3, 10, 10));
        northRow.add(makeNameLabel(opponentName), BorderLayout.WEST);
        northRow.add(new JLabel(), BorderLayout.CENTER);
        northRow.add(wrapTimer(opponentTimer), BorderLayout.EAST);
 
        statusLabel = new JLabel("Waiting for game to start...", SwingConstants.LEFT);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
 
        JPanel southRow = new JPanel(new GridLayout(1, 3, 10, 10));
        southRow.add(makeNameLabel(ownName), BorderLayout.WEST);
        southRow.add(statusLabel, BorderLayout.CENTER);
        southRow.add(wrapTimer(ownTimer), BorderLayout.EAST);
 
        wrapper.add(northRow, BorderLayout.NORTH);
        wrapper.add(boardLayeredPane, BorderLayout.CENTER);
        wrapper.add(southRow, BorderLayout.SOUTH);
        return wrapper;
    }

    
    /**
     * Skapar en namnetikett med fetstil.
     * @param name Namnet att visa.
     * @return EN formaterad JLabel.
     */
    private JLabel makeNameLabel(String name) {
        JLabel lbl = new JLabel(name, SwingConstants.LEFT);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        lbl.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        return lbl;
    }

    /**
     * Skapar en timervisningsetikett med angiven bakgrunds- och textfärg.
     * Vit spelares timer har vit bakgrund med svart text.
     * Svart spelares timer har svart bakgrund med vit text.
     * @param colorName Spelfrägens namn (White eller Black).
     * @param bg Bakgrundfärg.
     * @param fg Textfärg.
     * @return En formaterad JLabel med starttiden.
     */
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
 
    /**
     * Omsluter en timerettikett i en JPanel för korrekt layout i grid.
     * @param lbl Timer-labeln att omsluta
     * @return En JPanel som innehåller timern.
     */
    private JPanel wrapTimer(JLabel lbl) {
        JPanel p = new JPanel(new BorderLayout());
        p.add(lbl, BorderLayout.CENTER);
        return p;
    }
 
    /**
     * Bygger höger panel med draghistorik, chatt och resignknapp.
     * 
     * Right panel layout:
     *   CENTER: move history (top) + chattyta (mitten) + chattinput (botten).
     *   SOUTH: resignknapp.
     * 
     * @return JPanel med höger panel.
     */
    private JPanel buildRightPanel() {
        JList<String> moveList = new JList<>(moveListModel);
        moveList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        historyList = moveList;
        JScrollPane moveScroll = new JScrollPane(moveList);
        moveScroll.setBorder(BorderFactory.createTitledBorder("Move history"));
        moveScroll.setPreferredSize(new Dimension(220, 150));
 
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

    /**
     * Initierar timern och skapar swing-timern.
     */
    private void initTimer() {
        whiteSeconds = TIMER_SECONDS;
        blackSeconds = TIMER_SECONDS;
        swingTimer = new Timer(1000, e -> tickTimer());
    }

    /**
     * Kallas varje sekund av Swing-timern.
     * Bestämmer vilken klocka som ska ticka baserat på vems tur det är.
     */
    private void tickTimer() {
        decrementTimer(myTurn == isWhite);
    }

    /**
     * Minskar den angivna spelarens klocka med en sekund och uppdaterar texten.
     * Stoppar timern och anmäler timeout om klockan når noll.
     * @param white True för att ticka vit spelares klocka, flase för svart.
     */
    private void decrementTimer(boolean white) {
        if (white) {
            whiteSeconds = Math.max(0, whiteSeconds - 1);
            whiteTimerLabel.setText("White:  " + formatTime(whiteSeconds));
            if (whiteSeconds == 0){
                swingTimer.stop();
                if (isWhite){
                    timeIsOut();
                }
            }
        } else {
            blackSeconds = Math.max(0, blackSeconds - 1);
            blackTimerLabel.setText("Black:  " + formatTime(blackSeconds));
            if (blackSeconds == 0){
                swingTimer.stop();
                if (!isWhite){
                    timeIsOut();
                }
            }
        }
    }

    /**
     * Kallas när spelarens tid har tagit slut.
     * Ber spelaren skicka TIMEOUT till servern som sedan sänder TIMEOUT_RESULT till båda spelarna.
     */
    private void timeIsOut() {
        client.sendTimeout();
    }

    /**
     * Formaterar ett antal sekunder till MM:SS-format.
     * @param totalSeconds Antal sekunder att formatera.
     * @return Formaterad sträng, t.ex. "09:45".
     */
    private String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    /**
     * Uppdaterar vems tur det är och startar timerklockan.
     * Kallas från ChessClient när ett TURN-meddelande tas emot.
     * @param isMyTurn True om det är denna spelares tur.
     */
    public void setTurn(boolean isMyTurn) {
        SwingUtilities.invokeLater(() -> {
            myTurn = isMyTurn && !gameOver;
            statusLabel.setText(myTurn ? "Your turn!" : "Opponents turn...");

            if (!gameOver) swingTimer.start();
        });
    }

    /**
     * Återställer spelarens drag efter att ogiltigt drag försök.
     * Rensar markeringar och låter spelaren försöka igen.
     */
    public void resetTurn() {
        SwingUtilities.invokeLater(() -> {
            myTurn = true;
            selectedFromRow = -1;
            selectedFromCol = -1;
            clearHighlights();
        });
    }

    /**
     * Uppdaterar brädets visuella tillstånd med ett nytt grid från servern.
     * Uppdaterar pjäsbilderna på alla rutor och synkroniserar det lokala brädet.
     * Kallas från ChessClient när ett BOARD_STATE-meddelande tas emot.
     * @param newGrid Det nya brädtillståndet som ett 8x8 int-fält.
     */
    public void updateBoard(int[][] newGrid){
        SwingUtilities.invokeLater(() -> {
            for (int row = 0; row < 8; row++){
                for (int column = 0; column < 8; column++){
                    squares[row][column].setPiece(cropPiece(newGrid[row][column]));
                }
            }
            currentBoard.setGrid(newGrid);;
            repaint();
        });
    }

    /**
     * Visar bondeförvandlingsdialogen med pjäsbilder som klickbara knappar.
     * Skickar spelarens val till servern via ChessClient.sendPromotionResponse().
     * Kallas från ChessClient när ett PROMOTE_REQUEST-meddelande tas emot.
     * 
     * Skapad med hjälp av Claude AI.
     * 
     * @param square Målrutan i algebraisk notation, t.ex. "e8".
     */
    public void showPromotionDialog(String square) {
        SwingUtilities.invokeLater(() -> {
            String[] codes = {"Q", "R", "B", "N"};
            String[] names = {"Queen", "Rook", "Bishop", "Knight"};
            // Sprite sheet kolumn layout: King=0, Queen=1, Bishop=2, Knight=3, Rook=4, Pawn=5
            int[] cols = {1, 4, 2, 3};

            java.awt.Color lightSq = new java.awt.Color(240, 217, 181);
            java.awt.Color darkSq  = new java.awt.Color(181, 136, 99);
            java.awt.Color hoverBg = new java.awt.Color(247, 247, 105);
 
            java.awt.Window parent = SwingUtilities.getWindowAncestor(this);
            JDialog dialog = new JDialog(parent, "Pawn Promotion", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
            dialog.setLayout(new BorderLayout(0, 0));
 
            JLabel title = new JLabel("Promote pawn at " + square + " — choose a piece", JLabel.CENTER);
            title.setFont(new Font("SansSerif", Font.BOLD, 13));
            title.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
            dialog.add(title, BorderLayout.NORTH);
 
            JPanel buttonPanel = new JPanel(new GridLayout(1, 4, 4, 4));
            buttonPanel.setBorder(BorderFactory.createEmptyBorder(6, 10, 10, 10));
            final String[] chosen = {"Q"};
 
            for (int i = 0; i < codes.length; i++) {
                final String code  = codes[i];
                final String name  = names[i];
                java.awt.Color sqColor = (i % 2 == 0) ? lightSq : darkSq;
 
                JButton btn = new JButton();
                btn.setPreferredSize(new Dimension(90, 90));
                btn.setBackground(sqColor);
                btn.setOpaque(true);
                btn.setBorderPainted(false);
                btn.setFocusPainted(false);
                btn.setToolTipText(name);
 
                if (spriteSheet != null) {
                    int cellW = spriteSheet.getWidth()  / 6;
                    int cellH = spriteSheet.getHeight() / 2;
                    int sheetRow = isWhite ? 0 : 1;
                    BufferedImage crop = spriteSheet.getSubimage(cols[i] * cellW, sheetRow * cellH, cellW, cellH);
                    Image scaled = crop.getScaledInstance(72, 72, Image.SCALE_SMOOTH);
                    btn.setIcon(new ImageIcon(scaled));
                } else {
                    // Navänd text om sprite sheet inte finns.
                    btn.setText(name);
                    btn.setFont(new Font("SansSerif", Font.BOLD, 12));
                }
 
                btn.addMouseListener(new java.awt.event.MouseAdapter() {
                    public void mouseEntered(java.awt.event.MouseEvent e) { btn.setBackground(hoverBg); }
                    public void mouseExited(java.awt.event.MouseEvent e)  { btn.setBackground(sqColor); }
                });
 
                btn.addActionListener(e -> {
                    chosen[0] = code;
                    dialog.dispose();
                });
                buttonPanel.add(btn);
            }
 
            dialog.add(buttonPanel, BorderLayout.CENTER);
            dialog.pack();
            dialog.setResizable(false);
            dialog.setLocationRelativeTo(this);
            dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
            dialog.setVisible(true);
 
            client.sendPromotionResponse(chosen[0]);
        });
    }

    /**
     * Lägger till ett drag i draghistoriken i schacknotationsformat.
     * Vita drags nummer visas i vänster kolumn, svartas i höger kolumn på samma rad.
     * Exempel: "1. e2-e4   e7-e5"
     * Auto-scrollar till senaste draget.
     * @param move Draget i algebraisk notation, t.ex. "e2-e4".
     * @param movedByWhite True om vit gjorde draget.
     */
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
            // Autoscroll till senaste historiken.
            if (historyList != null && !moveListModel.isEmpty()) {
                historyList.ensureIndexIsVisible(moveListModel.size() - 1);
            }
        });
    }

    /**
     * Visar ett statusmeddelande under brädet. t.ex. "Check!".
     * @param text Texten att visa i statustexten.
     */
    public void showStatus(String text) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(text));
    }
 
    /**
     * Lägger till ett meddelande i chattfönstret.
     * ANvänds för både spelarchatt och servermeddelanden.
     * @param text
     */
    public void appendChat(String text) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(text + "\n");
        });
    }
 
    /**
     * Avslutar spelet visuellt — stoppar timern, inaktiverar resign-knappen
     * och visar spelavslut-overlayen med titel och anledning.
     * Kallas vid schackmatt, resign, disconnect och timeout.
     * @param title Stor text i overlayen, t.ex. "Victory!".
     * @param reason Mindre text, t.ex. "by Checkmate" eller "Opponent resigned".
     */
    public void setGameOver(String title, String reason) {
        SwingUtilities.invokeLater(() -> {
            gameOver = true;
            myTurn   = false;
            swingTimer.stop();
            if (resignButton != null){
                resignButton.setEnabled(false);
            }
            statusLabel.setText(title + " — " + reason);
            showGameOverOverlay(title, reason);
        });
    }

    /**
     * Visar en halvtransparent mörk overlay ovanpå brädet med spelresultatet.
     * Overlayen innehåller titel, anledning och en "New Game"-knapp som
     * återgår till anslutningsskärmen via ChessClient.returnToConnectPanel().
     * Skalas automatiskt med fönstrets storlek via en ComponentListener.
     * 
     * @param title Stro text, t.ex. "Victory!".
     * @param reason Liten text, t.ex. "by Checkmate".
     */
    private void showGameOverOverlay(String title, String reason) {
        if (boardLayeredPane == null) return;
 
        JPanel overlay = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(0, 0, 0, 160));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        overlay.setOpaque(false);
 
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
 
        overlay.setBounds(0, 0, boardLayeredPane.getWidth(), boardLayeredPane.getHeight());
        boardLayeredPane.add(overlay, JLayeredPane.POPUP_LAYER);
 
        boardLayeredPane.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent e) {
                overlay.setBounds(0, 0, boardLayeredPane.getWidth(), boardLayeredPane.getHeight());
            }
        });
 
        boardLayeredPane.revalidate();
        boardLayeredPane.repaint();
    }

    /**
     * Skapar en SquarePanel för given rad och kolumn.
     * @param row Rad (0-7)
     * @param col Kolumn (0-7)
     * @return Den skapade SquarePanel.
     */
    private SquarePanel createSquare(int row, int col) {
        int leftmostCol  = isWhite ? 0 : 7;
        int bottomRow    = isWhite ? 0 : 7;
 
        String rankLabel = (col == leftmostCol) ? String.valueOf(row + 1) : null;
        String fileLabel = (row == bottomRow) ? String.valueOf((char)('a' + col)) : null;
 
        SquarePanel sq = new SquarePanel(row, col, rankLabel, fileLabel);
        squares[row][col] = sq;
        return sq;
    }

    /**
     * Hanterar klick på en ruta på brädet.
     * Första klick väljer en pjäs och visar lediga drag.
     * Andra klick på en tom ruta eller fiende pjäs skickar draget till servern.
     * Andra klick på en egen pjäs ommakerar till den pjäsen istället.
     * Ignoneras om det inte är spelarens tur eller om spelet är slut.
     * @param row Klickad rad (0-7)
     * @param col Klickad kolumn (0-7)
     * @param pane Den klickade SquarePanel.
     */
    private void onSquareClicked(int row, int col, SquarePanel pane) {
        if (!myTurn || gameOver) return;
 
        int piece = currentBoard.getPieceAt(row, col);
 
        if (!hasSelection()) {
            if (!isOwnPiece(piece)) return;
 
            selectedFromRow = row;
            selectedFromCol = col;
            pane.setHighlighted(true);
 
            boolean[][] legal = currentBoard.getLegalMoves(row, col, isWhite);
            for (int r = 0; r < 8; r++) {
                for (int c = 0; c < 8; c++) {
                    if (legal[r][c]) {
                        boolean hasEnemy = currentBoard.getPieceAt(r, c) != ChessBoard.EMPTY;
                        squares[r][c].setLegalMove(true, hasEnemy);
                    }
                }
            }
            repaint();
        } else {
            if (isOwnPiece(piece)) {
                clearHighlights();
                selectedFromRow = -1;
                selectedFromCol = -1;
                onSquareClicked(row, col, pane);
                return;
            }
            clearHighlights();
            client.sendMove(new Move(selectedFromRow, selectedFromCol, row, col, isWhite));
            selectedFromRow = -1;
            selectedFromCol = -1;
            myTurn = false;
        }
    }

    /**
     * Returnerar true om spelaren har valt en pjäs att flytta.
     * @return True om selectedFromRow != -1;
     */
    private boolean hasSelection(){
        return selectedFromRow != -1;
    }

    /**
     * Kontrollerar om en pjäs tillhör denna spelare.
     * @param piece Pjäskoden att kontrollera.
     * @return True om pjäsen är spelarens egen och inte ett tomt fält.
     */
    private boolean isOwnPiece(int piece) {
        return piece != ChessBoard.EMPTY && (piece <= ChessBoard.WHITE_PAWN) == isWhite;
    }
 
    /**
     * Rensar alla markeringar och lagliga drag-indikatorer från brädet.
     */
    private void clearHighlights() {
        for (int r = 0; r < 8; r++){
            for (int c = 0; c < 8; c++){
                squares[r][c].setHighlighted(false);
                squares[r][c].setLegalMove(false, false);
            }
        }
        repaint();
    }

    /**
     * Klipper ut en pjäsbild från sprite sheeten för given pjästyp.
     * Sprite sheeten har vita pjäser på rad 0 och svarta på rad 1.
     * @param pieceCode Pjäskoden (0-12)
     * @return En BufferedImage med pjäsbild eller null.
     */
    private BufferedImage cropPiece(int pieceCode) {
        if (spriteSheet == null || pieceCode == ChessBoard.EMPTY) return null;
        int col = pieceCol(pieceCode);
        int row = pieceCode <= ChessBoard.WHITE_PAWN ? 0 : 1;
        int cellW = spriteSheet.getWidth()  / 6;
        int cellH = spriteSheet.getHeight() / 2;
        return spriteSheet.getSubimage(col * cellW, row * cellH, cellW, cellH);
    }

    /**
     * Returnerar kolumnindex i sprite sheeten för given pjästyp.
     * Kolumnordning: King=0, Queen=1, Bishop=2, Knight=3, Rook=4, Pawn=5.
     * @param pieceCode Pjäskoden (0-12)
     * @return Kolumnindex (0-5) i sprite sheeten.
     */
    private int pieceCol(int pieceCode) {
        int normalized = pieceCode <= ChessBoard.WHITE_PAWN ? pieceCode : pieceCode - 6;
        switch (normalized) {
            case ChessBoard.WHITE_KING: return 0;
            case ChessBoard.WHITE_QUEEN: return 1;
            case ChessBoard.WHITE_BISHOP: return 2;
            case ChessBoard.WHITE_KNIGHT: return 3;
            case ChessBoard.WHITE_ROOK: return 4;
            case ChessBoard.WHITE_PAWN: return 5;
            default: return 0;
        }
    }

    /**
     * Innre klass för enskild ruta i schackbrädet.
     * Hanterar rendering av bakgrundsfärg, pjäsbild, markeringsöverläggar och koordinatbeteckningar.
     * Storleken sätts dynamiskt av ScalingBoard via setCurrentSize() vid varje fönsterändring.
     */
    private class SquarePanel extends JPanel {
 
        private final int row, col;
        private final String rankLabel;
        private final String fileLabel;
        private Image piece = null;
        private boolean highlighted = false;
        private boolean legalMove = false;
        private boolean isCapture = false;
        private int currentSize     = SQUARE_SIZE;
 
        /**
         * Skapar en ny rutpanel.
         * @param row Rad (0-7).
         * @param col Kolumn (0-7)
         * @param rankLabel Rankbeteckning eller null.
         * @param fileLabel Filbeteckning eller null.
         */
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

        /**
         * Uppdaterar rutans aktuella pixelstorlek.
         * @param size Ny storlek i pixlar.
         */
        public void setCurrentSize(int size) {
            this.currentSize = size;
        }
 
        /**
         * Sätter pjäsbild på renderad ruta.
         * @param img Pjäsbilden eller null för tomt fält. 
         */
        public void setPiece(Image img){ 
            this.piece = img; 
        }

        /**
         * Sätter om rutan ska visas som markerad (gul overlay).
         * @param on True för att markera rutan.
         */
        public void setHighlighted(boolean on){ 
            this.highlighted = on; 
        }

        /**
         * Sätter om rutan ska visas som ett lagligt drag.
         * Tomma rutor visas med en grön prick, fiendes pjäser med röd overlay.
         * @param on True för att sktivera indikation.
         * @param capture True om målrutan innehåller en fiende pjäs.
         */
        public void setLegalMove(boolean on, boolean capture){
            this.legalMove = on; this.isCapture = capture;
        }
 
        /**
         * Ritar rutan med bakgrundsfärg, pjäsbild, markeringsöverläggar
         * och koordinatbeteckningar i angiven ordning.
         * Koordinatteckensnittet skalas med rutans aktuella storlek.
         *
         * Skapad med hjälp av Claude AI.
         * 
         * @param g  Graphics-kontexten.
         */
        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth();
            int h = getHeight();
 
            // 1. Bakgrundsfärg (ljus/mörk schackruta)
            g.setColor((row + col) % 2 == 0 ? LIGHT : DARK);
            g.fillRect(0, 0, w, h);
 
            // 2. Gul markering för vald pjäs
            if (highlighted) {
                g.setColor(HIGHLIGHT);
                g.fillRect(0, 0, w, h);
            }
 
            // 3. Pjäsbild centrerad och skalad till rutans storlek
            if (piece != null) {
                int margin = Math.max(2, w / 16);
                int size   = w - margin * 2;
                g.drawImage(piece, margin, margin, size, size, this);
            }
 
            // 4. Lagligt-drag-indikator ovanpå pjäsen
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
 
            // 5. Koordinatbeteckningar sist så de alltid syns
            int fontSize = Math.max(8, currentSize * 11 / SQUARE_SIZE);
            g.setFont(new Font("SansSerif", Font.BOLD, fontSize));
            Color coordColor = (row + col) % 2 == 0 ? DARK : LIGHT;
 
            if (rankLabel != null) {
                g.setColor(coordColor);
                g.drawString(rankLabel, 3, fontSize + 1);
            }
            if (fileLabel != null) {
                g.setColor(coordColor);
                int fw = g.getFontMetrics().stringWidth(fileLabel);
                g.drawString(fileLabel, w - fw - 3, h - 3);
            }
        }
    }
}
