/**
 * Huvudklass för uppgift 1.1 Multitrådning.
 * Startar, pausar och stoppar två trådar (T1 och T2)
 * 
 * @author Chris Pilegård
 */
public class Main {

    /**
     * Hjälpmetod till huvudprogrammet som pausar den aktuella tråden i fem sekunder.
     */
    private static void sleep5Seconds() {
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Programmets startpunkt
     * 
     * @param args kommandoradsargument (används ej)
     */
    public static void main(String[] args) {
        
        T1 t1 = new T1();
        t1.start();

        sleep5Seconds();

        T2 t2Runnable = new T2();
        Thread t2 = new Thread(t2Runnable);
        t2.start();

        sleep5Seconds();

        t2Runnable.pauseThread(true);

        sleep5Seconds();

        t2Runnable.pauseThread(false);

        sleep5Seconds();

        t1.stopThread();

        sleep5Seconds();

        t2Runnable.stopThread();
    }
}