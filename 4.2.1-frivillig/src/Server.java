import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.Vector;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

/**
 * Server-klass för uppgift 4.2.1 utbygd från uppgift 2.1.2.
 * En flertrådad serverklass som hanterar inkommande klientanslutningar via TCP.
 * Klassen tillhandahåller ett grafiskt gränssnitt för att logga händelser
 * och hanterar vidarsändningar av meddelanden till alla anslutningar.
 * 
 * @author Chris Pilegård
 */

public class Server extends JFrame implements Runnable {

    private final int port;
    private ServerSocket serverSocket;
    private Thread thread;
    private Vector<ClientHandler> clientVector = new Vector<ClientHandler>();
    private JTextArea logArea = new JTextArea();

    /**
     * Startpunkt för applikationen.
     * 
     * @param args Kommandoradsargument, där det första argumentet kan vara portnummret.
     */
    public static void main(String[] args){
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 2000;
        new Server(port);
    }

    /**
     * Skapar en ny serverinstans och initierar gränsnittet samt nätverkslyssnare.
     * @param port Den port som servern ska lyssna på.
     */
    public Server(int port){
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
        setLocationRelativeTo(null);
        setSize(400, 200);
        addWindowListener(new L1());
        setVisible(true);
    }

    /**
     * Initierar SSL ServerSocket och startar lyssnartråden.
     * Vid fel stängs applikationen ner efter en kort paus.
     */
    private void startServer(){
        try {
            serverSocket = createSSLServerSocket();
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

    /**
     * Skapar en SSL-serversocket med serverns keystore.
     * Behöver ingen klientautentisering.
     * @return En konfigurerad SSLServerSocket.
     * @throws Exception om SSL-konfigurationen saknas eller är falaktig.
     */
    private SSLServerSocket createSSLServerSocket() throws Exception{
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
                Socket clienSocket = serverSocket.accept();
                addClient(clienSocket);
            } catch (IOException e) {
                System.out.println("Accept failed: " + e.toString());
            }
        }
    }

    /**
     * Registrerar en ny klient, skapar en hanterare för den och informerar övriga klienter
     * om anslutningen.
     * @param client Socket-anslutningen till den nya klienten.
     */
    private synchronized void addClient(Socket client){
        broadcast(client, "CLIENT CONNECTED: " + getHost(client));
        ClientHandler ch = new ClientHandler(client, this);
        clientVector.add(ch);
        updateTitle();
    }

    /**
     * Tar bort en klient från listan över aktiva anslutningar och informerar övriga klienter.
     * @param ch Den ClientHandler som ska tas bort.
     */
    public synchronized void removeClient(ClientHandler ch){
        clientVector.remove(ch);
        broadcast(ch.getSocket(), "CLIENT DISCONNECTED: " + getHost(ch.getSocket()));
        updateTitle();
    }

    /**
     * Skickar ett meddelande till alla anslutna klienter och loggar det i serverns fönster.
     * @param sender Den socket som skickade meddelandet.
     * @param message MeddelandeTexten som ska skickas.
     */
    public synchronized void broadcast(Socket sender, String message){
        String line = sender.getInetAddress().getHostName() + ": " + message;
        logMessage(line);
        for (ClientHandler ch : clientVector) {
            ch.send(sender, message);
        }
    }

    /**
     * Uppdaterar fönstrets titelrad med aktuell status och antal anslutna klienter.
     */
    private void updateTitle() {
        try {
            setTitle("SERVER: " + getHost(serverSocket) + " PORT: " + port + " CLIENTS: " + clientVector.size());
        } catch (Exception e) {
            System.out.println("Exception generated: " + e.toString());
        }
    }

    /**
     * Lägger till ett meddelande i loggfönstret på ett trådsäkert sätt.
     * @param message Texten som ska loggas.
     */
    private void logMessage(String message) {
        SwingUtilities.invokeLater(() -> logArea.append(message + "\n"));
    }

    /**
     * Hämtar värdnamnet för en given Socket.
     * @param socket Socketen att kontrollera.
     * @return Värdnamnet som en sträng.
     */
    private String getHost(Socket socket){
        return socket.getInetAddress().getHostName();
    }

    /**
     * Hämtar serverns lokala värdnamn.
     * @param ss ServerSocketen som används.
     * @return Serverns värdnamn.
     */
    private String getHost(ServerSocket ss){
        try {
            ss.getInetAddress();
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "FAILED: GET SERVER HOST";
        }
    }

    /**
     * Avslutar programmet och stänger fönstret.
     * @param status Exit-statuskod
     */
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