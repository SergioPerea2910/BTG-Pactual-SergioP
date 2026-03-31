package com.btg.pactual.fondos.repository;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Role;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends MongoRepository<Client, String> {
    Optional<Client> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByActiveSubscriptionsContains(String fundId);

    List<Client> findByRole(Role role);
}
