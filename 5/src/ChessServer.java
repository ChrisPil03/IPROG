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

public class ChessServer extends JFrame implements Runnable{

    private final int port;
    private ServerSocket serverSocket;
    private Thread thread;
    private Vector<ChessClientHandler> clientVector = new Vector<>();
    private JTextArea logArea = new JTextArea();

    private ChessClientHandler waitingPlayer = null;

    public static void main(String[] args){
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 2000;
        new ChessServer(port);
    }

    public ChessServer(int port){
        this.port = port;
        setupUI();
        startServer();
    }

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

    private SSLServerSocket createSSLServerSocket() throws Exception {
        SSLServerSocketFactory factory = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
        SSLServerSocket sslSocket = (SSLServerSocket) factory.createServerSocket(port);
 
        sslSocket.setNeedClientAuth(false);
 
        return sslSocket;
    }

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

    private synchronized void addClient(Socket socket) {
        ChessClientHandler handler = new ChessClientHandler(socket, this);
        clientVector.add(handler);
        updateTitle();
    }
    
    public synchronized void removeClient(ChessClientHandler handler){
        clientVector.remove(handler);
        if (waitingPlayer == handler) waitingPlayer = null;
        updateTitle();
        logMessage("Client disconnected: " + handler.getPlayerName());
    }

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

    public void logMessage(String message){
        SwingUtilities.invokeLater(() -> logArea.append(message + "\n"));
    }

    private void updateTitle(){
        setTitle("ChessServer - port: " + port + " - clients: " + clientVector.size());
    }

    public void shutdown(int status){
        dispose();
        System.exit(status);
    }
}
