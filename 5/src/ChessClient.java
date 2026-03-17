import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.function.Consumer;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.imageio.ImageIO;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;

/**
 * ChessClient - Huvudklass för schackklienten.
 * Hanterar anslutning till servern och byter vy från inloggning till spelbräde.
 * Baserad på Client.java från uppgift 2.1.1.
 *
 * @author Chris Pilegård
 */
public class ChessClient extends JFrame implements Runnable {

    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 2000;

    private final String host;
    private final int port;
    private Socket socket = null;
    private BufferedReader in = null;
    private PrintWriter out = null;

    private Thread thread;
    private volatile boolean running = true;
    private boolean gameEnded = false;

    private String color;
    private String playerName;
    private String opponentName;
    
    private GameView gameView = null;

    private JButton connectBtn;

    /**
     * Startpunkt för klienten.
     * @param args Argument: index 0 = host, index 1 = port
     */
    public static void main(String[] args) {
        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;

        if (args.length > 0){
            host = args[0];
            if (args.length > 1){
                port = Integer.parseInt(args[1]);
            }
        }
        new ChessClient(host, port);
    }

    /**
     * Skapar klienten, visar inloggningspanelen.
     * @param host Serverns adress.
     * @param port Serverns port.
     */
    public ChessClient(String host, int port) {
        this.host = host;
        this.port = port;

        showConnectPanel();
    }

