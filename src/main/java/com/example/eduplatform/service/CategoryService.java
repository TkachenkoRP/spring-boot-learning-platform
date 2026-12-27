package com.example.eduplatform.service;

import com.example.eduplatform.domain.Category;
import com.example.eduplatform.dto.NameDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.repository.CategoryRepository;
import com.example.eduplatform.repository.CourseRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categories;
    private final CourseRepository courses;
    private final EntityLookup lookup;

    @Transactional
    public NameDtos.Response create(NameDtos.Request request) {
        if (categories.existsByNameIgnoreCase(request.name())) {
            throw new DuplicateResourceException("Category '" + request.name() + "' already exists");
        }
        Category category = new Category();
        category.setName(request.name());
        return NameDtos.Response.from(categories.save(category));
    }

    public List<NameDtos.Response> list() {
        return categories.findAllByOrderByNameAsc().stream().map(NameDtos.Response::from).toList();
    }

    public NameDtos.Response get(Long id) {
        return NameDtos.Response.from(lookup.category(id));
    }

    @Transactional
    public NameDtos.Response update(Long id, NameDtos.Request request) {
        Category category = lookup.category(id);
        if (!category.getName().equalsIgnoreCase(request.name()) && categories.existsByNameIgnoreCase(request.name())) {
            throw new DuplicateResourceException("Category '" + request.name() + "' already exists");
        }
        category.setName(request.name());
        return NameDtos.Response.from(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = lookup.category(id);
        if (courses.existsByCategoryId(id)) {
            throw new BusinessRuleException("Category " + id + " still contains courses");
        }
        categories.delete(category);
    }
}
