import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Vector;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Serverklass baserad på serverklassen från uppgift 2.1.2.
 * Lyssnar efter inkommande anslutingar och parar ihop spelare i olika GameSessions.
 * 
 * Försöker starta med SSL/TLS baserad på uppgift 4.2.1,
 * faller tillbaka på vanliga socket om keystore saknas eller SSL inte är tillgänglig.
 * 
 * @author Chris Pilegård
 */
public class ChessServer extends JFrame implements Runnable{

    private final int port;
    private ServerSocket serverSocket;
    private Thread thread;
    private Vector<ChessClientHandler> clientVector = new Vector<>();
    private JTextArea logArea = new JTextArea();

    private ChessClientHandler waitingPlayer = null;

    /**
     * Startpunkt för servern.
     * @param args Kommandoradsargument, där det första argumentet kan vara portnummret.
     */
    public static void main(String[] args){
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 2000;
        new ChessServer(port);
    }

    /**
     * Skapar en ny serverinstans och initierar gränsnittet samt nätverkslyssnare.
     * @param port Den port som servern ska lyssna på.
     */
    public ChessServer(int port){
        this.port = port;
        setupUI();
        startServer();
    }

    /**
     * Konfigurerar det grafiska gränssnittet.
     */
    private void setupUI(){
        logArea.setEditable(false);
        getContentPane().add(new JScrollPane(logArea), BorderLayout.CENTER);
        setSize(450, 250);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { shutdown(0); }  
        });
        setVisible(true);
    }

    /**
     * Försöker starta en SSL-server. Om det misslyckas startas istället en vanlig okrypterad server.
     * Startar accept-tråden när socket är öppen.
     */
    private void startServer(){
        try {
            serverSocket = createSSLServerSocket();
            logMessage("SSL server started on port " + port);

        } catch (Exception e) {
            logMessage("SSL not available (" + e.toString() + "), using plain socket.");
            try {
                serverSocket = new ServerSocket(port);
                logMessage("Plain server started on port " + port);
            } catch (IOException ex) {
                logMessage("FAILED TO START SERVER: " + e.toString());
                return;
            }
        }
        updateTitle();
        thread = new Thread(this);
        thread.start();
    }

    /**
     * Skapar en SSL-serversocket med serverns keystore.
     * Behöver ingen klientautentisering.
     * @return En konfigurerad SSLServerSocket.
     * @throws Exception om SSL-konfigurationen saknas eller är falaktig.
     */
    private SSLServerSocket createSSLServerSocket() throws Exception {
        SSLServerSocketFactory factory = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
        SSLServerSocket sslSocket = (SSLServerSocket) factory.createServerSocket(port);
 
        sslSocket.setNeedClientAuth(false);
 
        return sslSocket;
    }

    /**
     * Serverns huvudloop som väntar på och accepterar inkommande klientanslutningar.
     */
    @Override
    public void run(){
        while (true){
            try {
                Socket clientSocket = serverSocket.accept();
                addClient(clientSocket);

            } catch (IOException e) {
                logMessage("Accept failed: " + e.toString());
            }
        }
    }

    /**
     * Skapar en ny ChessClientHandler för en ansluten klient och lägger till den i klientlistan.
     * @param socket Socketanslutningen till den nya klienten.
     */
    private synchronized void addClient(Socket socket) {
        ChessClientHandler handler = new ChessClientHandler(socket, this);
        clientVector.add(handler);
        updateTitle();
    }
    
    /**
     * Tar bort en klient från klientlistan.
     * Om klienten väntade i lobbyn nollställs waitingPlayer.
     * 
     * @param handler Den handler som ska tas bort.
     */
    public synchronized void removeClient(ChessClientHandler handler){
        clientVector.remove(handler);
        if (waitingPlayer == handler) waitingPlayer = null;
        updateTitle();
        logMessage("Client disconnected: " + handler.getPlayerName());
    }

    /**
     * Kallas när en klient har skickat sitt spelarnamn och sökt efter en match.
     * Om ingen väntar på en match blir klienten placerad i lobbyn som waitingPlayer.
     * Om en klient redan väntar på en match startar ett nytt parti mellan dem.
     * 
     * @param handler Den handler som är redo.
     */
    public synchronized void playerReady(ChessClientHandler handler) {
        logMessage("Player ready: " + handler.getPlayerName());
 
        if (waitingPlayer == null) {
            waitingPlayer = handler;
            handler.sendMessage(Protocol.WAITING.name());
            logMessage("Player waiting for opponent.");
        } else {
            ChessClientHandler white = waitingPlayer;
            ChessClientHandler black = handler;
            waitingPlayer = null;
 
            GameSession session = new GameSession(white, black);
            white.setSession(session);
            black.setSession(session);
 
            white.sendMessage(Protocol.START.name() + " " + Protocol.WHITE + " " + black.getPlayerName());
            black.sendMessage(Protocol.START.name() + " " + Protocol.BLACK + " " + white.getPlayerName());
 
            logMessage("Game started: " + white.getPlayerName() + " vs " + black.getPlayerName());
        }
    }

    /**
     * Lägger till ett meddelande i serverloggen.
     * @param message Meddelandet att logga.
     */
    public void logMessage(String message){
        SwingUtilities.invokeLater(() -> logArea.append(message + "\n"));
    }

    /**
     * Uppdaterar fönstrets titel med port och antal anslutna klienter.
     */
    private void updateTitle(){
        setTitle("ChessServer - port: " + port + " - clients: " + clientVector.size());
    }

    /**
     * Stänger ner servern och avslutar programmet.
     * @param status
     */
    public void shutdown(int status){
        dispose();
        System.exit(status);
    }
}