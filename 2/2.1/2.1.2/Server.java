import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.Vector;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

public class Server extends JFrame implements Runnable {

    private final int port;
    private ServerSocket serverSocket;
    private Thread thread;
    private Vector<ClientHandler> clientVector = new Vector<ClientHandler>();
    private JTextArea logArea = new JTextArea();

    public static void main(String[] args){
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 2000;
        new Server(port);
    }

    public Server(int port){
        this.port = port;

        setupUI();
        startServer();
    }

    private void setupUI(){
        logArea.setEditable(false);
        getContentPane().add(new JScrollPane(logArea), BorderLayout.CENTER);
        setLocationRelativeTo(null);
        setSize(400, 200);
        addWindowListener(new L1());
        setVisible(true);
    }

    private void startServer(){
        try {
            serverSocket = new ServerSocket(port);
            updateTitle();
            thread = new Thread(this);
            thread.start();
        } catch (Exception e) {
            System.out.println("Failed to start server: " + port);
            logMessage("FAILED TO START SERVER");
            try {
                Thread.sleep(3000);
            } catch (Exception ex) {
                System.out.print("Connection lost. Thread could not sleep. " + ex.toString());
            }
            shutdown(1);
        }
    }

    @Override
    public void run(){
        while (true){
            try {
                Socket clienSocket = serverSocket.accept();
                addClient(clienSocket);
            } catch (IOException e) {
                System.out.println("Accept failed: " + e.toString());
            }
        }
    }

    private synchronized void addClient(Socket client){
        broadcast(client, "CLIENT CONNECTED: " + getHost(client));
        ClientHandler ch = new ClientHandler(client, this);
        clientVector.add(ch);
        updateTitle();
    }

    public synchronized void removeClient(ClientHandler ch){
        clientVector.remove(ch);
        broadcast(ch.getSocket(), "CLIENT DISCONNECTED: " + getHost(ch.getSocket()));
        updateTitle();
    }

    public synchronized void broadcast(Socket sender, String message){
        String line = sender.getInetAddress().getHostName() + ": " + message;
        logMessage(line);
        for (ClientHandler ch : clientVector) {
            ch.send(sender, message);
        }
    }

    private void updateTitle() {
        try {
            setTitle("SERVER: " + getHost(serverSocket) + " PORT: " + port + " CLIENTS: " + clientVector.size());
        } catch (Exception e) {
            System.out.println("Exception generated: " + e.toString());
        }
    }

    private void logMessage(String message) {
        SwingUtilities.invokeLater(() -> logArea.append(message + "\n"));
    }

    private String getHost(Socket socket){
        return socket.getInetAddress().getHostName();
    }

    private String getHost(ServerSocket ss){
        try {
            ss.getInetAddress();
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "FAILED: GET SERVER HOST";
        }
    }

    public void shutdown(int status){
        dispose();
        System.exit(status);
    }

    /**
    * Intern klass för att hantera fönsterhändelser.
    * Ser till att programmet stängs ner korrekt när användaren stänger fönstret.
    */
    class L1 extends WindowAdapter{
        public void windowClosing(WindowEvent e){
            Server.this.shutdown(0);
        }

        public void windowClosed(WindowEvent e){
            System.exit(1);
        }
    }
}
