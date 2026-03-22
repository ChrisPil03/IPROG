import java.rmi.Naming;
import java.rmi.RemoteException;
import java.util.Vector;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;

/**
 * Uppgift 3.3.1. Gjord tillsammans med uppgift 3.3.2 och enbart testad lokalt.
 * 
 * Ett trådat RMI-klientsideprogram som använder metoder ur en RMI-Server för att lägga till, pausa
 * och rita ut bollar i ett användargränssnitt.
 * @author Chris Pilegård.
 */
public class Client extends JFrame implements Runnable{
    
    private RemoteServer remoteServer = null;
    private Thread thread;
    private int xLimit = 500;
    private int yLimit = 500;
    private int maxRadius = 70;
    private Vector<Integer> ballsRaw = new Vector<>();
    private boolean running = true;

    /**
     * Programmets startpunkt, behöver host som ett argument för att starta.
     * @param args Kommandargument, argument 0 är den host som clienten ska koppla sig till.
     */
    public static void main(String[] args){
        if (args.length == 1){
            new Client(args[0]);
        }else{
            System.out.println("Must be started with a given host as an argument.");
        }

    }

    /**
     * Skapar en ny klientinstans.
     * Tar emot en host och hämtar det RMI-serversidoprogram som host pekar på.
     * Konfgurerar användargränssnittet och startar tråden som huvudloopen kör på.
     * @param host den host som klienten ska hitta.
     */
    public Client(String host){
        String url = "rmi://" + host + "/";

        try {
            remoteServer = (RemoteServer)Naming.lookup(url + "server");
        } catch (Exception e) {
            System.out.println("Failed lookup remote server: " + e.getMessage());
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
     * Frigör resurser och stänger programmet.
     * @param status Avslutstatus.
     */
    private void shutdown(int status){
        running = false;
        dispose();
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
            } catch (RemoteException e) {
                System.out.println("Exception generated: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}
