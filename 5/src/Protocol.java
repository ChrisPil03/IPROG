/**
 * Defienerar alla meddelandetyper som används i kommunikationen mellan klient och server.
 * 
 * Konstanterna WHITE och BLACK används som data-del i meddelanden som rör färg.
 * 
 * @author Chris Pilegård
 */
public enum Protocol {
    // Server -> Client
    START ,
    WAITING,
    TURN,
    INVALID,
    CHECK, 
    CHECKMATE,
    DISCONNECTED,
    CHAT,
    MOVE_MADE,
    PROMOTE_REQUEST,
    RESIGNED,
    SERVER_CHAT,
    TIMEOUT_RESULT,
    BOARD_STATE,

    // Client -> Server
    MOVE,
    READY,
    PROMOTE_RESPONSE,
    RESIGN,
    TIMEOUT,

    // Move results (internal)
    VALID;

    // Colors
    public static final String WHITE = "WHITE";
    public static final String BLACK = "BLACK";
}