package com.example.eduplatform.service;

import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.CourseReview;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.ReviewDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.CourseReviewRepository;
import com.example.eduplatform.repository.EnrollmentRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final CourseReviewRepository reviews;
    private final EnrollmentRepository enrollments;
    private final EntityLookup lookup;

    @Transactional
    public ReviewDtos.Response create(Long courseId, ReviewDtos.Request request) {
        Course course = lookup.course(courseId);
        User student = lookup.student(request.studentId());
        if (!enrollments.existsByUserIdAndCourseId(student.getId(), courseId)) {
            throw new BusinessRuleException("Only enrolled students can review the course");
        }
        if (reviews.existsByCourseIdAndStudentId(courseId, student.getId())) {
            throw new DuplicateResourceException("Student " + student.getId() + " has already reviewed this course");
        }
        CourseReview review = new CourseReview();
        review.setCourse(course);
        review.setStudent(student);
        review.setRating(request.rating());
        review.setComment(request.comment());
        review.setCreatedAt(LocalDateTime.now());
        return ReviewDtos.Response.from(reviews.save(review));
    }

    public ReviewDtos.CourseReviews forCourse(Long courseId) {
        lookup.course(courseId);
        List<ReviewDtos.Response> list = reviews.findByCourseIdOrderByIdDesc(courseId).stream()
                .map(ReviewDtos.Response::from)
                .toList();
        Double average = reviews.averageRating(courseId);
        double rounded = average == null ? 0 : Math.round(average * 10) / 10.0;
        return new ReviewDtos.CourseReviews(list.isEmpty() ? null : rounded, list.size(), list);
    }

    @Transactional
    public void delete(Long reviewId) {
        CourseReview review = reviews.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", reviewId));
        reviews.delete(review);
    }
}
