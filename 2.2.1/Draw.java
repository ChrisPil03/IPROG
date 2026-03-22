import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;

/**
 * Huvudklass för whiteboard-applikation för uppgift 2.2.1
 * Skapar fönstret, sätter upp kontrollpanelen och initierar nätvekskopplingen.
 * 
 * @author Chris Pilegård
 */
public class Draw extends JFrame {
    private Paper paper;
    private UdpPeer peer;
    private int myPort;

    /**
     * STartunkt för programmet.
     * Kräver tre argument: lokal port, fjärr-host och fjärr-port.
     * 
     * @param args [myPort, remoteHost, remotePort]
     */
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
    
    /**
     * Konstruerar huvudfönstret och startar nätverkslogiken.
     * 
     * @param myPort
     * @param remoteHost
     * @param remotePort
     */
    public Draw(int myPort, String remoteHost, int remotePort){
        this.myPort = myPort;
        peer = new UdpPeer(myPort, remoteHost, remotePort);
        paper = new Paper(peer);
        peer.setPaper(paper);

        setupUI();
    }

    /**
     * Konfigurerar användargränssnittets layout och komponenter.
     */
    private void setupUI(){
        setLayout(new BorderLayout());
        getContentPane().add(paper, BorderLayout.CENTER);

        JPanel controls = new JPanel();

        // Knapp för färgval
        // Skapades med hjälp av Claude AI.
        JButton colorButton = new JButton("Choose color");
        colorButton.addActionListener(e -> {
            Color selected = JColorChooser.showDialog(this, "Select Brush Color", paper.getCurrentColor());
            if (selected != null && paper != null){
                paper.setCurrentColor(selected);
            }
        });

        // Slider för penselstorlek
        // Skapades med hjälp av Claude AI.
        JSlider sizeSlider = new JSlider(1, 20, 4);
        sizeSlider.setMajorTickSpacing(5);
        sizeSlider.setPaintTicks(true);
        sizeSlider.setPaintLabels(true);
        sizeSlider.addChangeListener(e -> {
            if (paper != null){
                paper.setBrushSize(sizeSlider.getValue());
            }
        });

        controls.add(colorButton);
        controls.add(new JLabel("Brush Size:"));
        controls.add(sizeSlider);
        getContentPane().add(controls, BorderLayout.NORTH);

        setTitle(getMyTitle());
        setSize(640, 480);
        setLocationRelativeTo(null);
        addWindowListener(new L1());
        setVisible(true);
    }

    private String getMyTitle(){
        return "UDP Whiteboard - Port: " + myPort;
    }

    /**
     * Avslutar programmet på ett säkert sätt genom att stänga nätverksresurser.
     * 
     * @param status Exit-statuskod
     */
    public void shutdown(int status){
        if (peer != null){
            peer.shutdown();
        }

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
    }
}