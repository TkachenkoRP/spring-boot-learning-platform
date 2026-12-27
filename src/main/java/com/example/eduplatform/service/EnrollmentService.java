package com.example.eduplatform.service;

import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.Enrollment;
import com.example.eduplatform.domain.EnrollmentStatus;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.EnrollmentDtos;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.EnrollmentRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Запись студентов на курсы (M:M через сущность Enrollment). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {

    private final EnrollmentRepository enrollments;
    private final EntityLookup lookup;
    private final NotificationService notifications;

    @Transactional
    public EnrollmentDtos.Response enroll(Long courseId, Long userId) {
        Course course = lookup.course(courseId);
        User student = lookup.student(userId);
        if (enrollments.existsByUserIdAndCourseId(userId, courseId)) {
            throw new DuplicateResourceException(
                    "User " + userId + " is already enrolled in course " + courseId);
        }
        Enrollment enrollment = new Enrollment();
        enrollment.setUser(student);
        enrollment.setCourse(course);
        enrollment.setEnrollDate(LocalDate.now());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollments.save(enrollment);
        notifications.notify(course.getTeacher(),
                student.getName() + " enrolled in your course \"" + course.getTitle() + "\"");
        return EnrollmentDtos.Response.from(enrollment);
    }

    @Transactional
    public void unenroll(Long courseId, Long userId) {
        enrollments.delete(find(courseId, userId));
    }

    @Transactional
    public EnrollmentDtos.Response complete(Long courseId, Long userId) {
        Enrollment enrollment = find(courseId, userId);
        enrollment.setStatus(EnrollmentStatus.COMPLETED);
        return EnrollmentDtos.Response.from(enrollment);
    }

    public List<EnrollmentDtos.Response> forUser(Long userId) {
        lookup.user(userId);
        return enrollments.findByUserIdOrderByIdAsc(userId).stream().map(EnrollmentDtos.Response::from).toList();
    }

    public List<EnrollmentDtos.Response> forCourse(Long courseId) {
        lookup.course(courseId);
        return enrollments.findByCourseIdOrderByIdAsc(courseId).stream().map(EnrollmentDtos.Response::from).toList();
    }

    private Enrollment find(Long courseId, Long userId) {
        return enrollments.findByUserIdAndCourseId(userId, courseId).orElseThrow(
                () -> new ResourceNotFoundException(
                        "Enrollment of user " + userId + " in course", courseId));
    }
}
