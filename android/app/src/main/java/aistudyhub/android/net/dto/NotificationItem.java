package aistudyhub.android.net.dto;

/** O notificare din GET /api/notifications. Datele calendaristice sint String (D57). */
public class NotificationItem {
    public Long id;
    public String type;
    public String message;
    public boolean read;
    public String createdAt;
}
