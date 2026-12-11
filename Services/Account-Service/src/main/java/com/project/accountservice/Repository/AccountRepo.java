package com.project.accountservice.Repository;


import com.project.accountservice.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepo extends JpaRepository<Account,String> {
    boolean existsByEmail(String email);
    boolean existsByAccountNumber(String AccountNo);

    Optional<Account> findByAccountNumber(String accountNumber);
}