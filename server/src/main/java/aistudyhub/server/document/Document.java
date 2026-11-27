package aistudyhub.server.document;

import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.course.Course;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.Length;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/** Un PDF urcat intr-un curs. Fisierul sta in uploads/, textul extras sta aici, ca AI-ul sa nu redeschida PDF-ul. */
@Entity
@Table(name = "documents")
@Getter
@Setter
@NoArgsConstructor
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "course_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Course course;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    /** Numele de pe disc, un UUID: fara coliziuni si fara cai periculoase din numele original. */
    @Column(name = "stored_path", nullable = false, length = 100)
    private String storedPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProcessingStatus status;

    @Column(name = "page_count")
    private Integer pageCount;

    // D41: LONG32 face din @Lob un LONGTEXT pe MySQL; fara el, Hibernate 7 pune TINYTEXT (255 de octeti).
    @Lob
    @Column(name = "extracted_text", length = Length.LONG32)
    private String extractedText;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;
}
