import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Vector;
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
            serverSocket = new ServerSocket(port);
            updateTitle();
            logMessage("Server started on port " + port);
            thread = new Thread(this);
            thread.start();
        } catch (Exception e) {
            logMessage("FAILED TO START SERVER: " + e.toString());
        }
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

    private synchronized void addClient(Socket socket){
        ChessClientHandler handler = new ChessClientHandler(socket, this);
        clientVector.add(handler);
        setTitle("ChessServer - port: " + port + " - clients: " + clientVector.size());
        logMessage("Player joined: " + handler.getPlayerName());

        if (waitingPlayer == null){
            waitingPlayer = handler;
            handler.sendMessage("WAITING");
            logMessage("Player waiting for opponent.");
        } else{
            ChessClientHandler white = waitingPlayer;
            ChessClientHandler black = handler;
            waitingPlayer = null;

            GameSession session = new GameSession(white, black);
            white.setSession(session);
            black.setSession(session);

            white.sendMessage("START WHITE " + black.getPlayerName());
            black.sendMessage("START BLACK " + white.getPlayerName());

            session.start();

            logMessage("Game started: " + white.getPlayerName() + " vs " + black.getPlayerName());
        }
    }
    
    public synchronized void removeClient(ChessClientHandler handler){
        clientVector.remove(handler);
        if (waitingPlayer == handler) waitingPlayer = null;
        updateTitle();
        logMessage("Client disconnected: " + handler.getPlayerName());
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
