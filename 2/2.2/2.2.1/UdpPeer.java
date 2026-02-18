import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import javax.swing.SwingUtilities;

public class UdpPeer implements Runnable {
    private DatagramSocket socket;
    private InetAddress remoteHost;
    private int remotePort;
    private Paper paper;
    private Thread receiver;

    public UdpPeer(int myPort, String remoteHost, int remotePort){
        try {
            socket = new DatagramSocket(myPort);
            this.remoteHost = InetAddress.getByName(remoteHost);
            this.remotePort = remotePort;
        } catch (Exception e) {
            System.out.println("Exception generated: " + e.toString());
        }

        receiver = new Thread(this);
        receiver.start();
    }

    @Override
    public void run() {
        try {
            while (true){
                byte[] buffer = new byte[1024];
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String message = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                BrushStroke brushStrokePoint = BrushStroke.decode(message);

                SwingUtilities.invokeLater(() -> {
                    if (paper != null){
                        paper.addRemotePoint(brushStrokePoint);
                    }
                });
            }
        } catch (IOException e) {
            System.out.println("Exception generated: " + e.toString());
        }
    }

    public void send(BrushStroke stroke){
        try {
            byte[] data = stroke.encode().getBytes(StandardCharsets.UTF_8);
            DatagramPacket packet = new DatagramPacket(data, data.length, remoteHost, remotePort);

            socket.send(packet);

        } catch (Exception e) {
            System.out.println("Failed to send brush stroke: " + e.toString());
        }
    }

    public void setPaper(Paper paper){
        this.paper = paper;
    }
}