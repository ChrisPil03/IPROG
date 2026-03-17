public class Move {

    private final int fromRow;
    private final int fromColumn;
    private final int toRow;
    private final int toColumn;

    private final boolean isWhite;

    public Move(int fromRow, int fromColumn, int toRow, int toColumn, boolean isWhite){
        this.fromRow = fromRow;
        this.fromColumn = fromColumn;
        this.toRow = toRow;
        this.toColumn = toColumn;
        this.isWhite = isWhite;
    }

    public String encode(){
        return Protocol.MOVE.name() + " " + fromRow + " " + fromColumn + " " + toRow + " " + toColumn;
    }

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

    public String toAlgebraic(){
        return toSquare(fromRow, fromColumn) + "-" + toSquare(toRow, toColumn);
    }

    public static String toSquare(int row, int column){
        return (char)('a' + column) + (row + 1) + "";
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

    public boolean isWhite(){
        return isWhite;
    }
}
