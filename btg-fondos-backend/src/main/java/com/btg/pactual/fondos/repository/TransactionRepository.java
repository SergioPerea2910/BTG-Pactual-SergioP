package com.btg.pactual.fondos.repository;

import com.btg.pactual.fondos.model.Transaction;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends MongoRepository<Transaction, String> {
    List<Transaction> findByClientIdOrderByTimestampDesc(String clientId);
}
