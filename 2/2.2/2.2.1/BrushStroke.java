import java.awt.Color;

/**
 * Representerar ett penseldrag, detta fall en punkt på ritytan.
 * Klassen innehåller information om position, storlek och färg,
 * samt metoder för att serialisera da för nätverksöverföring.
 * 
 * @author Chris Pilegård
 */
public class BrushStroke {
    private int x;
    private int y;
    private int size;
    private Color color;

    /**
     * Skapar ett nytt penseldrag.
     * 
     * @param x X-koordinat för punkt.
     * @param y Y-koordinat för punkt.
     * @param size Storleken på penseln (punkten).
     * @param color Färgen på penseln (punkten).
     */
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

    /**
     * Kodar penseldraget till en sträng för att kunna skicka via UDP.
     * Formatet är: "x y storlek RGB-värde".
     * 
     * @return En strängrepresentation av penseldraget.
     */
    public String encode(){
        return x + " " + y + " " + size + " " + color.getRGB();
    }

    /**
     * Dekodar en sträng tillbaka till ett BrushStroke-objekt.
     * 
     * @param strokeInfo Strängen som ska avkodas.
     * @return Ett nytt BrushStroke-objekt.
     * @throws IllegalArgumentException om strängen inte innehåller korrekt antal delar.
     */
    public static BrushStroke decode(String strokeInfo){
        String[] parts = strokeInfo.split(" ");

        if (parts.length != 4){
            throw new IllegalArgumentException("Invalid stoke format: " + strokeInfo);
        }

        int x = Integer.parseInt(parts[0]);
        int y = Integer.parseInt(parts[1]);
        int size = Integer.parseInt(parts[2]);
        int rgb = Integer.parseInt(parts[3]);

        Color color = new Color(rgb);

        return new BrushStroke(x, y, size, color);
    }
}