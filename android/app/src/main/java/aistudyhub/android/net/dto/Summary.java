package aistudyhub.android.net.dto;

/** Un rezumat din GET /api/documents/{id}/summaries. Datele calendaristice sint String (D57). */
public class Summary {
    public Long id;
    public String content;
    public String modelName;
    public String status;
    public String createdAt;
}
