import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import javax.swing.SwingUtilities;

/**
 * Hanterar nätverkskommunikation via UPD.
 * Körs i en egen tråd för att kontinuerligt lyssna efter inkommande ritdata
 * utan att låsa användargränssnittet.
 * 
 * @author Chris Pilegård
 */
public class UdpPeer implements Runnable {
    private volatile boolean running = true;
    private DatagramSocket socket;
    private InetAddress remoteHost;
    private int remotePort;
    private Paper paper;
    private Thread receiver;

    /**
     * Initierar UDP-kommunikation och startar lyssnartråden.
     * 
     * @param myPort Den lokala porten att lyssna på.
     * @param remoteHost IP-adress eller hostname till mottagaren.
     * @param remotePort Mottagarens port.
     */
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

    /**
     * Lyssnarloopen som väntar på inkommande UDP-paket.
     * När ett paket tas emot avkodas det och ritas ut på Paper-komponenten.
     */
    @Override
    public void run() {
        try {
            while (running){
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
            // Exception kastas när programmet stängs ner
            if (running) System.out.println("Exception generated: " + e.toString());
        } finally{
            if (socket != null && !socket.isClosed()){
                socket.close();
            }
        }
    }

    /**
     * Skickar ett penseldrag till den definierade mottagaren.
     * 
     * @param stroke Det penseldrag som ska skickas.
     */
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

    /**
     * Stänger ner socketen och stoppar lyssnartråden.
     */
    public void shutdown(){
        running = false;

        if (socket != null && !socket.isClosed()){
            socket.close();
        }
    }
}