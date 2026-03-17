public class GameSession {

    private final ChessClientHandler white;
    private final ChessClientHandler black;
    private final ChessBoard board;
    private boolean whiteTurn = true;

    private int readyCount = 0;

    private int pendingFromRow = -1, pendingFromCol = -1;
    private int pendingToRow   = -1, pendingToCol   = -1;
    private boolean pendingIsWhite = false;
    private ChessClientHandler pendingSender = null;

    public GameSession(ChessClientHandler white, ChessClientHandler black) {
        this.white = white;
        this.black = black;
        this.board = new ChessBoard();
    }

    public void start(){
        broadcastBoard();
        broadcast(Protocol.TURN + " " + Protocol.WHITE);
    }

    public synchronized void handleMessage(ChessClientHandler sender, String message) {
        String[] parts = message.split(" ", 2);
        String data = parts.length > 1 ? parts[1] : "";

        try {
            Protocol type = Protocol.valueOf(parts[0]);

            switch (type) {
                case READY:
                    readyCount++;
                    if (readyCount == 2){
                        start();
                    }
                    break;

                case MOVE:
                    handleMove(sender, message);
                    break;
                
                case CHAT:
                    broadcast(Protocol.CHAT + " " + sender.getPlayerName() + ": " + data);
                    break;

                case PROMOTE_RESPONSE:
                    handlePromotion(sender, data);
                    break;

                case RESIGN:
                    handleResign(sender);
                    break;
            
                default:
                    break;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Unkown message from client: " + message + " - Exception: " + e.toString());
        }
    }

    private void handleMove(ChessClientHandler sender, String message) {
        boolean senderIsWhite = (sender == white);
 
        if (senderIsWhite != whiteTurn) {
            return;
        }
 
        // Parse "MOVE fromRow fromCol toRow toCol"
        String[] parts = message.split(" ");
        if (parts.length < 5) {
            sender.sendMessage(Protocol.INVALID.name());
            return;
        }
 
        int fromRow, fromCol, toRow, toCol;
        try {
            fromRow = Integer.parseInt(parts[1]);
            fromCol = Integer.parseInt(parts[2]);
            toRow   = Integer.parseInt(parts[3]);
            toCol   = Integer.parseInt(parts[4]);
        } catch (NumberFormatException e) {
            sender.sendMessage(Protocol.INVALID.name());
            return;
        }

        if (board.isPromotionMove(fromRow, fromCol, toRow, toCol, senderIsWhite)) {
            pendingFromRow = fromRow; 
            pendingFromCol = fromCol;
            pendingToRow = toRow;
            pendingToCol = toCol;
            pendingIsWhite = senderIsWhite;
            pendingSender = sender;
            sender.sendMessage(Protocol.PROMOTE_REQUEST.name() + " " + toAlgebraic(toRow, toCol));
            return;
        }
 
        Protocol result = board.applyMove(fromRow, fromCol, toRow, toCol, senderIsWhite);
 
        switch (result) {
            case INVALID:
                sender.sendMessage(Protocol.INVALID.name());
                break;

            case VALID:
                whiteTurn = !whiteTurn;
                broadcastBoard();
                broadcastMoveMade(fromRow, fromCol, toRow, toCol, senderIsWhite);
                broadcast(Protocol.TURN.name() + " " + (whiteTurn ? Protocol.WHITE : Protocol.BLACK));
                break;
        
            case CHECK:
                whiteTurn = !whiteTurn;
                broadcastBoard();
                broadcastMoveMade(fromRow, fromCol, toRow, toCol, senderIsWhite);
                broadcast(Protocol.TURN.name() + " " + (whiteTurn ? Protocol.WHITE : Protocol.BLACK));
                broadcast(Protocol.CHECK.name());
                break;

            case CHECKMATE:
                broadcastBoard();
                broadcastMoveMade(fromRow, fromCol, toRow, toCol, senderIsWhite);
                broadcast(Protocol.CHECKMATE.name() + " " + (whiteTurn ? Protocol.WHITE : Protocol.BLACK));
                break;

            default:
                break;
        }
    }

    private synchronized void handlePromotion(ChessClientHandler sender, String data) {
        if (pendingSender == null || sender != pendingSender) return;
        if (data == null || data.isEmpty()) data = "Q";
 
        char pieceCode = data.trim().charAt(0);
        Protocol result = board.applyPromotion(
            pendingFromRow, pendingFromCol,
            pendingToRow,   pendingToCol,
            pendingIsWhite, pieceCode);
 
        int fromRow = pendingFromRow, fromCol = pendingFromCol;
        int toRow   = pendingToRow,   toCol   = pendingToCol;
        boolean movedByWhite = pendingIsWhite;
 
        // Clear pending state
        pendingSender = null;
 
        switch (result) {
            case INVALID:
                sender.sendMessage(Protocol.INVALID.name());
                break;
            case VALID:
                whiteTurn = !whiteTurn;
                broadcastBoard();
                broadcastMoveMade(fromRow, fromCol, toRow, toCol, movedByWhite);
                broadcast(Protocol.TURN + " " + (whiteTurn ? Protocol.WHITE : Protocol.BLACK));
                break;
            case CHECK:
                whiteTurn = !whiteTurn;
                broadcastBoard();
                broadcastMoveMade(fromRow, fromCol, toRow, toCol, movedByWhite);
                broadcast(Protocol.TURN + " " + (whiteTurn ? Protocol.WHITE : Protocol.BLACK));
                broadcast(Protocol.CHECK.name());
                break;
            case CHECKMATE:
                broadcastBoard();
                broadcastMoveMade(fromRow, fromCol, toRow, toCol, movedByWhite);
                broadcast(Protocol.CHECKMATE + " " + (movedByWhite ? Protocol.WHITE : Protocol.BLACK));
                break;
            default:
                break;
        }
    }

    private void handleResign(ChessClientHandler sender) {
        boolean senderIsWhite = (sender == white);
        String resignerColor  = senderIsWhite ? Protocol.WHITE : Protocol.BLACK;
 
        // Server chat message visible to both players
        broadcast(Protocol.SERVER_CHAT + " Server: " + sender.getPlayerName() + " resigned.");
 
        // RESIGNED message so clients show the overlay
        broadcast(Protocol.RESIGNED + " " + resignerColor);
    }

    private void broadcastMoveMade(int fromRow, int fromCol, int toRow, int toCol, boolean movedByWhite) {
        String algebraic = toAlgebraic(fromRow, fromCol) + "-" + toAlgebraic(toRow, toCol);
        String color = movedByWhite ? Protocol.WHITE : Protocol.BLACK;
        broadcast(Protocol.MOVE_MADE + " " + algebraic + " " + color);
    }

    private String toAlgebraic(int row, int col) {
        char file = (char)('a' + col);
        int  rank = row + 1;
        return "" + file + rank;
    }

    public void playerDisconnected(ChessClientHandler disconnected) {
        ChessClientHandler other = (disconnected == white) ? black : white;
        // Send server chat message so disconnect appears in chat
        other.sendMessage(Protocol.SERVER_CHAT + " Server: " + disconnected.getPlayerName() + " disconnected.");
        other.sendMessage(Protocol.DISCONNECTED.name());
    }

    private void broadcastBoard() {
        int[][] grid = board.getGrid();
        broadcast(Protocol.BOARD_START.name());

        for (int row = 0; row < 8; row++) {
            StringBuilder rowMsg = new StringBuilder(Protocol.BOARD_ROW.name());
            for (int col = 0; col < 8; col++){
                rowMsg.append(" ").append(grid[row][col]);
            }
            broadcast(rowMsg.toString());
        }
        broadcast(Protocol.BOARD_END.name());
    }

    private void broadcast(String message) {
        white.sendMessage(message);
        black.sendMessage(message);
    }
}