import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Hanterar kommunikationen mellan klient och server, baserad på ClientHandler från uppgift 2.1.2.
 * Varje ansluten spelare får en egen instans som körs i en separat tråd.
 * Läser inkommande meddelanden och vidarebefordrar dem till den aktiva GameSession.
 * 
 * @author Chris Pilegård
 */
public class ChessClientHandler implements Runnable{
    
    private final Socket socket;
    private final ChessServer server;
    private BufferedReader in;
    private PrintWriter out;
    private Thread thread;

    private String playerName = "Unknown";
    private GameSession session = null;

    /**
     * Skapar en ny handler för en ansluten klient.
     * Initierar strömmar och startar lyssnartråden.
     * @param socket Socketanslutningen till klienten.
     * @param server Referens till servern.
     */
    public ChessClientHandler(Socket socket, ChessServer server){
        this.socket = socket;
        this.server = server;
        setupStreams();
        thread = new Thread(this);
        thread.start();
    }

    /**
     * Initierar in- och utströmmar med ISO-8859-1-kodning.
     */
    private void setupStreams(){
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "ISO-8859-1"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "ISO-8859-1"), true);
        } catch (IOException e) {
            System.out.println("FAILED: STREAM SETUP - " + e.toString());
        }
    }

    /**
     * Huvudloopen för klienttråden.
     * Det första meddelandet som tas emot tolkas alltid som spelarens namn.
     * Därefter vidarebefordras alla meddelanden till den aktiva GameSession.
     * När anslutningen bryts städas resurser upp och servern notifieras.
     */
    @Override
    public void run() {
        try {
            playerName = in.readLine();
            server.logMessage("Player joined: " + playerName);
            server.playerReady(this);
 
            String message;
            while ((message = in.readLine()) != null) {
                if (session != null) {
                    session.handleMessage(this, message);
                }
            }
        } catch (Exception e) {
            if (socket != null && !socket.isClosed()){
                System.out.println("Handler exception: " + e.toString());
            }
        }
 
        cleanup();
        server.removeClient(this);
        if (session != null) session.playerDisconnected(this);
    }

    /**
     * Skickar ett meddelande till klienten.
     * @param message Meddelandet att skicka.
     */
    public void sendMessage(String message){
        if (out != null) out.println(message);
    }

    /**
     * Stänger alla nätverksresurser för denna handler.
     */
    private void cleanup(){
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (Exception e) {
            System.out.println("Cleanup exception: " + e.toString());
        }
    }

    public Socket getSocket(){
        return socket;
    }

    public String getPlayerName(){
        return playerName;
    }

    public void setSession(GameSession session){
        this.session = session;
    }
}