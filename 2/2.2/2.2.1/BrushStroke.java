import java.awt.Color;

public class BrushStroke {
    private int x;
    private int y;
    private int size;
    private Color color;

    public BrushStroke(int x, int y, int size, Color color){
        this.x = x;
        this.y = y;
        this.color = color;
        this.size = size;
    }

    public int getX(){
        return x;
    }

    public int getY(){
        return y;
    }

    public int getSize(){
        return size;
    }

    public Color getColor(){
        return color;
    }

    public String encode(){
        return x + " " + y + " " + size + " " + color.getRGB();
    }

    public static BrushStroke decode(String strokeInfo){
        String[] parts = strokeInfo.split(" ");

        int x = Integer.parseInt(parts[0]);
        int y = Integer.parseInt(parts[1]);
        int size = Integer.parseInt(parts[2]);
        int rgb = Integer.parseInt(parts[3]);

        Color color = new Color(rgb);

        return new BrushStroke(x, y, size, color);
    }
}