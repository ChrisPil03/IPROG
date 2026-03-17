public class ChessBoard {
    
    public static final int EMPTY = 0;

    public static final int WHITE_KING = 1;
    public static final int WHITE_QUEEN = 2;
    public static final int WHITE_ROOK = 3;
    public static final int WHITE_BISHOP = 4;
    public static final int WHITE_KNIGHT = 5;
    public static final int WHITE_PAWN = 6;

    public static final int BLACK_KING = 7;
    public static final int BLACK_QUEEN = 8;
    public static final int BLACK_ROOK = 9;
    public static final int BLACK_BISHOP = 10;
    public static final int BLACK_KNIGHT = 11;
    public static final int BLACK_PAWN = 12;
 
    private int[][] grid = new int[8][8];

    public ChessBoard() {
        setupStartPosition();
    }

    public ChessBoard(int[][] existingGrid) {
        for (int r = 0; r < 8; r++) {
            this.grid[r] = existingGrid[r].clone();
        }
    }

    private void setupStartPosition() {
        grid[0][0] = WHITE_ROOK;   grid[0][1] = WHITE_KNIGHT; grid[0][2] = WHITE_BISHOP;
        grid[0][3] = WHITE_QUEEN;  grid[0][4] = WHITE_KING;   grid[0][5] = WHITE_BISHOP;
        grid[0][6] = WHITE_KNIGHT; grid[0][7] = WHITE_ROOK;
        for (int col = 0; col < 8; col++) grid[1][col] = WHITE_PAWN;
 
        grid[7][0] = BLACK_ROOK;   grid[7][1] = BLACK_KNIGHT; grid[7][2] = BLACK_BISHOP;
        grid[7][3] = BLACK_QUEEN;  grid[7][4] = BLACK_KING;   grid[7][5] = BLACK_BISHOP;
        grid[7][6] = BLACK_KNIGHT; grid[7][7] = BLACK_ROOK;
        for (int col = 0; col < 8; col++) grid[6][col] = BLACK_PAWN;
    }

    public Protocol applyMove(int fromRow, int fromCol, int toRow, int toCol, boolean isWhite) {
        int piece  = grid[fromRow][fromCol];
        int target = grid[toRow][toCol];
 
        if (piece == EMPTY) return Protocol.INVALID;
        if (isWhite  && piece > WHITE_PAWN)  return Protocol.INVALID;
        if (!isWhite && piece < BLACK_KING)  return Protocol.INVALID;
 
        if (isWhite  && target != EMPTY && target <= WHITE_PAWN) return Protocol.INVALID;
        if (!isWhite && target != EMPTY && target >= BLACK_KING)  return Protocol.INVALID;
 
        if (!isValidMove(piece, fromRow, fromCol, toRow, toCol)) return Protocol.INVALID;
 
        // Apply the move temporarily
        grid[toRow][toCol]     = piece;
        grid[fromRow][fromCol] = EMPTY;
 
        // If own king is now in check, undo and reject
        if (isKingInCheck(isWhite)) {
            grid[fromRow][fromCol] = piece;
            grid[toRow][toCol]     = target;
            return Protocol.INVALID;
        }
 
        // Check if opponent is now in check or checkmate
        boolean opponentInCheck = isKingInCheck(!isWhite);
 
        if (opponentInCheck) {
            if (hasNoLegalMoves(!isWhite)) return Protocol.CHECKMATE;
            return Protocol.CHECK;
        }
 
        if (hasNoLegalMoves(!isWhite)) return Protocol.CHECKMATE;
 
        return Protocol.VALID;
    }

    private boolean isValidMove(int piece, int fromRow, int fromCol, int toRow, int toCol) {
        int rowDiff = Math.abs(toRow - fromRow);
        int colDiff = Math.abs(toCol - fromCol);
 
        switch (piece) {
            case WHITE_KING:
            case BLACK_KING:
                return rowDiff <= 1 && colDiff <= 1 && (rowDiff + colDiff > 0);
            case WHITE_QUEEN:
            case BLACK_QUEEN:
                return (fromRow == toRow || fromCol == toCol || rowDiff == colDiff) && isPathClear(fromRow, fromCol, toRow, toCol);
            case WHITE_ROOK:
            case BLACK_ROOK:
                return (fromRow == toRow || fromCol == toCol) && isPathClear(fromRow, fromCol, toRow, toCol);
            case WHITE_BISHOP:
            case BLACK_BISHOP:
                return rowDiff == colDiff && isPathClear(fromRow, fromCol, toRow, toCol);
            case WHITE_KNIGHT:
            case BLACK_KNIGHT:
                return (rowDiff == 2 && colDiff == 1) || (rowDiff == 1 && colDiff == 2);
            case WHITE_PAWN:
                return isValidPawnMove(fromRow, fromCol, toRow, toCol, true);
            case BLACK_PAWN:
                return isValidPawnMove(fromRow, fromCol, toRow, toCol, false);
            default:
                return false;
        }
    }

    private boolean isValidPawnMove(int fromRow, int fromCol, int toRow, int toCol, boolean isWhite) {
        int direction = isWhite ? 1 : -1;
        int startRow  = isWhite ? 1 : 6;
        int rowDiff   = toRow - fromRow;
        int colDiff   = Math.abs(toCol - fromCol);
 
        if (colDiff == 0) {
            if (grid[toRow][toCol] != EMPTY) return false;
            if (rowDiff == direction) return true;
            if (rowDiff == 2 * direction && fromRow == startRow && grid[fromRow + direction][fromCol] == EMPTY) return true;
        } else if (colDiff == 1 && rowDiff == direction) {
            int target = grid[toRow][toCol];
            if (isWhite  && target >= BLACK_KING) return true;
            if (!isWhite && target != EMPTY && target <= WHITE_PAWN) return true;
        }
        return false;
    }

    private boolean isPathClear(int fromRow, int fromCol, int toRow, int toCol) {
        int rowStep = Integer.signum(toRow - fromRow);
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

    private boolean isKingInCheck(boolean isWhite) {
        int kingCode = isWhite ? WHITE_KING : BLACK_KING;
        int kingRow = -1, kingCol = -1;
 
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++)
                if (grid[r][c] == kingCode) { kingRow = r; kingCol = c; }
 
        if (kingRow == -1) return false;
 
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                int piece = grid[r][c];
                if (piece == EMPTY) continue;
                boolean pieceIsWhite = piece <= WHITE_PAWN;
                if (pieceIsWhite == isWhite) continue;
                if (isValidMove(piece, r, c, kingRow, kingCol)) return true;
            }
        }
        return false;
    }

    private boolean hasNoLegalMoves(boolean isWhite) {
        for (int fromRow = 0; fromRow < 8; fromRow++) {
            for (int fromCol = 0; fromCol < 8; fromCol++) {
                int piece = grid[fromRow][fromCol];
                if (piece == EMPTY) continue;
                boolean pieceIsWhite = piece <= WHITE_PAWN;
                if (pieceIsWhite != isWhite) continue;
 
                for (int toRow = 0; toRow < 8; toRow++) {
                    for (int toCol = 0; toCol < 8; toCol++) {
                        if (fromRow == toRow && fromCol == toCol) continue;
 
                        int target = grid[toRow][toCol];
                        if (isWhite  && target != EMPTY && target <= WHITE_PAWN) continue;
                        if (!isWhite && target != EMPTY && target >= BLACK_KING) continue;
                        if (!isValidMove(piece, fromRow, fromCol, toRow, toCol)) continue;
 
                        // Try the move
                        grid[toRow][toCol] = piece;
                        grid[fromRow][fromCol] = EMPTY;
                        boolean stillInCheck = isKingInCheck(isWhite);
                        grid[fromRow][fromCol] = piece;
                        grid[toRow][toCol] = target;
 
                        if (!stillInCheck) return false;
                    }
                }
            }
        }
        return true;
    }

    public boolean[][] getLegalMoves(int fromRow, int fromCol, boolean isWhite) {
        boolean[][] legal = new boolean[8][8];
        int piece = grid[fromRow][fromCol];
 
        if (piece == EMPTY) return legal;
        boolean pieceIsWhite = piece <= WHITE_PAWN;
        if (pieceIsWhite != isWhite) return legal;
 
        for (int toRow = 0; toRow < 8; toRow++) {
            for (int toCol = 0; toCol < 8; toCol++) {
                if (fromRow == toRow && fromCol == toCol) continue;
 
                int target = grid[toRow][toCol];
                if (isWhite  && target != EMPTY && target <= WHITE_PAWN) continue;
                if (!isWhite && target != EMPTY && target >= BLACK_KING)  continue;
                if (!isValidMove(piece, fromRow, fromCol, toRow, toCol)) continue;
 
                // Try the move to check it doesn't leave own king in check
                grid[toRow][toCol]     = piece;
                grid[fromRow][fromCol] = EMPTY;
                boolean inCheck = isKingInCheck(isWhite);
                grid[fromRow][fromCol] = piece;
                grid[toRow][toCol]     = target;
 
                if (!inCheck) legal[toRow][toCol] = true;
            }
        }
        return legal;
    }

    public boolean isPromotionMove(int fromRow, int fromCol, int toRow, int toCol, boolean isWhite) {
        int piece = grid[fromRow][fromCol];
        if (isWhite  && piece == WHITE_PAWN && toRow == 7) return true;
        if (!isWhite && piece == BLACK_PAWN && toRow == 0) return true;
        return false;
    }

    public Protocol applyPromotion(int fromRow, int fromCol, int toRow, int toCol, boolean isWhite, char pieceCode) {
        int target = grid[toRow][toCol];
 
        // Move pawn and replace with chosen piece
        grid[fromRow][fromCol] = EMPTY;
        grid[toRow][toCol]     = charToPiece(pieceCode, isWhite);
 
        // Check if own king is now in check - undo if so
        if (isKingInCheck(isWhite)) {
            grid[fromRow][fromCol] = isWhite ? WHITE_PAWN : BLACK_PAWN;
            grid[toRow][toCol]     = target;
            return Protocol.INVALID;
        }
 
        boolean opponentInCheck = isKingInCheck(!isWhite);
        if (opponentInCheck) {
            if (hasNoLegalMoves(!isWhite)) return Protocol.CHECKMATE;
            return Protocol.CHECK;
        }
        if (hasNoLegalMoves(!isWhite)) return Protocol.CHECKMATE;
        return Protocol.VALID;
    }

    private int charToPiece(char code, boolean isWhite) {
        switch (Character.toUpperCase(code)) {
            case 'Q': return isWhite ? WHITE_QUEEN  : BLACK_QUEEN;
            case 'R': return isWhite ? WHITE_ROOK   : BLACK_ROOK;
            case 'B': return isWhite ? WHITE_BISHOP : BLACK_BISHOP;
            case 'N': return isWhite ? WHITE_KNIGHT : BLACK_KNIGHT;
            default:  return isWhite ? WHITE_QUEEN  : BLACK_QUEEN;
        }
    }

    public int[][] getGrid() {
        int[][] copy = new int[8][8];
        for (int row = 0; row < 8; row++){
            copy[row] = grid[row].clone();
        }
        return copy;
    }
}