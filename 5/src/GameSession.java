/**
 * Hanterar ett aktivt schackparti mellan två spelare.
 * 
 * Tar emot meddelanden från ChessClientHandler, validerar drag via ChessBoard och sänder resultat till spelarena.
 * All spellogik på serversidan hanteras här, vilket inkluderar brädet, turen, bondeförvandling, resign och timeout.
 * 
 * @author Chris Pilegård
 */
public class GameSession {

    private final ChessClientHandler white;
    private final ChessClientHandler black;
    private final ChessBoard board;
    private boolean whiteTurn = true;

    private int readyCount = 0;

    private Move pendingMove = null;
    private ChessClientHandler pendingSender = null;

    /**
     * Skapar en ny spelomgång mellan två spelare.
     * @param white Handler för den vita spelaren.
     * @param black Handler för den svara spelaren.
     */
    public GameSession(ChessClientHandler white, ChessClientHandler black) {
        this.white = white;
        this.black = black;
        this.board = new ChessBoard();
    }

    /**
     * Sänder startbrädet och anger att det är vits tur.
     */
    public void start(){
        broadcastBoard();
        broadcast(Protocol.TURN.name() + " " + Protocol.WHITE);
    }

    /**
     * Tar emot och dirigerar ett meddelande från en klient.
     * @param sender Den handler som skickade meddelandet.
     * @param message Meddelandetexten.
     */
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
                    broadcast(Protocol.CHAT.name() + " " + sender.getPlayerName() + ": " + data);
                    break;

                case PROMOTE_RESPONSE:
                    handlePromotion(sender, data);
                    break;

                case RESIGN:
                    handleResign(sender);
                    break;
                
                case TIMEOUT:
                    handleTimeout(sender);
                    break;
            