    /**
     * Visar anslutningspanelen där spelaren anger sitt namn.
     */
    private void showConnectPanel() {
        setTitle("Chess - Connect");
        setSize(420, 210);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { shutdown(0); }
        });

        JPanel panel = new JPanel(new GridLayout(4, 2, 8, 8));
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JTextField nameField = new JTextField();
        JTextField portField = new JTextField(String.valueOf(port));
        connectBtn = new JButton("Find Match");
        JLabel statusLabel = new JLabel();

        panel.add(new JLabel("Your name:"));
        panel.add(nameField);
        panel.add(new JLabel("Server port:"));
        panel.add(portField);
        panel.add(new JLabel());
        panel.add(connectBtn);
        panel.add(new JLabel("Status:"));
        panel.add(statusLabel);

        connectBtn.addActionListener(e -> {
            playerName = nameField.getText().trim();
            if (playerName.isEmpty()) {
                statusLabel.setText("Enter a name.");
                return;
            }
            int chosenPort;
            try {
                chosenPort = Integer.parseInt(portField.getText().trim());
            } catch (NumberFormatException ex) {
                statusLabel.setText("Invalid port number.");
                return;
            }
            connectBtn.setEnabled(false);
            statusLabel.setText("Connecting...");
            connect(statusLabel, chosenPort);
        });

        setContentPane(panel);
        setVisible(true);
    }

    private void connect(JLabel statusLabel, int chosenPort) {
        try {
            socket = createSSLSocket(host, chosenPort);
            statusLabel.setText("Connected (SSL). Waiting for opponent...");
            setTitle("Chess - Connected (SSL) " + host + ":" + chosenPort);
        } catch (Exception sslEx) {
            try {
                socket = new Socket(host, chosenPort);
                statusLabel.setText("Connected. Waiting for opponent...");
                setTitle("Chess - Connected to " + host + ":" + chosenPort);
            } catch (IOException plainEx) {
                statusLabel.setText("Failed to connect: " + plainEx.getMessage());
                // Re-enable button so player can try again
                if (connectBtn != null){
                    connectBtn.setEnabled(true);
                }
                return;
            }
        }
        try {
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream(), "ISO-8859-1"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "ISO-8859-1"), true);

            // Första meddelandet är spelarnamnet så att clientHnalder kan spara spelarnamnet
            out.println(playerName);

            thread = new Thread(this);
            thread.start();
        } catch (IOException e) {
            statusLabel.setText("Stream setup failed: " + e.getMessage());
        }
    }

    private SSLSocket createSSLSocket(String host, int port) throws Exception {
        SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
        SSLSocket sslSocket = (SSLSocket) factory.createSocket(host, port);
 
        return sslSocket;
    }

    @Override
    public void run() {
        try {
            String message;
            while (running && (message = in.readLine()) != null) {
                handleMessage(message);
            }
        } catch (Exception e) {
            if (running) {
                if (e.getMessage() != null && e.getMessage().contains("Connection reset")) {
                    System.out.println("Server closed the connection.");
                } else {
                    System.out.println("Exception generated: " + e.toString());
                    e.printStackTrace();
                }
                connectionLost();
            }
        }
    }

    private void handleMessage(String message) {
        String[] parts = message.split(" ", 2);
        String data = parts.length > 1 ? parts[1] : "";

        try {
            Protocol type = Protocol.valueOf(parts[0]);

            switch (type){
                case START:
                    handleStart(data); break;
                case WAITING:
                    break;
                case BOARD_START:
                    ifGameView(v -> v.startBoardUpdate()); break;
                case BOARD_ROW:
                    handleBoardRow(data); break;
                case BOARD_END:
                    ifGameView(v -> v.finishBoardUpdate()); break;
                case TURN: 
                    ifGameView(v -> v.setTurn(data.equals(color))); break;
                case INVALID:
                    handleInvalid(); break;
                case CHECK:
                    ifGameView(v -> v.showStatus("Check!")); break;
                case CHECKMATE:
                    handleCheckmate(data); break;
                case CHAT:
                    ifGameView(v -> v.appendChat(data)); break;
                case MOVE_MADE:
                    handleMoveMade(data); break;
                case DISCONNECTED:
                    handleDisconnected(); break;
                case PROMOTE_REQUEST:
                    showPromotionDialog(data); break;
                case SERVER_CHAT:
                    ifGameView(v -> v.appendChat(data)); break;
                case RESIGNED:
                    handleResigned(data); break;
                default: break;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Unkown message type: " + message + " - Exception: " + e.toString());
        }
    }

    private void ifGameView(Consumer<GameView> action) {
        if (gameView != null) action.accept(gameView);
    }

    private void handleStart(String data){
        String[] startParts = data.split(" ", 2);
        color = startParts[0];
        opponentName = startParts[1];
        SwingUtilities.invokeLater(() -> showGamePanel());
    }

    private void handleBoardRow(String data){
        if (gameView == null) return;
        String[] nums = data.split(" ");

        int[] row = new int[8];
        for (int col = 0; col < 8; col++){
            row[col] = Integer.parseInt(nums[col]);
        }
        gameView.addBoardRow(row);
    }

    private void handleInvalid(){
        if (gameView == null) return;
        gameView.showStatus("Invalid move, try again!");
        gameView.resetTurn();
    }

    private void handleCheckmate(String data) {
        if (gameView == null) return;
        gameEnded = true;
        boolean iWon = data.equals(color);
        if (iWon) {
            gameView.setGameOver("Victory!", "by Checkmate");
        } else {
            gameView.setGameOver("Defeat", "by Checkmate");
        }
    }

    private void handleMoveMade(String data){
        if (gameView == null) return;
        String[] moveParts   = data.split(" ");
        String move          = moveParts[0];
        boolean movedByWhite = Protocol.WHITE.equals(moveParts[1]);
        gameView.addMoveToHistory(move, movedByWhite);
    }

    private void handleDisconnected() {
        if (gameView == null || gameEnded) return;
        gameEnded = true;
        gameView.setGameOver("Game Over", "Opponent disconnected");
    }

    private void handleResigned(String data) {
        if (gameView == null) return;
        gameEnded = true;
        boolean iWon = !data.equals(color); // data = color of who resigned
        if (iWon) {
            gameView.setGameOver("Victory!", "Opponent resigned");
        } else {
            gameView.setGameOver("Defeat", "You resigned");
        }
    }

    public void sendResign() {
        if (out != null) out.println(Protocol.RESIGN.name());
    }

    /**
     * Byter innehållet i fönstret till spelvyn.
     * Kallas från Swing-tråden via invokeLater.
     */
    private void showGamePanel() {
        boolean isWhite = Protocol.WHITE.equals(color);
        gameView = new GameView(this, isWhite, playerName, opponentName);
        setContentPane(gameView);
        setSize(800, 670);
        setTitle("Chess - " + playerName + " (" + color + ") vs " + opponentName);
        revalidate();
        repaint();

        if (out != null){
            out.println(Protocol.READY.name());
        }
    }

    private void showPromotionDialog(String square) {
        SwingUtilities.invokeLater(() -> {
            String[] codes = {"Q", "R", "B", "N"};
            String[] names = {"Queen", "Rook", "Bishop", "Knight"};
            // Sprite sheet column indices: King=0, Queen=1, Bishop=2, Knight=3, Rook=4, Pawn=5
            int[] cols = {1, 4, 2, 3};
            boolean isWhitePlayer = "WHITE".equals(color);
            // Board square colors for button backgrounds
            java.awt.Color lightSq = new java.awt.Color(240, 217, 181);
            java.awt.Color darkSq  = new java.awt.Color(181, 136, 99);
            java.awt.Color hoverBg = new java.awt.Color(247, 247, 105);
 
            JDialog dialog = new JDialog(this, "Pawn Promotion", true);
            dialog.setLayout(new BorderLayout(0, 0));
 
            // Title label
            JLabel title = new JLabel("Promote pawn at " + square + " — choose a piece", JLabel.CENTER);
            title.setFont(new Font("SansSerif", Font.BOLD, 13));
            title.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
            dialog.add(title, BorderLayout.NORTH);
 
            // Load sprite sheet
            BufferedImage sheet = null;
            try {
                sheet = ImageIO.read(new File("Chess_Pieces_SpriteSheet.png"));
            } catch (Exception ignored) {}
 
            JPanel buttonPanel = new JPanel(new GridLayout(1, 4, 4, 4));
            buttonPanel.setBorder(BorderFactory.createEmptyBorder(6, 10, 10, 10));
            final String[] chosen = {"Q"};
 
            for (int i = 0; i < codes.length; i++) {
                final String code  = codes[i];
                final String name  = names[i];
                // Alternate light/dark square colors like a chess board
                java.awt.Color sqColor = (i % 2 == 0) ? lightSq : darkSq;
 
                JButton btn = new JButton();
                btn.setPreferredSize(new Dimension(90, 90));
                btn.setBackground(sqColor);
                btn.setOpaque(true);
                btn.setBorderPainted(false);
                btn.setFocusPainted(false);
                btn.setToolTipText(name);
 
                // Add piece image if sprite sheet loaded
                if (sheet != null) {
                    int cellW = sheet.getWidth()  / 6;
                    int cellH = sheet.getHeight() / 2;
                    int sheetRow = isWhitePlayer ? 0 : 1;
                    BufferedImage crop   = sheet.getSubimage(cols[i] * cellW, sheetRow * cellH, cellW, cellH);
                    Image scaled = crop.getScaledInstance(72, 72, Image.SCALE_SMOOTH);
                    btn.setIcon(new ImageIcon(scaled));
                } else {
                    // Fallback text if sprite sheet not found
                    btn.setText(name);
                    btn.setFont(new Font("SansSerif", Font.BOLD, 12));
                }
 
                // Hover effect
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
            dialog.setVisible(true); // blocks until a button is clicked
 
            if (out != null) out.println(Protocol.PROMOTE_RESPONSE.name() + " " + chosen[0]);
        });
    }

    /**
     * Skickar ett drag till servern.
     * @param fromRow Startrad
     * @param fromCol Startkolumn
     * @param toRow   Målrad
     * @param toCol   Målkolumn
     */
    public void sendMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (out != null)
            out.println(Protocol.MOVE + " " + fromRow + " " + fromCol + " " + toRow + " " + toCol);
    }

    /**
     * Skickar ett chattmeddelande till servern.
     * @param text Meddelandetexten.
     */
    public void sendChat(String text) {
        if (out != null) out.println(Protocol.CHAT + " " + text);
    }

    public void returnToConnectPanel() {
        running = false;
        gameView = null;
        gameEnded = false;
        try {
            if (out != null) out.close();
            if (in  != null) in.close();
            if (socket != null) socket.close();
        } catch (Exception e) {
            System.out.println("Disconnect on new game: " + e.toString());
        }
        out = null; in = null; socket = null;
        running = true;
        SwingUtilities.invokeLater(() -> {
            showConnectPanel();
            setSize(420, 210);
        });
    }

    /**
     * Hanterar förlorad anslutning.
     */
    private void connectionLost() {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this,
                "Lost connection to server.",
                "Disconnected", JOptionPane.ERROR_MESSAGE);
            // Dialog is modal - this line only runs after the player clicks OK
            shutdown(1);
        });
    }

    /**
     * Stänger ner klienten.
     * @param status Exit-statuskod.
     */
    public void shutdown(int status) {
        running = false;
        dispose();
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.out.println("Shutdown exception: " + e.toString());
        }
        System.exit(status);
    }
}