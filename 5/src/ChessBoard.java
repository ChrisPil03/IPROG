/**
 * Representerar schackbrädets tillstånd och innehåller spellogik.
 * 
 * Brädet lagras som ett 8x8 int-fält där varje värde representerar en pjäs eller ett tomt fält.
 * 
 * Klassen används på serversidan för auktoritativ regelvalidering och på
 * klientsidan som en lokal kopia för att beräkna legala drag för UI-markeringar.
 * 
 * @author Chris Pilegård
 */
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

    /**
     * Skapar ett nytt schackbräde med startuppställning.
     */
    public ChessBoard() {
        setupStartPosition();
    }

    /**
     * Placerar pjäserna i schackets standarduppställning.
     */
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

    /**
     * Försöker utföra ett drag på brädet.
     * Validerar pjästyp, ägarskap, rörelsereglar och att egna kungen inte
     * hamnar i schack. Uppdaterar brädet permanent om draget är giltigt.
     * @param fromRow Startrad (0-7).
     * @param fromCol Startkolumn (0-7).
     * @param toRow Målrad (0-7).
     * @param toCol Målkolumn (0-7).
     * @param isWhite True om vita gör draget.
     * @return VALID, CHECK, CHECKMATE eller INVALID.
     */
    public Protocol applyMove(Move move) {
        int piece  = grid[move.getFromRow()][move.getFromColumn()];
        int target = grid[move.getToRow()][move.getToColumn()];
        boolean isWhite = move.movedByWhite();
 
        if (piece == EMPTY) return Protocol.INVALID;
        if (isWhite && piece > WHITE_PAWN)  return Protocol.INVALID;
        if (!isWhite && piece < BLACK_KING)  return Protocol.INVALID;
 
        if (isWhite && target != EMPTY && target <= WHITE_PAWN) return Protocol.INVALID;
        if (!isWhite && target != EMPTY && target >= BLACK_KING)  return Protocol.INVALID;
 
        if (!isValidMove(piece, move.getFromRow(), move.getFromColumn(), move.getToRow(), move.getToColumn())){
            return Protocol.INVALID;
        }
 
        // Applicera draget tillfälligt
        grid[move.getToRow()][move.getToColumn()] = piece;
        grid[move.getFromRow()][move.getFromColumn()] = EMPTY;
 
        // Om egna kungen nu är i schack, ångra och avvisa
        if (isKingInCheck(isWhite)) {
            grid[move.getFromRow()][move.getFromColumn()] = piece;
            grid[move.getToRow()][move.getToColumn()]= target;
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

    /**
     * Kontrollerar om ett drag är giltigt för given pjästyp.
     * Tar inte hänsyn till schack, det hanteras av applyMove.
     * @param piece Pjästypen.
     * @param fromRow Startrad.
     * @param fromCol Startkolumn.
     * @param toRow Målrad.
     * @param toCol Målkolumn.
     * @return True om rörelsen följer pjästypens regler.
     */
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

    /**
     * Kontrollerar om ett bondedrag är giltigt.
     * Hanterar enkelsteg, dubbelsteg från startrad och diagonalt slag.
     * @param fromRow Startrad.
     * @param fromCol Startkolumn.
     * @param toRow Målrad
     * @param toCol Målkolumn.
     * @param isWhite True för vita bonden.
     * @return True om bondrörelsen är giltig.
     */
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

    /**
     * Kontrollerar om vägen är fri för en linjär rörelse (torn, löpare, dam).
     * Kontrollerar alla rutor mellan start och mål, exklusive ändpunkterna.
     * @param fromRow Startrad.
     * @param fromCol Startkolumn.
     * @param toRow Målrad.
     * @param toCol Målkolumn.
     * @return True om inga pjäser blockerar vägen.
     */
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

    /**
     * Kontrollerar om den angivne spelarens kung är i schack.
     * Söker igenom alla motståndarpjäser och testar om någon kan slå kungen.
     * @param isWhite True för att kontrollera vit kung, false för svart.
     * @return True om kungen är i schack.
     */
    private boolean isKingInCheck(boolean isWhite) {
        int kingCode = isWhite ? WHITE_KING : BLACK_KING;
        int kingRow = -1, kingCol = -1;
 
        for (int r = 0; r < 8; r++){
            for (int c = 0; c < 8; c++){
                if (grid[r][c] == kingCode) { kingRow = r; kingCol = c; }
            }
        }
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

    /**
     * Kontrollerar om den angivne spelaren inte har några lagliga drag.
     * Används för att avgöra schackmatt.
     * Testar varje möjlig rörelse genom att tillfälligt applicera och ångra.
     * @param isWhite True för att kontrollera vita, false för svarta.
     * @return True om spelaren saknar lagliga drag.
     */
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
                        if (isWhite && target != EMPTY && target <= WHITE_PAWN) continue;
                        if (!isWhite && target != EMPTY && target >= BLACK_KING) continue;
                        if (!isValidMove(piece, fromRow, fromCol, toRow, toCol)) continue;
                        if (isLegalMove(fromRow, fromCol, toRow, toCol, piece, isWhite)) return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Returnerar alla lagliga målrutor för pjäsen på given position.
     * Används av klienten för att rita gröna/röda markeringar på brädet.
     * Filtrerar bort drag som lämnar egna kungen i schack.
     * @param fromRow Startrad för pjäsen.
     * @param fromCol Startkolumn för pjäsen.
     * @param isWhite True om vita efterfrågar lagliga drag.
     * @return Ett 8x8 boolean-fält där true innebär ett lagligt mål.
     */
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

                if (isLegalMove(fromRow, fromCol, toRow, toCol, piece, isWhite)){
                    legal[toRow][toCol] = true;
                }
            }
        }
        return legal;
    }

    /**
     * Kontrollerar om ett specifikt drag är lagligt.
     * Applicerar draget tillfälligt och kontrollerar om egna kungen är i schack.
     * Ångrar draget innan metoden returnerar.
     *
     * @param fromRow Startrad.
     * @param fromCol Startkolumn.
     * @param toRow Målrad.
     * @param toCol Målkolumn.
     * @param piece Pjäsen som flyttas.
     * @param isWhite True om det är vitas drag.
     * @return True om draget är lagligt.
     */
    private boolean isLegalMove(int fromRow, int fromCol, int toRow, int toCol, int piece, boolean isWhite) {
        int target = grid[toRow][toCol];
        grid[toRow][toCol] = piece;
        grid[fromRow][fromCol] = EMPTY;
        boolean inCheck = isKingInCheck(isWhite);
        grid[fromRow][fromCol] = piece;
        grid[toRow][toCol] = target;
        return !inCheck;
    }

    /**
     * Kontrollerar om ett drag är en bondeförvandling.
     * Kallas innan applyMove för att avgöra om PROMOTE_REQUEST ska skickas.
     * @param fromRow Startrad.
     * @param fromCol Startkolumn.
     * @param toRow Målrad.
     * @param toCol Målkolumn.
     * @param isWhite True för vita bonden.
     * @return True om en bonde når sista raden med detta drag.
     */
    public boolean isPromotionMove(Move move) {
        int piece = grid[move.getFromRow()][move.getFromColumn()];
        if (move.movedByWhite()  && piece == WHITE_PAWN && move.getToRow() == 7) return true;
        if (!move.movedByWhite() && piece == BLACK_PAWN && move.getToRow() == 0) return true;
        return false;
    }

    /**
     * Tillämpar en bondeförvandling med vald pjästyp.
     * Kallas efter att spelaren svarat på PROMOTE_REQUEST.
     * Bonden ersätts med den valda pjäsen och resultatet utvärderas.
     *
     * @param fromRow Bondens startrad.
     * @param fromCol Bondens startkolumn.
     * @param toRow Målrad (sista raden).
     * @param toCol Målkolumn.
     * @param isWhite True om vita förvandlar.
     * @param pieceCode Teckenkod för vald pjäs: 'Q', 'R', 'B' eller 'N'.
     * @return VALID, CHECK, CHECKMATE eller INVALID.
     */
    public Protocol applyPromotion(Move move, char pieceCode) {
        int target = grid[move.getToRow()][move.getToColumn()];
 
        grid[move.getFromRow()][move.getFromColumn()] = EMPTY;
        grid[move.getToRow()][move.getToColumn()] = charToPiece(pieceCode, move.movedByWhite());
 
        if (isKingInCheck(move.movedByWhite())) {
            grid[move.getFromRow()][move.getFromColumn()] = move.movedByWhite() ? WHITE_PAWN : BLACK_PAWN;
            grid[move.getToRow()][move.getToColumn()] = target;
            return Protocol.INVALID;
        }
 
        boolean opponentInCheck = isKingInCheck(!move.movedByWhite());
        if (opponentInCheck) {
            if (hasNoLegalMoves(!move.movedByWhite())) return Protocol.CHECKMATE;
            return Protocol.CHECK;
        }
        if (hasNoLegalMoves(!move.movedByWhite())) return Protocol.CHECKMATE;
        return Protocol.VALID;
    }

    /**
     * Omvandlar en teckenkod till ett pjäskonstantvärde.
     * Används vid bondeförvandling. Okänd kod ger dam som standardval.
     *
     * @param code Teckenkod: 'Q', 'R', 'B' eller 'N'.
     * @param isWhite True för vita pjäser.
     * @return Pjäskonstanten för given färg och typ.
     */
    private int charToPiece(char code, boolean isWhite) {
        switch (Character.toUpperCase(code)) {
            case 'Q': return isWhite ? WHITE_QUEEN  : BLACK_QUEEN;
            case 'R': return isWhite ? WHITE_ROOK   : BLACK_ROOK;
            case 'B': return isWhite ? WHITE_BISHOP : BLACK_BISHOP;
            case 'N': return isWhite ? WHITE_KNIGHT : BLACK_KNIGHT;
            default:  return isWhite ? WHITE_QUEEN  : BLACK_QUEEN;
        }
    }

    /**
     * Retrunerar pjäskod för akngiven position på brädet.
     * @param row Rad
     * @param col Kolumn.
     * @return Pjäskod för angiven position.
     */
    public int getPieceAt(int row, int col) {
        return grid[row][col];
    }

    /**
     * Returnerar en kopia av brädets aktuella tillstånd.
     *
     * @return En kopia av grid-arrayen, 8x8 int.
     */
    public int[][] getGrid() {
        int[][] copy = new int[8][8];
        for (int row = 0; row < 8; row++){
            copy[row] = grid[row].clone();
        }
        return copy;
    }

    /**
     * Uppdaterar brädets tillstånd genom att kopiera ett inskickat int-fält.
     * 
     * @param newGrid Brädet som det aktuella brädet ska kopieras till.
     */
    public void setGrid(int[][] newGrid) {
        for (int r = 0; r < 8; r++){
            this.grid[r] = newGrid[r].clone();
        }
    }

    /**
     * Kodar brädets aktuella tillstånd.
     * Format 64 heltal spelarade med mellanslag, börjar med rad 0 kolumn 0.
     * @return
     */
    public String encode() {
        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < 8; row++){
            for (int column = 0; column < 8; column++){
                if (sb.length() > 0){
                    sb.append(" ");
                }
                sb.append(grid[row][column]);
            }
        }
        return sb.toString();
    }

    /**
     * Avkodar en sträng till ett 8x8 int-fält.
     * @param data Strängen att avkoda.
     * @return Ett 8x8 int-fält med brädets tillstånd eller null vid fel.
     */
    public static int[][] decode(String data){
        String[] numbers = data.split(" ");
        if (numbers.length != 64) return null;

        try {
            int[][] newGrid = new int[8][8];
            int i = 0;
            for (int row = 0; row < 8; row++){
                for (int column = 0; column < 8; column++){
                    newGrid[row][column] = Integer.parseInt(numbers[i++]);
                }
            }
            return newGrid;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}