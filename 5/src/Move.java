/**
 * Representerar ett schackdrag med start- och målposition.
 * Baserad på samma logik som BrushStorke i uppgift 2.2.1.
 * 
 * @author Chris Pilegård.
 */
public class Move {

    private final int fromRow;
    private final int fromColumn;
    private final int toRow;
    private final int toColumn;

    private final boolean isWhite;

    /**
     * Skapar ett nytt drag.
     * @param fromRow Startrad (0-7).
     * @param fromColumn Startkolumn (0-7).
     * @param toRow Målrad (0-7).
     * @param toColumn MålKolumn (0-7).
     * @param isWhite True om vit gjorde draget.
     */
    public Move(int fromRow, int fromColumn, int toRow, int toColumn, boolean isWhite){
        this.fromRow = fromRow;
        this.fromColumn = fromColumn;
        this.toRow = toRow;
        this.toColumn = toColumn;
        this.isWhite = isWhite;
    }

    /**
     * Kodar draget till en sträng.
     * Format: "MOVE fromRow fromColumn toRow toColumn"
     * @return Kodad sträng.
     */
    public String encode(){
        return Protocol.MOVE.name() + " " + fromRow + " " + fromColumn + " " + toRow + " " + toColumn;
    }

    /**
     * Avkodar en sträng till ett Move-objekt.
     * @param message Meddelandesträngen att avkoda, t.ex. "MOVE 1 4 3 4".
     * @param isWhite True om vit gjorde draget.
     * @return Ett Move-objekt eller null vid ogiltigt format.
     */
    public static Move decode(String message, boolean isWhite){
        String[] parts = message.split(" ");
        if (parts.length < 5) return null;

        try {
            return new Move(
                Integer.parseInt(parts[1]),
                Integer.parseInt(parts[2]),
                Integer.parseInt(parts[3]),
                Integer.parseInt(parts[4]),
                isWhite);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Omvandlar draget till algebraisk notation för draghistoriken.
     * Exempel: fromRow=1, fromColumn=4 och toRow=3, toColumn=4 ger "e2-e4".
     * Tog hjälp av Claude AI för att skapa och förstå denna metod.
     * @return Strängen i format "e2-e4".
     */
    public String toAlgebraic(){
        return toSquare(fromRow, fromColumn) + "-" + toSquare(toRow, toColumn);
    }

    /**
     * Omvandlar ett rad/kolumn-index till algebraisk notation för en ruta.
     * Exempel: rad=0, kolumn=4 ger "e1".
     * Tog hjälp av Claude AI för att skapa och förstå denna metod.
     * @param row Rad (0-7).
     * @param column Kolumn (0-7).
     * @return Rutans algebraiska beteckning, t.ex. "e4".
     */
    public static String toSquare(int row, int column){
        return "" + (char)('a' + column) + (row + 1);
    }

    public int getFromRow(){
        return fromRow;
    }

    public int getFromColumn(){
        return fromColumn;
    }

    public int getToRow(){
        return toRow;
    }

    public int getToColumn(){
        return toColumn;
    }

    public boolean movedByWhite(){
        return isWhite;
    }
}
