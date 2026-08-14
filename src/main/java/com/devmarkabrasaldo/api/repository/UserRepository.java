package com.devmarkabrasaldo.api.repository;

import com.devmarkabrasaldo.api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

// JpaRepository<Entity Type, Primary Key Type>
public interface UserRepository extends JpaRepository<User, Long> {

    // Spring magically writes the SQL for this just by reading the method name!
    Optional<User> findByEmail(String email);
}
