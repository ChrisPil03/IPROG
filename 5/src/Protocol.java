public enum Protocol {
    // Server -> Client
    START ,
    WAITING,
    BOARD_START,
    BOARD_ROW,
    BOARD_END,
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

    // Client -> Server
    MOVE,
    READY,
    PROMOTE_RESPONSE,
    RESIGN,

    // Move results (internal)
    VALID;

    // Colors
    public static final String WHITE = "WHITE";
    public static final String BLACK = "BLACK";
}