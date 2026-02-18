import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.HashSet;
import javax.swing.JPanel;

public class Paper extends JPanel{
    private HashSet<Point> points = new HashSet<>();
    private Draw draw;

    public Paper(Draw draw){
        this.draw = draw;

        setBackground(Color.white);
        addMouseListener(new L1());
        addMouseMotionListener(new L2());
    }

    public void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        graphics.setColor(Color.black);

        for (Point point : points){
            graphics.fillOval(point.x, point.y, 2, 2);
        }
    }

    private void addLocalPoint(Point p) {
        points.add(p);
        repaint();
        draw.sendPoint(p);
    }

    public void addRemotePoint(Point p) {
        points.add(p);
        repaint();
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