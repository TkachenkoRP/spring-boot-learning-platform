package com.example.eduplatform.service;

import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.Tag;
import com.example.eduplatform.dto.CourseDtos;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.CourseRepository;
import com.example.eduplatform.repository.TagRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Управление курсами. DTO собираются ВНУТРИ транзакции: после выхода из метода сессия закрыта
 * (open-in-view отключён), и ленивые коллекции были бы недоступны.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courses;
    private final TagRepository tags;
    private final EntityLookup lookup;

    @Transactional
    public CourseDtos.Summary create(CourseDtos.Request request) {
        Course course = new Course();
        apply(course, request);
        return CourseDtos.Summary.from(courses.save(course));
    }

    public List<CourseDtos.Summary> list(Long categoryId, Long teacherId, Long tagId) {
        List<Course> found;
        if (tagId != null) {
            found = courses.findByTagsIdOrderByIdAsc(tagId);
        } else if (categoryId != null) {
            found = courses.findByCategoryIdOrderByIdAsc(categoryId);
        } else if (teacherId != null) {
            found = courses.findByTeacherIdOrderByIdAsc(teacherId);
        } else {
            found = courses.findAllByOrderByIdAsc();
        }
        return found.stream()
                .filter(c -> categoryId == null
                        || (c.getCategory() != null && categoryId.equals(c.getCategory().getId())))
                .filter(c -> teacherId == null || teacherId.equals(c.getTeacher().getId()))
                .map(CourseDtos.Summary::from)
                .toList();
    }

    /** Полная структура курса: категория, преподаватель, теги, модули и уроки. */
    public CourseDtos.Details get(Long id) {
        Course course = courses.findDetailedById(id).orElseThrow(() -> new ResourceNotFoundException("Course", id));
        return CourseDtos.Details.from(course);
    }

    @Transactional
    public CourseDtos.Summary update(Long id, CourseDtos.Request request) {
        Course course = lookup.course(id);
        apply(course, request);
        return CourseDtos.Summary.from(course);
    }

    /** Каскадно удаляет модули, уроки, задания, решения, тесты, записи и отзывы. */
    @Transactional
    public void delete(Long id) {
        courses.delete(lookup.course(id));
    }

    private void apply(Course course, CourseDtos.Request request) {
        course.setTitle(request.title());
        course.setDescription(request.description());
        course.setDuration(request.duration());
        course.setStartDate(request.startDate());
        course.setCategory(lookup.category(request.categoryId()));
        course.setTeacher(lookup.teacher(request.teacherId()));
        course.setTags(resolveTags(request.tagIds()));
    }

    private Set<Tag> resolveTags(Set<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Tag> found = tags.findAllById(tagIds);
        if (found.size() != tagIds.size()) {
            Set<Long> existing = new HashSet<>();
            found.forEach(t -> existing.add(t.getId()));
            Long missing = tagIds.stream().filter(id -> !existing.contains(id)).findFirst().orElse(null);
            throw new ResourceNotFoundException("Tag", missing);
        }
        return new HashSet<>(found);
    }
}
