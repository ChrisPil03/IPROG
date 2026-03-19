import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Client-klass för uppgift 4.2.1 utbyggd från uppgift 2.1.1.
 * Hanterar en SSLsocket-anslutning till en server och tillhandalhåller ett
 * grafiskt användargränssnitt för att skicka och ta emot chattmeddelanden.
 * 
 * @author Chris Pilegård
 */

public class Client extends JFrame implements Runnable{

    private final String host;
    private final int port;
    private Socket socket = null;
    private BufferedReader in = null;
    private PrintWriter out = null;
    
    private Thread thread;
    private volatile boolean running = true;

    private JTextArea chatArea = new JTextArea();
    private JTextField inputField = new JTextField();

    /**
     * Startpunk för applikationen.
     * Läser in host och port från kommandoradsargument om de finns,
     * annars används standardvärden (lokalhost:2000)
     * 
     * @param args Kommandoradsargument (index 0: host, index 1: port).
     */
    public static void main(String[] args){
        String host = "127.0.0.1";
        int port = 2000;

        if (args.length != 0){
            host = args[0];
            if (args.length != 1){
                port = Integer.parseInt(args[1]);
            }
        }

      new Client(host, port);
    }

    /**
     * Konstruerar en ny klient, sätter upp användargränssnittet,
     * ansluter till servern och startar lyssnartråden.
     * 
     * @param host Adress till sevrvern.
     * @param port Portnummret som servern lyssnar på.
     */
    public Client(String host, int port){
        this.host = host;
        this.port = port;

        setupUI();
        connect();

        thread = new Thread(this);
        thread.start();

    }

    /**
     * Initierar det grafiska användargränssnittet, konfigurerar fönsterinställningar
     * och lägger till händelselyssnare för komponenterna.
     */
    private void setupUI(){
        inputField.addActionListener(new L2());
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        getContentPane().add(new JScrollPane(chatArea), BorderLayout.CENTER);
        getContentPane().add(inputField, BorderLayout.SOUTH);
        setLocationRelativeTo(null);
        setSize(400, 200);
        addWindowListener(new L1());
        setVisible(true);
    }

    /**
     * Upprättar en nätverksanslutning till servern via SSL socket.
     * Initierar in- och utströmmar med teckenkod ISO-8859-1.
     */
    private void connect(){
        try {
            socket = createSSLSocket();
            setTitle("Connected to: " + host + " - on port: " + port);
        } catch (Exception e) {
            System.out.println("Failed to connect via SSL socket: " + e.toString());
            e.printStackTrace();
        }
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "ISO-8859-1"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "ISO-8859-1"), true);
        } catch (IOException e) {
            System.out.println("Failed to initiate streams: " + e.toString());
            shutdown(1);
        }
    }

    /**
     * Skapar en SSL-socket med klientens truststore.
     * @return En ansluten SSLSocket.
     * @throws Exception om SSL-konfigurationen saknas eller anslutningen misslyckas.
     */
    private SSLSocket createSSLSocket() throws Exception {
        SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
        return (SSLSocket) factory.createSocket(host, port);
    }

    /**
     * Klientens huvudloop som körs i en separat tråd.
     * Läser inkommande meddelanden från servern och skriver ut dem i chattfönstret.
     */
    @Override
    public void run() {
        String message = "";

        try {
            while (running && (message = in.readLine()) != null){
                chatArea.append(message + "\n");
                chatArea.setCaretPosition(chatArea.getText().length());
            }
            connectionLost();
        } catch (Exception e) {
            System.out.println("Exception generated: " + e.toString());
            connectionLost();
        }
    }

    /**
     * Skickar ett textmeddelande till server via utstömmen.
     * Om meddelandet är "exit" påbörjas kontrollerad nedstängning.
     * 
     * @param message Texten som ska skickas
     */
    public void sendMessage(String message) {
        out.println(message);
        if (message.equalsIgnoreCase("exit")){
            shutdown(0);
        }
    }

    /**
     * Hanterar oväntade avbrott i anslutningen.
     * Informerar användaren, stänger av input-fältet och
     * väntar en kort stund innan programmet stängs ner.
     */
    private void connectionLost() {
        chatArea.append("CONNECTION TO SERVER LOST.\nSHUTTING DOWN.\n");
        inputField.setEnabled(false);
        try {
            Thread.sleep(3000);
        } catch (Exception e) {
            System.out.print("Connection lost. Thread could not sleep. " + e.toString());
        }
        shutdown(1);
    }

    /**
     * Utför en säker nedstängning av applikationen genom att stänga strömmar,
     * socketen och frigöra fönsterresurser.
     * 
     * @param status Exit-statuskoden som skickas till operativsystemet
     *               (0 för normal anslutning, 1 för annat fall).
     */
    public void shutdown(int status){
        running = false;
        dispose();

        try{
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException e){
            System.out.println("Exception generated: " + e.toString());
        }

        System.exit(status);
    }

    /**
     * Intern klass för att hantera fönsterhändelser.
     * Ser till att programmet stängs ner korrekt när användaren stänger fönstret.
     */
    class L1 extends WindowAdapter{
        public void windowClosing(WindowEvent e){
            Client.this.shutdown(0);
        }

        public void windowClosed(WindowEvent e){
            System.exit(1);
        }
    }

    /**
     * Intern klass för att hantera händelser i textfältet.
     * Skickar texten till server när användaren trycker på Enter.
     */
    class L2 implements ActionListener {
        public void actionPerformed(ActionEvent e){
            Client.this.sendMessage(Client.this.inputField.getText());
            Client.this.inputField.setText("");
        }
    }
}