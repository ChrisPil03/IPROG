import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JTextField;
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

    private String playerName;
    private String color;         // "WHITE" or "BLACK"
    private String opponentName;

    private GameView gameView = null;

    /**
     * Startpunkt för klienten.
     * @param args Argument: index 0 = host, index 1 = port
     */
    public static void main(String[] args) {
        String host = "127.0.0.1";
        int port = 2000;
        if (args.length > 0) host = args[0];
        if (args.length > 1) port = Integer.parseInt(args[1]);
        new ChessClient(host, port);
    }

    /**
     * Skapar klienten, visar inloggningspanelen och ansluter till servern.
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
        setSize(350, 180);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { shutdown(0); }
        });

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JTextField nameField   = new JTextField();
        JButton    connectBtn  = new JButton("Find Match");
        JLabel     statusLabel = new JLabel(" ");

        panel.add(new JLabel("Your name:"));
        panel.add(nameField);
        panel.add(new JLabel(""));
        panel.add(connectBtn);
        panel.add(new JLabel("Status:"));
        panel.add(statusLabel);

        connectBtn.addActionListener(e -> {
            playerName = nameField.getText().trim();
            if (playerName.isEmpty()) {
                statusLabel.setText("Enter a name.");
                return;
            }
            connectBtn.setEnabled(false);
            statusLabel.setText("Connecting...");
            connect(statusLabel);
        });

        setContentPane(panel);
        setVisible(true);
    }

    /**
     * Upprättar socket-anslutning till servern och skickar spelarnamnet.
     * Startar sedan lyssnarttråden.
     * @param statusLabel Label att uppdatera med statustext.
     */
    private void connect(JLabel statusLabel) {
        try {
            socket = new Socket(host, port);
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

            // First message to server is always the player name
            out.println(playerName);

            statusLabel.setText("Connected. Waiting for opponent...");
            setTitle("Chess - Connetced to " + host + ":" + port);

            thread = new Thread(this);
            thread.start();

        } catch (IOException e) {
            statusLabel.setText("Failed to connect: " + e.getMessage());
        }
    }

    /**
     * Huvudloop - lyssnar på inkommande meddelanden från servern.
     * Uppdaterar UI via SwingUtilities.invokeLater precis som i tidigare uppgifter.
     */
    @Override
    public void run() {
        try {
            String message;
            while (running && (message = in.readLine()) != null) {
                handleMessage(message);
            }
        } catch (Exception e) {
            System.out.println("Listener exception: " + e.toString());
        }
        connectionLost();
    }

    /**
     * Hanterar ett inkommande meddelande från servern.
     * @param message Meddelandetexten.
     */
    private void handleMessage(String message) {
        if (message.startsWith("START")) {
            // "START WHITE OpponentName" or "START BLACK OpponentName"
            String[] parts = message.split(" ", 3);
            color        = parts[1];
            opponentName = parts[2];
            SwingUtilities.invokeLater(() -> showGamePanel());

        } else if (message.equals("WAITING")) {
            // Still in lobby - do nothing, status already shown

        } else if (message.equals("BOARD_START")) {
            // Server is about to send 8 BOARD_ROW messages
            if (gameView != null) gameView.startBoardUpdate();

        } else if (message.startsWith("BOARD_ROW")) {
            // "BOARD_ROW 3 9 0 0 0 0 6 3"
            if (gameView != null) {
                String[] parts = message.split(" ");
                int[] row = new int[8];
                for (int col = 0; col < 8; col++)
                    row[col] = Integer.parseInt(parts[col + 1]);
                gameView.addBoardRow(row);
            }
        } else if (message.equals("BOARD_END")) {
            if (gameView != null) gameView.finishBoardUpdate();

        } else if (message.startsWith("TURN")) {
            String whose = message.split(" ")[1];
            if (gameView != null) gameView.setTurn(whose.equals(color));

        } else if (message.equals("INVALID")) {
            if (gameView != null){
                gameView.showStatus("Invalid move, try again!");
                gameView.resetTurn();
            }
        } else if (message.equals("CHECK")) {
            if (gameView != null) gameView.showStatus("SCHACK!");

        } else if (message.startsWith("CHECKMATE")) {
            String winner = message.split(" ")[1];
            boolean iWon  = winner.equals(color);
            SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(this,
                    iWon ? "You won!" : "You lost!",
                    "Game Over", JOptionPane.INFORMATION_MESSAGE));
            if (gameView != null) gameView.setGameOver();

        } else if (message.startsWith("CHAT")) {
            String text = message.substring(4).trim();
            if (gameView != null) gameView.appendChat(text);

        } else if (message.equals("DISCONNECTED")) {
            SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(this, "Opponent disconnected",
                    "Disconnected", JOptionPane.WARNING_MESSAGE));
            if (gameView != null) gameView.setGameOver();
        }
    }

    /**
     * Byter innehållet i fönstret till spelvyn.
     * Kallas från Swing-tråden via invokeLater.
     */
    private void showGamePanel() {
        boolean isWhite = "WHITE".equals(color);
        gameView = new GameView(this, isWhite);
        setContentPane(gameView);
        setSize(800, 620);
        setTitle("Chess - " + playerName + " (" + color + ") vs " + opponentName);
        revalidate();
        repaint();

        if (out != null) out.println("READY");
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
            out.println("MOVE " + fromRow + " " + fromCol + " " + toRow + " " + toCol);
    }

    /**
     * Skickar ett chattmeddelande till servern.
     * @param text Meddelandetexten.
     */
    public void sendChat(String text) {
        if (out != null) out.println("CHAT " + text);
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