                default:
                    break;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Unkown message from client: " + message + " - Exception: " + e.toString());
        }
    }

    /**
     * Hanterar ett dragförsök från en klient.
     * Kontrollerar att det är sändarens tur att göra ett drag.
     * Avkodar draget och tillämpar det på brädet.
     * Om draget är en bondeförvandling skickas PROMOTE_REQUEST och draget sparas tills spelaren gjort sitt val.
     * 
     * @param sender Den spelare som försöker göra ett drag.
     * @param message Råmeddelandet, kommer i formaen av "MOVE fromRow fromColumn toRow toColumn".
     */
    private void handleMove(ChessClientHandler sender, String message) {
        boolean senderIsWhite = (sender == white);
        if (senderIsWhite != whiteTurn) return;
 
        Move move = Move.decode(message, senderIsWhite);
        if (move == null){
            sender.sendMessage(Protocol.INVALID.name());
            return;
        }

        if (board.isPromotionMove(move.getFromRow(), move.getFromColumn(), move.getToRow(), move.getToColumn(), senderIsWhite)){
            pendingMove = move;
            pendingSender = sender;
            sender.sendMessage(Protocol.PROMOTE_REQUEST.name() + " " + Move.toSquare(move.getToRow(), move.getToColumn()));
            return;
        }
 
        Protocol result = board.applyMove(move.getFromRow(), move.getFromColumn(), move.getToRow(), move.getToColumn(), senderIsWhite);

        if (result == Protocol.INVALID){
            sender.sendMessage(Protocol.INVALID.name());
            return;
        }
        broadcastMoveResult(result, move, senderIsWhite);
    }

    /**
     * Hanterar en väntande bondeförvandling med spelarens valda pjäs.
     * @param sender Den spelare som gjorde en bondefövandling.
     * @param data Pjäskoden: "Q", "R", "B", eller "N".
     */
    private synchronized void handlePromotion(ChessClientHandler sender, String data) {
        if (pendingSender == null || sender != pendingSender || pendingMove == null) return;
        if (data == null || data.isEmpty()) data = "Q";
 
        char pieceCode = data.trim().charAt(0);
        Move move = pendingMove;
        boolean movedByWhite = pendingMove.movedByWhite();

        pendingMove = null;
        pendingSender = null;

        Protocol result = board.applyPromotion(
            move.getFromRow(),
            move.getFromColumn(),
            move.getToRow(),
            move.getToColumn(),
            movedByWhite,
            pieceCode
        );

        if (result == Protocol.INVALID) {
            sender.sendMessage(Protocol.INVALID.name());
            return;
        }
        broadcastMoveResult(result, move, movedByWhite);
    }

    /**
     * Sänder resultatet av ett drag till båda spelarna.
     * @param result Resultatet från ChessBoard.
     * @param move Draget som gjordes.
     * @param movedByWhite true om vit gjorde draget.
     */
    private void broadcastMoveResult(Protocol result, Move move, boolean movedByWhite){
        switch (result) {
            case VALID:
                whiteTurn = !whiteTurn;
                broadcastBoard();
                broadcastMoveMade(move, movedByWhite);
                broadcast(Protocol.TURN.name() + " " + (whiteTurn ? Protocol.WHITE : Protocol.BLACK));
                break;

            case CHECK:
                whiteTurn = !whiteTurn;
                broadcastBoard();
                broadcastMoveMade(move, movedByWhite);
                broadcast(Protocol.TURN.name() + " " + (whiteTurn ? Protocol.WHITE : Protocol.BLACK));
                broadcast(Protocol.CHECK.name());
                break;

            case CHECKMATE:
                broadcastBoard();
                broadcastMoveMade(move, movedByWhite);
                broadcast(Protocol.CHECKMATE.name() + " " + (movedByWhite ? Protocol.WHITE : Protocol.BLACK));
                break;

            default:
                break;
        }
    }

    /**
     * Sänder ett MOVE_MADE meddelande till båda spelarna för draghistoriken.
     * @param move Det drag som gjordes.
     * @param movedByWhite True om vit gjorde draget.
     */
    private void broadcastMoveMade(Move move, boolean movedByWhite) {
        String color = movedByWhite ? Protocol.WHITE : Protocol.BLACK;
        broadcast(Protocol.MOVE_MADE.name() + " " + move.toAlgebraic() + " " + color);
    }

    /**
     * Hanterar att en spalare resignerar.
     * @param sender Den spelare som resignerar.
     */
    private void handleResign(ChessClientHandler sender) {
        boolean senderIsWhite = (sender == white);
        String resignerColor  = senderIsWhite ? Protocol.WHITE : Protocol.BLACK;
        broadcast(Protocol.SERVER_CHAT.name() + " Server: " + sender.getPlayerName() + " resigned.");
        broadcast(Protocol.RESIGNED.name() + " " + resignerColor);
    }

    /**
     * Hanterar att en spelares tid tagit slut.
     * Sänder ett serverchattmeddelande och TIMEOUT_RESULT med den som vann till båda spelarna.
     * @param sender Den splere som tiden tog slut för.
     */
    private void handleTimeout(ChessClientHandler sender){
        boolean senderIsWhite = (sender == white);
        broadcast(Protocol.SERVER_CHAT.name() + " Server: " + sender.getPlayerName() + " ran out of time.");
        broadcast(Protocol.TIMEOUT_RESULT.name() + " " + (senderIsWhite ? Protocol.BLACK : Protocol.WHITE));
    }

    /**
     * Kallas när en spelare förlorar uppkoppling eller stänger programet under en spelomgång.
     * Sänder ett serverchattmeddelande och DISCONNECTED till den kvarvarande spelaren.
     * @param disconnected Den handler som förlorade uppkoppling eller stängde programet.
     */
    public void playerDisconnected(ChessClientHandler disconnected) {
        ChessClientHandler other = (disconnected == white) ? black : white;
        other.sendMessage(Protocol.SERVER_CHAT.name() + " Server: " + disconnected.getPlayerName() + " disconnected.");
        other.sendMessage(Protocol.DISCONNECTED.name());
    }

    /**
     * Sänder brädets aktuella tillstånd till båda spelarna rad för rad.
     */
    private void broadcastBoard() {
        broadcast(Protocol.BOARD_STATE.name() + " " + board.encode());
    }

    /**
     * Skickar ett meddelande till båda spelarna.
     * @param message Meddelandet som ska skickas.
     */
    private void broadcast(String message) {
        white.sendMessage(message);
        black.sendMessage(message);
    }
}