package com.example.eduplatform.service;

import com.example.eduplatform.domain.AnswerOption;
import com.example.eduplatform.domain.CourseModule;
import com.example.eduplatform.domain.Question;
import com.example.eduplatform.domain.Quiz;
import com.example.eduplatform.domain.QuizSubmission;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.QuizDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.EnrollmentRepository;
import com.example.eduplatform.repository.QuizRepository;
import com.example.eduplatform.repository.QuizSubmissionRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Тесты: создание, прохождение, получение результатов и статистики. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizService {

    private static final int DEFAULT_PASSING_SCORE = 60;

    private final QuizRepository quizzes;
    private final QuizSubmissionRepository results;
    private final EnrollmentRepository enrollments;
    private final EntityLookup lookup;

    @Transactional
    public QuizDtos.View create(Long moduleId, QuizDtos.Request request) {
        CourseModule module = lookup.module(moduleId);
        if (quizzes.findByModuleId(moduleId).isPresent()) {
            throw new DuplicateResourceException("Module " + moduleId + " already has a quiz");
        }
        QuizRequestValidator.validate(request);

        Quiz quiz = new Quiz();
        quiz.setTitle(request.title());
        quiz.setTimeLimit(request.timeLimit());
        quiz.setPassingScore(request.passingScore() == null ? DEFAULT_PASSING_SCORE : request.passingScore());
        for (QuizDtos.QuestionRequest questionRequest : request.questions()) {
            Question question = new Question();
            question.setText(questionRequest.text());
            question.setType(questionRequest.type());
            for (QuizDtos.OptionRequest optionRequest : questionRequest.options()) {
                AnswerOption option = new AnswerOption();
                option.setText(optionRequest.text());
                option.setCorrect(optionRequest.correct());
                question.addOption(option);
            }
            quiz.addQuestion(question);
        }
        quiz.setModule(module);
        module.setQuiz(quiz);
        quizzes.save(quiz);
        return QuizDtos.View.from(quiz);
    }

    public QuizDtos.View get(Long id) {
        return QuizDtos.View.from(findWithQuestions(id));
    }

    @Transactional
    public void delete(Long id) {
        Quiz quiz = lookup.quiz(id);
        quiz.getModule().setQuiz(null);
        quizzes.delete(quiz);
    }

    /** Прохождение теста: подсчёт баллов и сохранение результата попытки. */
    @Transactional
    public QuizDtos.ResultResponse attempt(Long quizId, QuizDtos.AttemptRequest request) {
        Quiz quiz = findWithQuestions(quizId);
        User student = lookup.student(request.studentId());
        Long courseId = quiz.getModule().getCourse().getId();
        if (!enrollments.existsByUserIdAndCourseId(student.getId(), courseId)) {
            throw new BusinessRuleException("Student " + student.getId() + " is not enrolled in the course of this quiz");
        }

        int score = QuizScorer.score(quiz, request.answers());

        QuizSubmission submission = new QuizSubmission();
        submission.setQuiz(quiz);
        submission.setStudent(student);
        submission.setScore(score);
        submission.setPassed(score >= quiz.getPassingScore());
        submission.setTakenAt(LocalDateTime.now());
        return QuizDtos.ResultResponse.from(results.save(submission));
    }

    public List<QuizDtos.ResultResponse> resultsOfQuiz(Long quizId) {
        lookup.quiz(quizId);
        return results.findByQuizIdOrderByIdAsc(quizId).stream().map(QuizDtos.ResultResponse::from).toList();
    }

    public List<QuizDtos.ResultResponse> resultsOfStudent(Long studentId) {
        lookup.user(studentId);
        return results.findByStudentIdOrderByIdAsc(studentId).stream().map(QuizDtos.ResultResponse::from).toList();
    }

    public QuizDtos.Stats stats(Long quizId) {
        lookup.quiz(quizId);
        List<QuizSubmission> all = results.findByQuizIdOrderByIdAsc(quizId);
        double average = all.stream().mapToInt(QuizSubmission::getScore).average().orElse(0);
        double passRate = all.isEmpty() ? 0 : 100.0 * all.stream().filter(QuizSubmission::isPassed).count() / all.size();
        return new QuizDtos.Stats(quizId, all.size(), round(average), round(passRate));
    }

    private Quiz findWithQuestions(Long id) {
        return quizzes.findWithQuestionsById(id).orElseThrow(() -> new ResourceNotFoundException("Quiz", id));
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
