public class Main {

    private static void sleep5Seconds() {
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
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