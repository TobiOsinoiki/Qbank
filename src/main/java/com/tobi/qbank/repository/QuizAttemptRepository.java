package com.tobi.qbank.repository;

import com.tobi.qbank.entity.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findByUserIdOrderByAttemptedAtDesc(Long userId);

    // Leaderboard: top users by best weighted score
    @Query(value = """
        SELECT u.id as userId, u.full_name as fullName,
               MAX(qa.weighted_score) as bestScore,
               COUNT(qa.id) as totalAttempts,
               ROUND(AVG(qa.percentage), 1) as avgPercentage
        FROM quiz_attempt qa
        JOIN users u ON qa.user_id = u.id
        GROUP BY u.id, u.full_name
        ORDER BY bestScore DESC
        LIMIT 20
        """, nativeQuery = true)
    List<Object[]> findLeaderboard();
}
