package aistudyhub.android.net.dto;

/** Un document din GET /api/documents. status: PROCESSING, READY sau FAILED. Datele calendaristice sint String (D57). */
public class DocumentItem {
    public Long id;
    public Long courseId;
    public String courseName;
    public String title;
    public String status;
    public Integer pageCount;
    public String errorMessage;
    public String uploadedAt;
}
