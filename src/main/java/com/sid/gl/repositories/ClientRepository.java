package com.sid.gl.repositories;

import com.sid.gl.entities.Client;
import com.sid.gl.entities.ClientStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByCin(String cin);

    boolean existsByCin(String cin);

    Optional<Client> findByEmail(String email);

    Optional<Client> findByEmailIgnoreCase(String email);

    List<Client> findByStatus(ClientStatus status);

    List<Client> findByLastNameContainingIgnoreCase(String lastName);

    List<Client> findByFirstNameContainingIgnoreCaseAndLastNameContainingIgnoreCase(
            String firstName,
            String lastName
    );
}
