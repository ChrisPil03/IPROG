public class T2 implements Runnable{
    
    private volatile boolean alive = true;
    private volatile boolean active  = true;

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

    public void stopThread(){
        alive = false;
        active = false;
    }

    public void pauseThread(boolean p){
        active = !p;
    }
}
