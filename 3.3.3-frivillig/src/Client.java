import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Vector;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;

/**
 * Uppgift 3.3.3.
 * Ett trådat RMI-klientsideprogram som använder metoder ur en RMI-Server för att lägga till, pausa
 * och rita ut bollar i ett användargränssnitt.
 * 
 * Notera att callbacks enbart fungerar när klienten och servern körs på samma maskin eller
 * i samma lokala nätverk.
 * 
 * @author Chris Pilegård.
 */
public class Client extends JFrame implements Runnable, RemoteClient{
    
    private RemoteServer remoteServer = null;
    private Thread thread;
    private int xLimit = 500;
    private int yLimit = 500;
    private int maxRadius = 70;
    private Vector<Integer> ballsRaw = new Vector<>();
    private int clientPort;
    private boolean running = true;

    /**
     * Programmets startpunkt, behöver host som ett argument för att starta.
     * @param args Kommandargument, argument 0 är den host som clienten ska koppla sig till, argument 1 är frivillig klientport.
     */
    public static void main(String[] args){
        if (args.length >= 1){
            int clientPort;
            try {
                clientPort = args.length >= 2 ? Integer.parseInt(args[1]) : 1100;
            } catch (NumberFormatException e) {
                System.out.println("Failed to parse command argument 1: " + e.getMessage());
                clientPort = 1100;
            }

            new Client(args[0], clientPort);
        }else{
            System.out.println("Must be started with a given host as an argument.");
        }

    }

    /**
     * Skapar en ny klientinstans.
     * Tar emot en host och en port, hämtar det RMI-serversidoprogram som host pekar på
     * och registrerar klienten i ett register med angiven port. Registrerar denna klient hos servern.
     * Konfgurerar användargränssnittet och startar tråden som huvudloopen kör på.
     * @param host den host som klienten ska hitta.
     * @param clientPort den port denna klient ska regristrera sig på.
     */
    public Client(String host, int clientPort){
        this.clientPort = clientPort;
        try {
            remoteServer = (RemoteServer)Naming.lookup("rmi://" + host + "/" + "server_callbacks");
            LocateRegistry.createRegistry(clientPort);
            UnicastRemoteObject.exportObject(this, 0);
            Naming.rebind("//localhost:" + clientPort + "/client_callbacks", this);
            remoteServer.registerClient("localhost:" + clientPort);
        } catch (Exception e) {
            System.out.println("Remote connection failure: " + e.getMessage());
            e.printStackTrace();
        }

        setSize(xLimit, yLimit);
        setVisible(true);
        addKeyListener(new KeyL());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { shutdown(0);}
        });

        thread = new Thread(this);
        thread.start();
    }

    /**
     * Huvudloopen, hämtar positionen och radien för all bollar som körs på servern,
     * uppdaterar användargränssnittet för att visa dessa bollar.
     */
    @Override
    public void run(){
        while (running){
            Vector<Integer> ballsRawTmp = null;

            try {
                ballsRawTmp = remoteServer.getBalls();
            } catch (RemoteException e) {
                System.out.println("Failed to get balls: " + e.getMessage());
                e.printStackTrace();
            }

            if (ballsRawTmp == null) continue;

            Graphics graphics = getGraphics();
            graphics.setColor(getBackground());

            for (int i = 0; i < ballsRaw.size(); i += 3){
                int xBall = ballsRaw.elementAt(i);
                int yBall = ballsRaw.elementAt(i + 1);
                int radiusBall = ballsRaw.elementAt(i + 2);
                graphics.fillOval(xBall, yBall, radiusBall, radiusBall);
            }

            ballsRaw = ballsRawTmp;

            for (int i = 0; i < ballsRaw.size(); i += 3){
                int xBall = ballsRaw.elementAt(i);
                int yBall = ballsRaw.elementAt(i + 1);
                int radiusBall = ballsRaw.elementAt(i + 2);
                int blueColor = radiusBall * 255 / maxRadius;

                if (blueColor > 255) blueColor = 255;
                if (blueColor < 0) blueColor = 0;

                graphics.setColor(new Color(0, 0, blueColor));
                graphics.fillOval(xBall, yBall, radiusBall, radiusBall);
            }

            this.setTitle("Antal bollar: " + ballsRaw.size() / 3);

            try {
                Thread.sleep(50);
            } catch (Exception e) {
                System.out.println("Failed to sleep: " + e.getMessage());
            }
        }
    }

    /**
     * Printar ut angivet meddelande i terminalen.
     */
    @Override
    public void showServerClients(String message) throws RemoteException {
        System.out.println(message);
    }

    /**
     * Frigör resurser, avregistrerar klienten hos servern och stänger programmet.
     * @param status Avslutstatus.
     */
    private void shutdown(int status){
        running = false;
        dispose();
        try {
            remoteServer.unregisterClient("localhost:" + clientPort);
        } catch (Exception e) {
            System.out.println("Failed to unregister: " + e.getMessage());
        }
        System.exit(status);
    }

    /**
     * Inre key listener klass för att hantera tangentbordshändelser.
     */
    class KeyL extends KeyAdapter{
        public void keyPressed(KeyEvent event){
            try {
                if (event.getKeyChar() == '+'){
                    remoteServer.addBall();
                }

                if (event.getKeyChar() == 'p'){
                    remoteServer.pauseBalls();
                }

                if (event.getKeyChar() == 'e'){
                    shutdown(0);
                }
            } catch (Exception e) {
                System.out.println("Exception generated: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}