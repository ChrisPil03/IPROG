public class T1 extends Thread {

    private volatile boolean alive = true;
    private volatile boolean active = true;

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

    public void stopThread(){
        alive = false;
        active = false;
    }

    public void pauseThread(boolean p){
        active = !p;
    }
}
