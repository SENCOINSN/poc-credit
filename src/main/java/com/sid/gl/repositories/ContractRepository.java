package com.sid.gl.repositories;

import com.sid.gl.entities.Contract;
import com.sid.gl.entities.ContractStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContractRepository extends JpaRepository<Contract, Long> {

    Optional<Contract> findByReference(String reference);

    boolean existsByReference(String reference);

    Optional<Contract> findByCreditApplicationId(Long creditApplicationId);

    List<Contract> findByStatus(ContractStatus status);
}
