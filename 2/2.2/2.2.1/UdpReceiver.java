import java.awt.Point;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.nio.charset.StandardCharsets;
import javax.swing.SwingUtilities;

public class UdpReceiver implements Runnable {
    private DatagramSocket socket;
    private Paper paper;

    public UdpReceiver(DatagramSocket socket, Paper paper){
        this.socket = socket;
        this.paper = paper;
    }

    @Override
    public void run() {
        try {
            while (true){
                byte[] buffer = new byte[1024];
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String message = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                String[] xy = message.split(" ");
                int x = Integer.parseInt(xy[0]);
                int y = Integer.parseInt(xy[1]);

                Point point = new Point(x, y);

                SwingUtilities.invokeLater(() -> {
                    paper.addRemotePoint(point);
                });
            }
        } catch (IOException e) {
            System.out.println("Exception generated: " + e.toString());
        }
    }
}