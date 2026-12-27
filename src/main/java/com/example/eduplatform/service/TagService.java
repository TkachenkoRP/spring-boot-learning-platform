package com.example.eduplatform.service;

import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.Tag;
import com.example.eduplatform.dto.NameDtos;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.TagRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tags;

    @Transactional
    public NameDtos.Response create(NameDtos.Request request) {
        if (tags.existsByNameIgnoreCase(request.name())) {
            throw new DuplicateResourceException("Tag '" + request.name() + "' already exists");
        }
        Tag tag = new Tag();
        tag.setName(request.name());
        return NameDtos.Response.from(tags.save(tag));
    }

    public List<NameDtos.Response> list() {
        return tags.findAllByOrderByNameAsc().stream().map(NameDtos.Response::from).toList();
    }

    public NameDtos.Response get(Long id) {
        return NameDtos.Response.from(find(id));
    }

    @Transactional
    public NameDtos.Response update(Long id, NameDtos.Request request) {
        Tag tag = find(id);
        if (!tag.getName().equalsIgnoreCase(request.name()) && tags.existsByNameIgnoreCase(request.name())) {
            throw new DuplicateResourceException("Tag '" + request.name() + "' already exists");
        }
        tag.setName(request.name());
        return NameDtos.Response.from(tag);
    }

    /** Тег удаляется вместе со связями в course_tag: владеет связью Course, поэтому чистим её вручную. */
    @Transactional
    public void delete(Long id) {
        Tag tag = find(id);
        for (Course course : tag.getCourses()) {
            course.getTags().remove(tag);
        }
        tags.delete(tag);
    }

    private Tag find(Long id) {
        return tags.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tag", id));
    }
}
