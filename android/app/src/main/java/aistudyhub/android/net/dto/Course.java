package aistudyhub.android.net.dto;

/** Un curs, ca in GET /api/courses. Datele calendaristice sint String (D57). */
public class Course {
    public Long id;
    public String name;
    public String description;
    public String createdAt;
}
