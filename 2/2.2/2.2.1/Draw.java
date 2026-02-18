import java.awt.BorderLayout;
import java.awt.Point;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import javax.swing.JFrame;

public class Draw extends JFrame {
    private Paper paper;
    private DatagramSocket socket;
    private InetAddress remoteHost;
    private int remotePort;
    private int myPort;
    private Thread receiver;

    public static void main(String[] args) throws Exception{
        if (args.length != 3){
            System.out.println("Necessary arguments: <myPort> <remoteHost> <remotePort>");
            System.exit(1);
        }

        int myPort = Integer.parseInt(args[0]);
        String remoteHost = args[1];
        int remotePort = Integer.parseInt(args[2]);

        new Draw(myPort, remoteHost, remotePort);
    }
    
    public Draw(int myPort, String remoteHost, int remotePort){
        try {
            socket = new DatagramSocket(myPort);
        } catch (SocketException e) {
            System.out.println("Failed to listen to port");
            System.exit(1);
        }
        try {
            this.remoteHost = InetAddress.getByName(remoteHost);
        } catch (UnknownHostException e) {
            System.out.println("Failed to covert string remote host to InetAdress");
            System.exit(1);
        }
        this.remotePort = remotePort;
        this.myPort = myPort;

        setupUI();
        startReceiver();
    }

    private void setupUI(){
        paper = new Paper(this);
        getContentPane().add(paper, BorderLayout.CENTER);
        setTitle(getMyTitle());
        setSize(640, 480);
        setLocationRelativeTo(null);
        addWindowListener(new L1());
        setVisible(true);
    }

    private void startReceiver(){
        receiver = new Thread(new UdpReceiver(socket, paper));
        receiver.start();
    }

    public void sendPoint(Point point){
        try {
            String message = point.x + " " + point.y;
            byte[] data = message.getBytes("UTF-8");

            DatagramPacket packet = new DatagramPacket(data, data.length, remoteHost, remotePort);
            socket.send(packet);

        } catch (Exception e) {
            System.out.println("Send failed");
        }
    }

    private String getMyTitle(){
        return "UDP Whiteboard - Port: " + myPort;
    }

    /**
    * Avslutar programmet och stänger fönstret.
    * @param status Exit-statuskod
    */
    public void shutdown(int status){
        dispose();
        System.exit(status);
    }

    /**
    * Intern klass för att hantera fönsterhändelser.
    * Ser till att programmet stängs ner korrekt när användaren stänger fönstret.
    */
    class L1 extends WindowAdapter{
        public void windowClosing(WindowEvent e){
            Draw.this.shutdown(0);
        }

        public void windowClosed(WindowEvent e){
            System.exit(1);
        }
    }
}