/**
 * Trådklass som ärver från Thread.
 * Skriver ut text en gång per sekund tills tråden antingen pausas eller stoppas.
 */
public class T1 extends Thread {

    private volatile boolean alive = true;
    private volatile boolean active = true;

    /**
     * Körs när tråden startas.
     * Innehåller huvudloopen för tråden.
     */
    @Override
    public void run() {
        while (alive){
            while (active){
                System.out.println("T1: Tråd 1");
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e){
                    System.out.println("T1 active loop " + e.getMessage());
                    stopThread();
                }
            }
            try {
                Thread.sleep(25); 
            } catch(InterruptedException e) {
                System.out.println("T1 alive loop " + e.getMessage());
                stopThread();
            }
        }
    }

    /**
     * Stoppar tråden permanent.
     */
    public void stopThread(){
        alive = false;
        active = false;
    }

    /**
     * Pausar eller eller återupptar tråden.
     * 
     * @param pause true för paus, false för att fortsätta
     */
    public void pauseThread(boolean pause){
        active = !pause;
    }
}
