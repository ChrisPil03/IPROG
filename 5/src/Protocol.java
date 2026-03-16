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

    // Client -> Server
    MOVE,
    READY,

    // Move results (internal)
    VALID;

    // Colors
    public static final String WHITE = "WHITE";
    public static final String BLACK = "BLACK";
}