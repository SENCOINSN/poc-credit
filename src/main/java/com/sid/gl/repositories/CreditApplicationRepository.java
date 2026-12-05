package com.sid.gl.repositories;

import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.CreditType;
import com.sid.gl.entities.ValidationLevel;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CreditApplicationRepository extends JpaRepository<CreditApplication, Long> {

    Optional<CreditApplication> findByReference(String reference);

    boolean existsByReference(String reference);

    Optional<CreditApplication> findByWorkflowId(String workflowId);

    List<CreditApplication> findByStatus(CreditStatus status);

    List<CreditApplication> findByCreditType(CreditType creditType);

    List<CreditApplication> findByClientId(Long clientId);

    List<CreditApplication> findByClientIdAndStatusNotInOrderByCreatedAtDesc(
            Long clientId,
            Collection<CreditStatus> statuses
    );

    boolean existsByClientIdAndStatusNotIn(Long clientId, Collection<CreditStatus> statuses);

    List<CreditApplication> findByClientEmailIgnoreCase(String email);

    List<CreditApplication> findByStatusIn(List<CreditStatus> statuses);

    List<CreditApplication> findByCurrentValidationLevel(ValidationLevel level);

    List<CreditApplication> findByCurrentValidationLevelIn(List<ValidationLevel> levels);

    @Query("""
            SELECT c FROM CreditApplication c
            LEFT JOIN FETCH c.client
            WHERE c.currentValidationLevel = :level
               OR c.status IN :statuses
            ORDER BY c.createdAt DESC
            """)
    List<CreditApplication> findInboxByLevelOrStatuses(
            @Param("level") ValidationLevel level,
            @Param("statuses") List<CreditStatus> statuses
    );

    @Query("""
            SELECT DISTINCT c FROM CreditApplication c
            LEFT JOIN FETCH c.client
            LEFT JOIN FETCH c.documents
            WHERE LOWER(c.client.email) = LOWER(:email)
            ORDER BY c.createdAt DESC
            """)
    List<CreditApplication> findAllByClientEmailWithDocuments(@Param("email") String email);

    @Query("""
            SELECT DISTINCT c FROM CreditApplication c
            LEFT JOIN FETCH c.client
            LEFT JOIN FETCH c.documents
            WHERE c.id = :id
            """)
    Optional<CreditApplication> findByIdWithClientAndDocuments(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT c FROM CreditApplication c
            LEFT JOIN FETCH c.client
            LEFT JOIN FETCH c.documents
            WHERE c.reference = :reference
            """)
    Optional<CreditApplication> findByReferenceWithClientAndDocuments(@Param("reference") String reference);

    @Query("""
            SELECT c FROM CreditApplication c
            WHERE LOWER(c.client.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.client.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.reference) LIKE LOWER(CONCAT('%', :search, '%'))
            """)
    List<CreditApplication> searchByClientOrReference(@Param("search") String search);

    @Query("""
            SELECT c FROM CreditApplication c
            LEFT JOIN FETCH c.client
            LEFT JOIN FETCH c.documents
            ORDER BY c.createdAt DESC
            """)
    List<CreditApplication> findAllForAdmin();

    long countByStatus(CreditStatus status);
}
