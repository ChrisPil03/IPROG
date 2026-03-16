import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * ClientHandler-klass för uppgift 2.1.2
 * Hanterar kommunikationen med en specifik klient.
 * Körs i en egen tråd för att kunna läsa inkommande meddelanden utan att blockera servern.
 * 
 * @author Chris Pilegård
 */
public class ClientHandler implements Runnable{
    
    private Socket socket;
    private Server server;
    private BufferedReader in;
    private PrintWriter out;
    private Thread thread;

    /**
     * Skapar en ny ClientHandler, sätter upp strämmar och startar en ny tråd.
     * @param socket Klientens socket-anslutning.
     * @param server Referens till huvudservern för att kunna anropa broadcast och removeClient.
     */
    public ClientHandler(Socket socket, Server server){
        this.socket = socket;
        this.server = server;

        setupStreams();

        thread = new Thread(this);
        thread.start();
    }

    /**
     * Initierar in- och utströmmar med teckenkodning ISO-8859-1.
     */
    private void setupStreams(){
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "ISO-8859-1"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "ISO-8859-1"), true);
        } catch (IOException e) {
            System.out.println("FAILED: STREAM SETUP");
        }
    }

    /**
     * Returnerar socketen som är kopplad till denna klient.
     * @return Klientens socket.
     */
    public Socket getSocket(){
        return socket;
    }

    /**
     * Skickar ett meddelande till den klient som denna hanterare ansvarar för.
     * @param sender Den socket som ursprungligen skickade meddelandet (för att visa användarens namn)
     * @param message Själva meddelandet.
     */
    public void send(Socket sender, String message){
        out.println(sender.getInetAddress().getHostName() + ": " + message);
    }

    /**
     * Lyssnar kontinuerligt efter inkommande meddelanden från klienten.
     * Om klienten skickar "exit" eller kopplar ner, avslutas loopen och resurserna rensas.
     */
    public void run(){
        String message;

        try {
            while ((message = in.readLine()) != null){
                if (message.equalsIgnoreCase("exit")) break;
                server.broadcast(socket, message);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Run exception generated: " + e.toString());
        }

        cleanup();
        server.removeClient(this);
    }

    /**
     * Stänger strömmar och socket-anslutningen för att frigöra systemresurser.
     */
    private void cleanup(){
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (Exception e) {
            System.out.println("Cleanup exception generated: " + e.toString());
        }
    }
}