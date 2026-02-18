import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.HashSet;
import javax.swing.JPanel;

public class Paper extends JPanel{
    private HashSet<BrushStroke> brushStrokePoints = new HashSet<>();
    private UdpPeer peer;

    private Color currentColor = Color.BLACK;
    private int brushSize = 4;

    public Paper(UdpPeer peer){
        this.peer = peer;

        setBackground(Color.white);
        addMouseListener(new L1());
        addMouseMotionListener(new L2());
    }

    protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);

        for (BrushStroke bsp : brushStrokePoints){
            graphics.setColor(bsp.getColor());
            graphics.fillOval(bsp.getX(), bsp.getY(), bsp.getSize(), bsp.getSize());
        }
    }

    private void addLocalPoint(Point p) {
        BrushStroke bs = new BrushStroke(p.x, p.y, brushSize, currentColor);
        brushStrokePoints.add(bs);
        repaint();
        peer.send(bs);
    }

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

    class L1 extends MouseAdapter{
        public void mousePressed(MouseEvent me){
            addLocalPoint(me.getPoint());
        }
    }

    class L2 extends MouseMotionAdapter{
        public void mouseDragged(MouseEvent me){
            addLocalPoint(me.getPoint());
        }
    }
}