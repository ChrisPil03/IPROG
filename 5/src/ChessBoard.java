public class ChessBoard {

    public static final int INVALID   = 0;
    public static final int VALID     = 1;
    public static final int CHECK     = 2;
    public static final int CHECKMATE = 3;
 
    public static final int EMPTY        = 0;
    public static final int WHITE_KING   = 1;
    public static final int WHITE_QUEEN  = 2;
    public static final int WHITE_ROOK   = 3;
    public static final int WHITE_BISHOP = 4;
    public static final int WHITE_KNIGHT = 5;
    public static final int WHITE_PAWN   = 6;

    public static final int BLACK_KING   = 7;
    public static final int BLACK_QUEEN  = 8;
    public static final int BLACK_ROOK   = 9;
    public static final int BLACK_BISHOP = 10;
    public static final int BLACK_KNIGHT = 11;
    public static final int BLACK_PAWN   = 12;
 
    private int[][] grid = new int[8][8];

    public ChessBoard() {
        setupStartPosition();
    }

    private void setupStartPosition() {
        // White back rank (row 0)
        grid[0][0] = WHITE_ROOK;   grid[0][1] = WHITE_KNIGHT; grid[0][2] = WHITE_BISHOP;
        grid[0][3] = WHITE_QUEEN;  grid[0][4] = WHITE_KING;   grid[0][5] = WHITE_BISHOP;
        grid[0][6] = WHITE_KNIGHT; grid[0][7] = WHITE_ROOK;
        // White pawns (row 1)
        for (int col = 0; col < 8; col++) grid[1][col] = WHITE_PAWN;
 
        // Black back rank (row 7)
        grid[7][0] = BLACK_ROOK;   grid[7][1] = BLACK_KNIGHT; grid[7][2] = BLACK_BISHOP;
        grid[7][3] = BLACK_QUEEN;  grid[7][4] = BLACK_KING;   grid[7][5] = BLACK_BISHOP;
        grid[7][6] = BLACK_KNIGHT; grid[7][7] = BLACK_ROOK;
        // Black pawns (row 6)
        for (int col = 0; col < 8; col++) grid[6][col] = BLACK_PAWN;
 
        // Rows 2-5 are empty (already 0 from array initialization)
    }

    public int applyMove(int fromRow, int fromCol, int toRow, int toCol, boolean isWhite) {
        int piece = grid[fromRow][fromCol];
 
        // Must move own piece
        if (piece == EMPTY) return INVALID;
        if (isWhite && piece > WHITE_PAWN) return INVALID;  // black piece
        if (!isWhite && piece < BLACK_KING) return INVALID; // white piece
 
        // Cannot capture own piece
        int target = grid[toRow][toCol];
        if (isWhite  && target != EMPTY && target <= WHITE_PAWN) return INVALID;
        if (!isWhite && target != EMPTY && target >= BLACK_KING)  return INVALID;
 
        // Check piece-specific movement rules
        // TODO: Replace this with full move validation from your tutorial
        if (!isValidMove(piece, fromRow, fromCol, toRow, toCol)) return INVALID;
 
        // Apply the move
        grid[toRow][toCol]   = piece;
        grid[fromRow][fromCol] = EMPTY;
 
        // TODO: Check if own king is now in check (illegal move) - undo if so
        // TODO: Check if opponent king is in check/checkmate after move
 
        return VALID;
    }

    private boolean isValidMove(int piece, int fromRow, int fromCol, int toRow, int toCol) {
        int rowDiff = Math.abs(toRow - fromRow);
        int colDiff = Math.abs(toCol - fromCol);
 
        switch (piece) {
            case WHITE_KING:
            case BLACK_KING:
                // One step in any direction
                return rowDiff <= 1 && colDiff <= 1 && (rowDiff + colDiff > 0);
 
            case WHITE_QUEEN:
            case BLACK_QUEEN:
                // Straight or diagonal, any distance
                return (fromRow == toRow || fromCol == toCol || rowDiff == colDiff)
                       && isPathClear(fromRow, fromCol, toRow, toCol);
 
            case WHITE_ROOK:
            case BLACK_ROOK:
                // Straight line only
                return (fromRow == toRow || fromCol == toCol)
                       && isPathClear(fromRow, fromCol, toRow, toCol);
 
            case WHITE_BISHOP:
            case BLACK_BISHOP:
                // Diagonal only
                return rowDiff == colDiff
                       && isPathClear(fromRow, fromCol, toRow, toCol);
 
            case WHITE_KNIGHT:
            case BLACK_KNIGHT:
                // L-shape, jumps over pieces
                return (rowDiff == 2 && colDiff == 1) || (rowDiff == 1 && colDiff == 2);
 
            case WHITE_PAWN:
                // Moves up (increasing row), can move 2 from start row
                return isValidPawnMove(fromRow, fromCol, toRow, toCol, true);
 
            case BLACK_PAWN:
                // Moves down (decreasing row), can move 2 from start row
                return isValidPawnMove(fromRow, fromCol, toRow, toCol, false);
 
            default:
                return false;
        }
    }

    private boolean isValidPawnMove(int fromRow, int fromCol, int toRow, int toCol, boolean isWhite) {
        int direction = isWhite ? 1 : -1;   // white moves up (+1), black moves down (-1)
        int startRow  = isWhite ? 1 : 6;    // starting row for double move
 
        int rowDiff = toRow - fromRow;
        int colDiff = Math.abs(toCol - fromCol);
 
        if (colDiff == 0) {
            // Straight forward - target must be empty
            if (grid[toRow][toCol] != EMPTY) return false;
            if (rowDiff == direction) return true;
            if (rowDiff == 2 * direction && fromRow == startRow && grid[fromRow + direction][fromCol] == EMPTY)
                return true;
        } else if (colDiff == 1 && rowDiff == direction) {
            // Diagonal capture - target must have enemy piece
            int target = grid[toRow][toCol];
            if (isWhite  && target >= BLACK_KING) return true;
            if (!isWhite && target != EMPTY && target <= WHITE_PAWN) return true;
        }
        return false;
    }

    private boolean isPathClear(int fromRow, int fromCol, int toRow, int toCol) {
        int rowStep = Integer.signum(toRow - fromRow); // -1, 0 or 1
        int colStep = Integer.signum(toCol - fromCol);
 
        int row = fromRow + rowStep;
        int col = fromCol + colStep;
 
        while (row != toRow || col != toCol) {
            if (grid[row][col] != EMPTY) return false;
            row += rowStep;
            col += colStep;
        }
        return true;
    }

    public int[][] getGrid() {
        // Return a copy so outside classes can't modify the board directly
        int[][] copy = new int[8][8];
        for (int r = 0; r < 8; r++)
            copy[r] = grid[r].clone();
        return copy;
    }
}
