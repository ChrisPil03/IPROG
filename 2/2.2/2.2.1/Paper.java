import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import javax.swing.JPanel;

/**
 * En JPanel som fungerar som rityta.
 * Hanterar användarens musinteraktioner och ritar ut både lokala och fjärrstyrda penseldrag.
 * 
 * @author Chris Pilegård
 */
public class Paper extends JPanel{
    private ArrayList<BrushStroke> brushStrokePoints = new ArrayList<>();
    private UdpPeer peer;

    private Color currentColor = Color.BLACK;
    private int brushSize = 4;

    /**
     * Skapar en ny rityta.
     * 
     * @param peer Den UDP-peer som används för att skicka ritdata till andra.
     */
    public Paper(UdpPeer peer){
        this.peer = peer;

        setBackground(Color.white);
        addMouseListener(new L1());
        addMouseMotionListener(new L2());
    }

    /**
     * Renderar alla lagrade penseldrag till panelen.
     */
    protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);

        for (BrushStroke bsp : brushStrokePoints){
            graphics.setColor(bsp.getColor());
            graphics.fillOval(bsp.getX(), bsp.getY(), bsp.getSize(), bsp.getSize());
        }
    }

    /**
     * Lägger till en punkt ritad av denlokala användaren,
     * sparar den lokalt och skickar den via nätet.
     * 
     * @param p Koordinaten där musen befinner sig i.
     */
    private void addLocalPoint(Point p) {
        BrushStroke bs = new BrushStroke(p.x, p.y, brushSize, currentColor);
        brushStrokePoints.add(bs);
        repaint();
        peer.send(bs);
    }

    /**
     * Lägger till en punkt som tagits emot från en annan användare.
     * 
     * @param bs Penseldraget som tagits emot.
     */
    public void addRemotePoint(BrushStroke bs) {
        brushStrokePoints.add(bs);
        repaint();
    }

    public void setCurrentColor(Color color){
        currentColor = color;
    }

    public Color getCurrentColor(){
        return currentColor;
    }

    public void setBrushSize(int size){
        brushSize = size;
    }

    public int getBrushSize(){
        return brushSize;
    }

    /**
     * Lyssnare för musklick.
     */
    class L1 extends MouseAdapter{
        public void mousePressed(MouseEvent me){
            addLocalPoint(me.getPoint());
        }
    }

    /**
     * Lyssnare för när musen dras.
     */
    class L2 extends MouseMotionAdapter{
        public void mouseDragged(MouseEvent me){
            addLocalPoint(me.getPoint());
        }
    }
}