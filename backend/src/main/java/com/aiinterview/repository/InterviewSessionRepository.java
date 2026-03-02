package com.aiinterview.repository;

import com.aiinterview.entity.InterviewSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InterviewSessionRepository extends JpaRepository<InterviewSession, Long> {
    
    Page<InterviewSession> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    
    Optional<InterviewSession> findByIdAndUserId(Long id, Long userId);
    
    @Query("SELECT s FROM InterviewSession s LEFT JOIN FETCH s.questions WHERE s.id = :id AND s.user.id = :userId")
    Optional<InterviewSession> findByIdAndUserIdWithQuestions(@Param("id") Long id, @Param("userId") Long userId);
    
    long countByUserId(Long userId);
    
    long countByUserIdAndSessionStatus(Long userId, InterviewSession.SessionStatus status);
}
