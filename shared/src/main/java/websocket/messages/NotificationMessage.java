package websocket.messages;

public class NotificationMessage extends ServerMessage {
    public enum NotificationCase {
        NORMAL,
        CHECKMATE,
        STALEMATE,
        RESIGN
    }

    String message;
    NotificationCase nCase;
    public NotificationMessage(ServerMessageType type, String message, NotificationCase nCase) {
        super(type);
        this.message = message;
        this.nCase = nCase;
    }

    public String getMessage() {
        return message;
    }

    public NotificationCase getNotificationCase(){
        return nCase;
    }
}
