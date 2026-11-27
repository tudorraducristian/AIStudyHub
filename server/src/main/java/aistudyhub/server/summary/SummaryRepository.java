package aistudyhub.server.summary;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SummaryRepository extends JpaRepository<Summary, Long> {
    List<Summary> findByDocumentIdOrderByCreatedAtDescIdDesc(Long documentId);

    /** La pornire (D25): rezumatele ramase PROCESSING trec pe FAILED. */
    @Modifying
    @Query("update Summary s set s.status = aistudyhub.server.common.ProcessingStatus.FAILED "
            + "where s.status = aistudyhub.server.common.ProcessingStatus.PROCESSING")
    int failProcessing();
}
