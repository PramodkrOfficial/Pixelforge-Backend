package com.pixelforge.nexus.repository;

import com.pixelforge.nexus.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRole(User.Role role);

    /**
     * Returns all users with active=false.
     * Used by the admin approval workflow to find pending self-registrations.
     */
    List<User> findByActiveFalse();
}









//package com.pixelforge.nexus.repository;
//
//import com.pixelforge.nexus.model.User;
//import org.springframework.data.mongodb.repository.MongoRepository;
//import org.springframework.stereotype.Repository;
//
//import java.util.List;
//import java.util.Optional;
//
//@Repository
//public interface UserRepository extends MongoRepository<User, String> {
//    Optional<User> findByEmail(String email);
//    boolean existsByEmail(String email);
//    List<User> findByRole(User.Role role);
//    List<User> findByActiveTrue();
//    List<User> findByRoleIn(List<User.Role> roles);
//}
