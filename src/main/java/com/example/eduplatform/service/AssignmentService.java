package com.example.eduplatform.service;

import com.example.eduplatform.domain.Assignment;
import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.Lesson;
import com.example.eduplatform.domain.Submission;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.AssignmentDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.AssignmentRepository;
import com.example.eduplatform.repository.EnrollmentRepository;
import com.example.eduplatform.repository.SubmissionRepository;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Полный цикл домашних заданий: создание, сдача, проверка, просмотр. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentService {

    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final EnrollmentRepository enrollments;
    private final EntityLookup lookup;
    private final NotificationService notifications;

    @Transactional
    public AssignmentDtos.Response create(Long lessonId, AssignmentDtos.Request request) {
        Lesson lesson = lookup.lesson(lessonId);
        Assignment assignment = new Assignment();
        apply(assignment, request);
        assignment.setLesson(lesson);
        assignments.save(assignment);

        Course course = lesson.getModule().getCourse();
        enrollments.findByCourseIdOrderByIdAsc(course.getId()).forEach(e -> notifications.notify(
                e.getUser(), "New assignment \"" + assignment.getTitle() + "\" in course \"" + course.getTitle() + "\""));
        return AssignmentDtos.Response.from(assignment);
    }

    public AssignmentDtos.Response get(Long id) {
        return AssignmentDtos.Response.from(lookup.assignment(id));
    }

    public List<AssignmentDtos.Response> forLesson(Long lessonId) {
        lookup.lesson(lessonId);
        return assignments.findByLessonIdOrderByIdAsc(lessonId).stream().map(AssignmentDtos.Response::from).toList();
    }

    @Transactional
    public AssignmentDtos.Response update(Long id, AssignmentDtos.Request request) {
        Assignment assignment = lookup.assignment(id);
        apply(assignment, request);
        return AssignmentDtos.Response.from(assignment);
    }

    @Transactional
    public void delete(Long id) {
        assignments.delete(lookup.assignment(id));
    }

    @Transactional
    public AssignmentDtos.SubmissionResponse submit(Long assignmentId, AssignmentDtos.SubmitRequest request) {
        Assignment assignment = lookup.assignment(assignmentId);
        User student = lookup.student(request.studentId());
        Course course = assignment.getLesson().getModule().getCourse();

        if (!enrollments.existsByUserIdAndCourseId(student.getId(), course.getId())) {
            throw new BusinessRuleException("Student " + student.getId() + " is not enrolled in the course");
        }
        if (assignment.getDueDate() != null && LocalDateTime.now().isAfter(assignment.getDueDate())) {
            throw new BusinessRuleException("The deadline for this assignment has passed");
        }
        if (submissions.existsByAssignmentIdAndStudentId(assignmentId, student.getId())) {
            throw new DuplicateResourceException("Student " + student.getId() + " has already submitted this assignment");
        }

        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(student);
        submission.setContent(request.content());
        submission.setSubmittedAt(LocalDateTime.now());
        submissions.save(submission);

        notifications.notify(course.getTeacher(),
                student.getName() + " submitted \"" + assignment.getTitle() + "\"");
        return AssignmentDtos.SubmissionResponse.from(submission);
    }

    @Transactional
    public AssignmentDtos.SubmissionResponse grade(Long submissionId, AssignmentDtos.GradeRequest request) {
        Submission submission = findSubmission(submissionId);
        Integer max = submission.getAssignment().getMaxScore();
        if (request.score() > max) {
            throw new BusinessRuleException("Score " + request.score() + " exceeds the maximum of " + max);
        }
        submission.setScore(request.score());
        submission.setFeedback(request.feedback());
        notifications.notify(submission.getStudent(),
                "Your work \"" + submission.getAssignment().getTitle() + "\" was graded: "
                        + request.score() + "/" + max);
        return AssignmentDtos.SubmissionResponse.from(submission);
    }

    public AssignmentDtos.SubmissionResponse getSubmission(Long submissionId) {
        return AssignmentDtos.SubmissionResponse.from(findSubmission(submissionId));
    }

    public List<AssignmentDtos.SubmissionResponse> submissionsFor(Long assignmentId) {
        lookup.assignment(assignmentId);
        return submissions.findByAssignmentIdOrderByIdAsc(assignmentId).stream()
                .map(AssignmentDtos.SubmissionResponse::from)
                .toList();
    }

    public List<AssignmentDtos.SubmissionResponse> submissionsOf(Long studentId) {
        lookup.user(studentId);
        return submissions.findByStudentIdOrderByIdAsc(studentId).stream()
                .map(AssignmentDtos.SubmissionResponse::from)
                .toList();
    }

    /** Все задания курсов студента с информацией о сданных решениях и оценках. */
    public List<AssignmentDtos.StudentAssignmentView> forStudent(Long studentId) {
        lookup.user(studentId);
        Map<Long, Submission> byAssignment = new HashMap<>();
        submissions.findByStudentIdOrderByIdAsc(studentId)
                .forEach(s -> byAssignment.put(s.getAssignment().getId(), s));

        return assignments.findForStudent(studentId).stream()
                .map(a -> toStudentView(a, byAssignment.get(a.getId())))
                .toList();
    }

    private AssignmentDtos.StudentAssignmentView toStudentView(Assignment a, Submission s) {
        Course course = a.getLesson().getModule().getCourse();
        return new AssignmentDtos.StudentAssignmentView(
                a.getId(),
                a.getTitle(),
                course.getId(),
                course.getTitle(),
                a.getDueDate(),
                a.getMaxScore(),
                s != null,
                s == null ? null : s.getId(),
                s == null ? null : s.getScore(),
                s == null ? null : s.getFeedback());
    }

    private Submission findSubmission(Long id) {
        return submissions.findById(id).orElseThrow(() -> new ResourceNotFoundException("Submission", id));
    }

    private void apply(Assignment assignment, AssignmentDtos.Request request) {
        assignment.setTitle(request.title());
        assignment.setDescription(request.description());
        assignment.setDueDate(request.dueDate());
        assignment.setMaxScore(request.maxScore());
    }
}
