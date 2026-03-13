/**
 * Trådklass som implementerar Runnable.
 * Fungerar på samma sätt som T1 men använder Runnable-interface.
 */
public class T2 implements Runnable{
    
    private volatile boolean alive = true;
    private volatile boolean active  = true;

    /**
     * Körs när tråden startas via Thread-objekt
     */
    @Override
    public void run() {
        while (alive){
            while (active) {
                System.out.println("T2: Tråd 2");
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e){
                    System.out.println("T2 active loop " + e.getMessage());
                    stopThread();
                }
            }
            try {
                Thread.sleep(25); 
            } catch(InterruptedException e) {
                System.out.println("T2 alive loop " + e.getMessage());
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
     * Pausar eller återuptar tråden.
     * 
     * @param pause true för paus, false för att fortsätta
     */
    public void pauseThread(boolean pause){
        active = !pause;
    }
}
