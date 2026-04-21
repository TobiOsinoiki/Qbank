package com.tobi.qbank.controller;

import com.tobi.qbank.entity.Question;
import com.tobi.qbank.entity.QuizAttempt;
import com.tobi.qbank.repository.QuestionRepository;
import com.tobi.qbank.repository.QuizAttemptRepository;
import com.tobi.qbank.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class QuestionController {

    @Autowired private QuestionRepository questionRepository;
    @Autowired private QuizAttemptRepository attemptRepository;
    @Autowired private UserRepository userRepository;

    private static final Set<Integer> VALID_COUNTS       = Set.of(10, 20, 30, 40, 50);
    private static final Set<String>  VALID_DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD", "MIXED");

    @GetMapping("/questions/random")
    public ResponseEntity<?> getRandomQuestions(
            @RequestParam(defaultValue = "EASY") String difficulty,
            @RequestParam(defaultValue = "10")   int count) {

        String diff = difficulty.toUpperCase();
        if (!VALID_DIFFICULTIES.contains(diff)) {
            return ResponseEntity.badRequest()
                .body(Map.of("message", "Invalid difficulty. Use EASY, MEDIUM, HARD, or MIXED."));
        }
        if (!VALID_COUNTS.contains(count)) {
            return ResponseEntity.badRequest()
                .body(Map.of("message", "Invalid count. Use 10, 20, 30, 40, or 50."));
        }

        List<Question> questions = diff.equals("MIXED")
            ? questionRepository.findRandomMixed(count)
            : questionRepository.findRandomByDifficulty(diff, count);

        if (questions.isEmpty()) return ResponseEntity.ok(List.of());

        List<Map<String, Object>> response = questions.stream().map(q -> Map.<String, Object>of(
            "id",            q.getId(),
            "text",          q.getQuestionText(),
            "difficulty",    q.getDifficulty(),
            "correctAnswer", q.getCorrectAnswer(),
            "options", List.of(
                Map.of("label", q.getOptionA(), "value", "A"),
                Map.of("label", q.getOptionB(), "value", "B"),
                Map.of("label", q.getOptionC(), "value", "C"),
                Map.of("label", q.getOptionD(), "value", "D")
            )
        )).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/submit")
    public ResponseEntity<?> submitQuiz(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> answers = (List<Map<String, Object>>) body.get("answers");
        String mode       = body.getOrDefault("mode",       "EXAM").toString().toUpperCase();
        String difficulty = body.getOrDefault("difficulty", "EASY").toString().toUpperCase();
        Long   userId     = body.get("userId") != null
            ? Long.parseLong(body.get("userId").toString()) : null;

        if (answers == null || answers.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "No answers submitted."));
        }

        int total = answers.size();

        List<Map<String, Object>> reviewData = answers.stream().map(answer -> {
            Long     questionId = Long.parseLong(answer.get("questionId").toString());
            String   submitted  = answer.get("answer") != null ? answer.get("answer").toString() : "";
            Question q          = questionRepository.findById(questionId).orElse(null);
            boolean  isCorrect  = q != null && q.getCorrectAnswer().equalsIgnoreCase(submitted);

            // Build explanation: show the correct option's full text
            String explanation = "";
            if (q != null) {
                explanation = switch (q.getCorrectAnswer()) {
                    case "A" -> "A: " + q.getOptionA();
                    case "B" -> "B: " + q.getOptionB();
                    case "C" -> "C: " + q.getOptionC();
                    case "D" -> "D: " + q.getOptionD();
                    default  -> q.getCorrectAnswer();
                };
            }

            return Map.<String, Object>of(
                "questionId",   questionId,
                "questionText", q != null ? q.getQuestionText() : "",
                "submitted",    submitted,
                "correctAnswer",q != null ? q.getCorrectAnswer() : "",
                "explanation",  explanation,
                "isCorrect",    isCorrect,
                "optionA",      q != null ? q.getOptionA() : "",
                "optionB",      q != null ? q.getOptionB() : "",
                "optionC",      q != null ? q.getOptionC() : "",
                "optionD",      q != null ? q.getOptionD() : ""
            );
        }).collect(Collectors.toList());

        int correct = (int) reviewData.stream().filter(r -> (boolean) r.get("isCorrect")).count();
        double percentage   = total > 0 ? (correct * 100.0) / total : 0;
        boolean passed      = percentage >= 50;
        double multiplier   = switch (difficulty) {
            case "MEDIUM" -> 1.5;
            case "HARD"   -> 2.0;
            case "MIXED"  -> 1.25;
            default       -> 1.0;
        };
        double weightedScore = Math.round(correct * multiplier * 10.0) / 10.0;
        final int finalCorrect = correct;

        if (userId != null) {
            userRepository.findById(userId).ifPresent(user -> {
                QuizAttempt attempt = new QuizAttempt();
                attempt.setUser(user);
                attempt.setMode(mode);
                attempt.setDifficulty(difficulty);
                attempt.setQuestionCount(total);
                attempt.setCorrectAnswers(finalCorrect);
                attempt.setPercentage(percentage);
                attempt.setPassed(passed);
                attempt.setWeightedScore(weightedScore);
                attempt.setAttemptedAt(LocalDateTime.now());
                attemptRepository.save(attempt);
            });
        }

        return ResponseEntity.ok(Map.of(
            "correctAnswers", correct,
            "totalQuestions", total,
            "percentage",     percentage,
            "passed",         passed,
            "weightedScore",  weightedScore,
            "mode",           mode,
            "message",        passed ? "Great work. You passed the quiz." : "Keep practicing and try again.",
            "review",         "EXAM".equals(mode) ? List.of() : reviewData
        ));
    }
}
