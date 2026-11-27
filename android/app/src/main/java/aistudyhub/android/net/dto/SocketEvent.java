package aistudyhub.android.net.dto;

/** Un mesaj de pe WebSocket. notificationId e null la evenimentele nesalvate (CHAT_REPLY). Datele calendaristice sint String (D57). */
public class SocketEvent {
    public String type;
    public Long notificationId;
    public String message;
    public java.util.Map<String, Object> data;

    /** Un id din data, de exemplu "courseId". Gson citeste numerele din Map ca Double, deci trecem prin Number. */
    public Long dataId(String key) {
        Object value = data == null ? null : data.get(key);
        return value instanceof Number ? ((Number) value).longValue() : null;
    }
}
