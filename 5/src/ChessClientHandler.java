import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;

public class ChessClientHandler implements Runnable{
    
    private final Socket socket;
    private final ChessServer server;
    private BufferedReader in;
    private PrintWriter out;
    private Thread thread;

    private String playerName = "Unknown";
    private GameSession session = null;

    public ChessClientHandler(Socket socket, ChessServer server){
        this.socket = socket;
        this.server = server;
        setupStreams();
        thread = new Thread(this);
        thread.start();
    }

    private void setupStreams(){
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "ISO-8859-1"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "ISO-8859-1"), true);
        } catch (IOException e) {
            System.out.println("FAILED: STREAM SETUP - " + e.toString());
        }
    }

    @Override
    public void run() {
        try {
            // First message is always the player's name
            playerName = in.readLine();
            server.logMessage("Player joined: " + playerName);
 
            // Notify server name is known - triggers lobby pairing
            server.playerReady(this);
 
            String message;
            while ((message = in.readLine()) != null) {
                if (session != null) {
                    session.handleMessage(this, message);
                }
            }
        } catch (Exception e) {
            System.out.println("Handler exception: " + e.toString());
        }
 
        cleanup();
        server.removeClient(this);
        if (session != null) session.playerDisconnected(this);
    }

    public void sendMessage(String message){
        if (out != null) out.println(message);
    }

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