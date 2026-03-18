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
 * Huvudklass för schackklienten baserad på Client från uppgift 2.1.1.
 * 
 * Hanterar hela klientens livscykel: anslutning till servern, lobby-väntan,
 * spelvy och återgång till anslutningsskärmen efter ett avslutat parti.
 * 
 * Försöker ansluta med SSL/TLS baserad på uppgift 4.2.1, faller tillbaka på
 * vanlig socket om truststore saknas eller SSL inte är tillgängligt.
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
     * @param args Argument: index 0 = host, index 1 = port (båda valfria)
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
     * Skapar klienten och visar anslutningsspanelen.
     * @param host Serverns adress.
     * @param port Serverns port.
     */
    public ChessClient(String host, int port) {
        this.host = host;
        this.port = port;

        showConnectPanel();
    }

    /**
     * Visar anslutningspanelen där spelaren anger sitt namn och server port.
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

    /**
     * Försöker upprätta en anslutning till servern.
     * Försöker först med SSL/TLS, faller tillbaka på vanlig socket vid fel.
     * Initierar strömmar och startar nätverksläsningstråden vid lyckad anslutning.
     * Skickar spelarnamnet som första meddelande så servern kan identifiera spelaren.
     * @param statusLabel Etiketten i anslutningsmaelen för statusuppdateringar.
     * @param chosenPort Porten att ansluta till.
     */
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
                if (connectBtn != null){
                    connectBtn.setEnabled(true);
                }
                return;
            }
        }
        try {
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream(), "ISO-8859-1"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "ISO-8859-1"), true);

            out.println(playerName);

            thread = new Thread(this);
            thread.start();
        } catch (IOException e) {
            statusLabel.setText("Stream setup failed: " + e.getMessage());
        }
    }

    /**
     * Skapar en SSL-socket med klientens truststore.
     * @param host Serverns adress.
     * @param port Serverns port.
     * @return En ansluten SSLSocket.
     * @throws Exception om SSL-konfigurationen saknas eller anslutningen misslyckas.
     */
    private SSLSocket createSSLSocket(String host, int port) throws Exception {
        SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
        return (SSLSocket) factory.createSocket(host, port);
    }

    /**
     * Huvudloopen för nätvärksläsninfstråden.
     * Läser meddelanden från servern och skickar dem till handleMessage().
     * Vid undantag under aktiv anslutning visas felmeddelande och klienten avslutas.
     * "Connection reset" loggas kortfattat då det är förväntat beteende när servern stängs.
     */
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

    /**
     * Parsar och dirigerar ett inkommande servermeddelande till rätt handler.
     * Meddelanden har formatet "TYP data" där data är valfri.
     * @param message Det mottagna meddelandet.
     */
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
                case BOARD_STATE:
                    handleBoardState(data); break;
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
                    ifGameView(v -> v.showPromotionDialog(data)); break;
                case SERVER_CHAT:
                    ifGameView(v -> v.appendChat(data)); break;
                case RESIGNED:
                    handleResigned(data); break;
                case TIMEOUT_RESULT:
                    handleTimeoutResult(data); break;
                default: break;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Unkown message type: " + message + " - Exception: " + e.toString());
        }
    }

    /**
     * Hjälpmetod som kör en åtgärd på gameView om den inte är null.
     * @param action Åtgärdet att utföra på gameView.
     */
    private void ifGameView(Consumer<GameView> action) {
        if (gameView != null) action.accept(gameView);
    }

    /**
     * Hanterar START-meddelandet från servern.
     * Sparar spelarens färg och motståndarens namn, sedan visas spelvyn.
     * @param data "WHITE OpponentName" eller "BLACK OpponentName".
     */
    private void handleStart(String data){
        String[] startParts = data.split(" ", 2);
        color = startParts[0];
        opponentName = startParts[1];
        SwingUtilities.invokeLater(() -> showGamePanel());
    }

    /**
     * Hanterar BOARD_STATE-meddelandet med hela brädets tillstånd.
     * Avkodar via ChessBoard.decode() och skickar till spelvyn.
     * @param data 64 heltal separerade med mellanslag.
     */
    private void handleBoardState(String data){
        int[][] newGrid = ChessBoard.decode(data);
        if (newGrid != null){
            ifGameView(v -> v.updateBoard(newGrid));
        }
    }

    /**
     * Hanterar INVALID-meddelandet, spelarens senaste drag avvisades.
     * Visar felstatus och återställer spelarens tur.
     */
    private void handleInvalid(){
        if (gameView == null) return;
        gameView.showStatus("Invalid move, try again!");
        gameView.resetTurn();
    }

    /**
     * Hanterar CHECKMATE-meddelandet och visar game over overlay.
     * @param data Färgen på den vinnande spelaren.
     */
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

    /**
     * Hanterar MOVE_MADE-meddelandet och lägger till draget i historiken.
     * @param data Algebraisk notation och spelarens färg, t.ex. "e2-e4 WHITE".
     */
    private void handleMoveMade(String data){
        if (gameView == null) return;
        String[] moveParts   = data.split(" ");
        String move          = moveParts[0];
        boolean movedByWhite = Protocol.WHITE.equals(moveParts[1]);
        gameView.addMoveToHistory(move, movedByWhite);
    }

    /**
     * Hanterar DISCONNECTED-meddelandet, motståndaren tappade koppling eller stängde programmet.
     */
    private void handleDisconnected() {
        if (gameView == null || gameEnded) return;
        gameEnded = true;
        gameView.setGameOver("Game Over", "Opponent disconnected");
    }

    /**
     * Hanterar RESIGNED-meddelandet.
     * @param data Färgen på den som resignerade: "WHITE" eller "BLACK".
     */
    private void handleResigned(String data) {
        if (gameView == null) return;
        gameEnded = true;
        boolean iWon = !data.equals(color);
        if (iWon) {
            gameView.setGameOver("Victory!", "Opponent resigned");
        } else {
            gameView.setGameOver("Defeat", "You resigned");
        }
    }

    /**
     * Skickar RESIGN till servern.
     * Servern sänder sedan RESIGNED till båda spelarna.
     */
    public void sendResign() {
        if (out != null){
            out.println(Protocol.RESIGN.name());
        }
    }

    /**
     * Hanterar TIMEOUT_RESULT-meddelandet.
     * En spelare fick slut på tid.
     * @param data Färgen på den vinnande spelaren: "WHITE" eller "BLACK".
     */
    private void handleTimeoutResult(String data) {
        if (gameView == null) return;
        gameEnded = true;
        boolean iWon = data.equals(color);
        if (iWon) {
            gameView.setGameOver("Victory!", "on time");
        } else {
            gameView.setGameOver("Defeat", "Time's up!");
        }
    }

    /**
     * Byter fönstrets innehåll till spelvyn och skickar READY till servern.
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

    /**
     * Skickar spelarens val vid bondeförvandling till servern.
     * @param pieceCode Pjäskoden: "Q", "R", "B" eller "N".
     */
    public void sendPromotionResponse(String pieceCode){
        if (out != null){
            out.println(Protocol.PROMOTE_RESPONSE.name() + " " + pieceCode);
        }
    }

    /**
     * Skickar ett drag till servern via Move.encode().
     * @param move Draget att skicka.
     */
    public void sendMove(Move move) {
        if (out != null)
            out.println(move.encode());
    }

    /**
     * Skickar ett chattmeddelande till servern.
     * Servern vidarebefordrar det till båda spelarna med avsändarens namn.
     * @param text meddelandetexten.
     */
    public void sendChat(String text) {
        if (out != null){
            out.println(Protocol.CHAT.name() + " " + text);
        }
    }

    /**
     * Skickar TIMEOUT till servern när spelarens tid tagit slut.
     * Servern sänder sedan TIMEOUT_RESULT till båda spelarna.
     */
    public void sendTimeout() {
        if (out != null){
            out.println(Protocol.TIMEOUT.name());
        }
    }

    /**
     * Återgår till anslutningspanelen efter ett avslutat parti.
     * Stänger socket och strömmar, nollställer tillstånd och visar anslutningsskärmen.
     * Kallas av New Game knappen i game over overlayen.
     */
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
            shutdown(1);
        });
    }

    /**
     * Utför en säker nedstängning av applikationen genom att stänga strömmar,
     * socketen och frigöra fönsterresurser.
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