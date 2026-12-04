package com.sid.gl.repositories;

import com.sid.gl.entities.LevelValidation;
import com.sid.gl.entities.ValidationDecision;
import com.sid.gl.entities.ValidationLevel;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LevelValidationRepository extends JpaRepository<LevelValidation, Long> {

    List<LevelValidation> findByCreditApplicationId(Long creditApplicationId);

    Optional<LevelValidation> findByCreditApplicationIdAndLevel(
            Long creditApplicationId,
            ValidationLevel level
    );

    List<LevelValidation> findByCreditApplicationIdAndDecision(
            Long creditApplicationId,
            ValidationDecision decision
    );

    List<LevelValidation> findByLevelAndDecision(ValidationLevel level, ValidationDecision decision);

    boolean existsByCreditApplicationIdAndLevel(Long creditApplicationId, ValidationLevel level);
}
