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
        broadcast("TURN WHITE");
    }

    public synchronized void handleMessage(ChessClientHandler sender, String message) {
        if (message.equals("READY")) {
            readyCount++;
        if (readyCount == 2) start();
        } else if (message.startsWith("MOVE")) {
            handleMove(sender, message);
        } else if (message.startsWith("CHAT")) {
            String text = message.substring(4).trim();
            broadcast("CHAT " + sender.getPlayerName() + ": " + text);
        }
    }

    private void handleMove(ChessClientHandler sender, String message) {
        boolean senderIsWhite = (sender == white);
 
        // Check it is this player's turn
        if (senderIsWhite != whiteTurn) {
            sender.sendMessage("INVALID");
            return;
        }
 
        // Parse "MOVE fromRow fromCol toRow toCol"
        String[] parts = message.split(" ");
        if (parts.length < 5) {
            sender.sendMessage("INVALID");
            return;
        }
 
        int fromRow = Integer.parseInt(parts[1]);
        int fromCol = Integer.parseInt(parts[2]);
        int toRow   = Integer.parseInt(parts[3]);
        int toCol   = Integer.parseInt(parts[4]);
 
        int result = board.applyMove(fromRow, fromCol, toRow, toCol, senderIsWhite);
 
        if (result == ChessBoard.INVALID) {
            sender.sendMessage("INVALID");
 
        } else if (result == ChessBoard.VALID) {
            whiteTurn = !whiteTurn;
            broadcastBoard();
            broadcast("TURN " + (whiteTurn ? "WHITE" : "BLACK"));
 
        } else if (result == ChessBoard.CHECK) {
            whiteTurn = !whiteTurn;
            broadcastBoard();
            broadcast("TURN " + (whiteTurn ? "WHITE" : "BLACK"));
            broadcast("CHECK");
 
        } else if (result == ChessBoard.CHECKMATE) {
            broadcastBoard();
            broadcast("CHECKMATE " + (senderIsWhite ? "WHITE" : "BLACK"));
        }
    }

    private void broadcastBoard() {
        int[][] grid = board.getGrid();
        StringBuilder sb = new StringBuilder("BOARD\n");
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                sb.append(grid[row][col]);
                if (col < 7) sb.append(" ");
            }
            if (row < 7) sb.append("\n");
        }
        // Send each row as a separate message prefixed with BOARD_ROW
        // so the client can reconstruct the grid line by line
        white.sendMessage("BOARD_START");
        black.sendMessage("BOARD_START");
        for (int row = 0; row < 8; row++) {
            StringBuilder rowMsg = new StringBuilder("BOARD_ROW");
            for (int col = 0; col < 8; col++) {
                rowMsg.append(" ").append(grid[row][col]);
            }
            white.sendMessage(rowMsg.toString());
            black.sendMessage(rowMsg.toString());
        }
        white.sendMessage("BOARD_END");
        black.sendMessage("BOARD_END");
    }

    public void playerDisconnected(ChessClientHandler disconnected) {
        ChessClientHandler other = (disconnected == white) ? black : white;
        other.sendMessage("DISCONNECTED");
    }

    private void broadcast(String message) {
        white.sendMessage(message);
        black.sendMessage(message);
    }
}