public class GameSession {

    private final ChessClientHandler white;
    private final ChessClientHandler black;
    private final ChessBoard board;
    private boolean whiteTurn = true;

    private int readyCount = 0;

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
                    if (readyCount == 2) start();
                    break;

                case MOVE:
                    handleMove(sender, message);
                    break;
                
                case CHAT:
                    broadcast(Protocol.CHAT + " " + sender.getPlayerName() + ": " + data);
            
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

    private void broadcastMoveMade(int fromRow, int fromCol, int toRow, int toCol, boolean movedByWhite) {
        String algebraic = toAlgebraic(fromRow, fromCol) + "-" + toAlgebraic(toRow, toCol);
        String color = movedByWhite ? Protocol.WHITE : Protocol.BLACK;
        broadcast(Protocol.MOVE_MADE.name() + " " + algebraic + " " + color);
    }

    private String toAlgebraic(int row, int col) {
        char file = (char)('a' + col);
        int  rank = row + 1;
        return "" + file + rank;
    }

    private void broadcastBoard() {
        int[][] grid = board.getGrid();
        white.sendMessage(Protocol.BOARD_START.name());
        black.sendMessage(Protocol.BOARD_START.name());
        for (int row = 0; row < 8; row++) {
            StringBuilder rowMsg = new StringBuilder(Protocol.BOARD_ROW.name());
            for (int col = 0; col < 8; col++){
                rowMsg.append(" ").append(grid[row][col]);
            }
            white.sendMessage(rowMsg.toString());
            black.sendMessage(rowMsg.toString());
        }
        white.sendMessage(Protocol.BOARD_END.name());
        black.sendMessage(Protocol.BOARD_END.name());
    }

    public void playerDisconnected(ChessClientHandler disconnected) {
        ChessClientHandler other = (disconnected == white) ? black : white;
        other.sendMessage(Protocol.DISCONNECTED.name());
    }

    private void broadcast(String message) {
        white.sendMessage(message);
        black.sendMessage(message);
    }
}