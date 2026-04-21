package com.tobi.qbank.repository;

import com.tobi.qbank.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query(value = "SELECT * FROM question ORDER BY RAND() LIMIT 10", nativeQuery = true)
    List<Question> findRandomQuestions();

    @Query(value = "SELECT * FROM question WHERE UPPER(difficulty) = UPPER(:difficulty) ORDER BY RAND() LIMIT :count", nativeQuery = true)
    List<Question> findRandomByDifficulty(@Param("difficulty") String difficulty, @Param("count") int count);

    // Mixed: random from all difficulties
    @Query(value = "SELECT * FROM question ORDER BY RAND() LIMIT :count", nativeQuery = true)
    List<Question> findRandomMixed(@Param("count") int count);
}
