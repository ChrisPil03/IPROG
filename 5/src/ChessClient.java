import java.io.BufferedReader;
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
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * ChessClient - Huvudklass för schackklienten.
 * Hanterar anslutning till servern och byter vy från inloggning till spelbräde.
 * Baserad på Client.java från uppgift 2.1.1.
 *
 * @author Chris Pilegård
 */
public class ChessClient extends JFrame implements Runnable {

    private final String host;
    private final int port;
    private Socket socket = null;
    private BufferedReader in = null;
    private PrintWriter out = null;

    private Thread thread;
    private volatile boolean running = true;

    private String color;
    private String playerName;
    private String opponentName;
    
    private GameView gameView = null;

    /**
     * Startpunkt för klienten.
     * @param args Argument: index 0 = host, index 1 = port
     */
    public static void main(String[] args) {
        String host = "127.0.0.1";
        int port = 2000;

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
        JButton connectBtn = new JButton("Find Match");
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
                ((JButton)((JPanel)getContentPane()).getComponent(4)).setEnabled(true);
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
            if (running){
                System.out.println("Exception generated: " + e.toString());
                e.printStackTrace();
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

    private void handleCheckmate(String data){
        if (gameView == null) return;
        boolean iWon = data.equals(color);
        SwingUtilities.invokeLater(() ->
            JOptionPane.showMessageDialog(this, iWon ? "You won!" : "You lost!", "Game Over", JOptionPane.INFORMATION_MESSAGE));
        gameView.setGameOver();
    }

    private void handleMoveMade(String data){
        if (gameView == null) return;
        String[] moveParts   = data.split(" ");
        String move          = moveParts[0];
        boolean movedByWhite = Protocol.WHITE.equals(moveParts[1]);
        gameView.addMoveToHistory(move, movedByWhite);
    }

    private void handleDisconnected(){
        if (gameView == null) return;
        SwingUtilities.invokeLater(() ->
            JOptionPane.showMessageDialog(this, "Opponent disconnected",
                "Disconnected", JOptionPane.WARNING_MESSAGE));
        gameView.setGameOver();
    }

    /**
     * Byter innehållet i fönstret till spelvyn.
     * Kallas från Swing-tråden via invokeLater.
     */
    private void showGamePanel() {
        boolean isWhite = Protocol.WHITE.equals(color);
        gameView = new GameView(this, isWhite);
        setContentPane(gameView);
        setSize(800, 620);
        setTitle("Chess - " + playerName + " (" + color + ") vs " + opponentName);
        revalidate();
        repaint();

        if (out != null) out.println(Protocol.READY.name());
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

    /**
     * Hanterar förlorad anslutning.
     */
    private void connectionLost() {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this,
                "Lost connection to server.",
                "Disconnected", JOptionPane.ERROR_MESSAGE);
        });
        shutdown(1);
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