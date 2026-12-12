package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Developer d where d.developerId = :id")
    Optional<Developer> findByIdForUpdate(Long id);

    boolean existsByEmailIgnoreCaseOrPhoneNumber(String email, String phoneNumber);

    @Query("""
            select count(d) > 0 from Developer d
            where d.developerId <> :id
              and (lower(d.email) = lower(:email) or d.phoneNumber = :phoneNumber)
            """)
    boolean existsDuplicate(Long id, String email, String phoneNumber);

    @Query("""
            select distinct d from Developer d join d.skills s
            where lower(s.name) = lower(:skill) and locate(lower(:name), lower(d.name)) > 0
            order by d.developerId
            """)
    List<Developer> findBySkill(String skill, String name, Pageable pageable);
}
