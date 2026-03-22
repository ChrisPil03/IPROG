import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Random;
import java.util.Vector;
import java.rmi.registry.LocateRegistry;

/**
 * Uppgift 3.3.2. Gjord tillsammans med uppgift 3.3.1 och enbart testad lokalt med den klienten.
 * En remote serverklass som hanterar bollar.
 * 
 * @author Chris Pilegård.
 */
public class Server extends UnicastRemoteObject implements RemoteServer{

    private int xLimit = 500;
    private int yLimit = 500;
    private Vector<Ball> balls = new Vector<>();

    /**
     * Programmets startpunkt.
     * Skapar en ny Server, skapar ett nytt register på port 1099 och binder servern till namnet "server"
     * för att remotely kunna komma åt servern och kalla dess metoder.
     * @param args Kommandoradsargument.
     */
    public static void main(String[] args){
        try {
            Server server = new Server();
            LocateRegistry.createRegistry(1099);
            Naming.rebind("server", server);
            System.out.println("Server bound");
        } catch (Exception e) {
            System.out.println("Exception generated: " + e.toString());
            e.printStackTrace();
        }
    }

    /**
     * Skapar en ny serverinstans.
     * @throws RemoteException kastas vid misslyckande av att skapa serverinstans.
     */
    public Server() throws RemoteException{}
    
    /**
     * Skapar en ny bollinstans och lägger och sparar den.
     */
    @Override
    public synchronized void addBall() throws RemoteException {
        balls.add(new Ball());
    }

    /**
     * Tar bort en angiven boll.
     * @param ball Den boll som ska tas bort.
     */
    public synchronized void removeBall(Ball ball){
        balls.remove(ball);
    }

    /**
     * Om bollarna är aktiva sätts de till inaktiva.
     * Om bollarna är inaktiva sätts de till aktiva.
     */
    @Override
    public synchronized void pauseBalls() throws RemoteException {
        for (int i = 0; i < balls.size(); i++){
            balls.elementAt(i).active = balls.elementAt(i).active ? false : true;
        }
    }

    /**
     * @return en Vector med alla bollars position och radius.
     */
    @Override
    public Vector<Integer> getBalls() throws RemoteException {
        Vector<Integer> vec = new Vector<>();

        for (int i = 0; i < balls.size(); i++){
            Ball ball = balls.elementAt(i);
            vec.add(ball.x);
            vec.add(ball.y);
            vec.add(ball.radius);
        }
        return vec;
    }
    
    /**
     * Innre klass som representerar en boll körs i egen tråd.
     */
    class Ball extends Thread{
        private boolean alive = true;
        private boolean active = true;
        private Random random = new Random();
        public int maxRadius = 70;
        public int radius = random.nextInt(maxRadius);
        public int x = xLimit / 2 - radius / 2;
        public int y = yLimit / 2 - radius / 2;
        public int dx;
        public int dy;
        public int dMax = 5;
        public int ddx = 1;
        public int ddy = 1;

        /**
         * Skapr en ny bollinstans med random rikting och hastighet.
         * Startar huvudloopen för bollen.
         */
        Ball(){
            if (random.nextInt(2) == 1) ddx = -1;
            dx = (1 + random.nextInt(dMax)) * ddx;
            if (random.nextInt(2) == 1) ddy = -1;
            dy = (1 + random.nextInt(dMax)) * ddy;

            start();
        }

        /**
         * Huvudloopen för denna boll.
         * Uppdaterar bollens position, storlek och dödar bollen om radiusen blir noll eller mindre.
         */
        public void run(){
            while(alive){
                while(active){
                    if (x <= 0 || x >= xLimit - radius){
                        dx *= -1;
                        radius -= 2;
                    }
                    if (y <= 30 || y >= yLimit - radius){
                        dy *= -1;
                        radius -= 3;
                    }
                    if (radius <= 0){
                        killBall();
                    }else{
                        x += dx;
                        y += dy;
                    }

                    try {
                        sleep(10 + radius);
                    } catch (Exception e) {
                        System.out.println("Ball failed to sleep: " + e.toString());
                    }
                }

                try {
                    sleep(50);
                } catch (Exception e) {
                    System.out.println("Inactive alive ball failed to sleep: " + e.toString());
                }
            }
        }

        /**
         * Dödar denna boll och tar bort den från servern.
         */
        private void killBall(){
            active = false;
            alive = false;
            removeBall(this);
        }
    }
}