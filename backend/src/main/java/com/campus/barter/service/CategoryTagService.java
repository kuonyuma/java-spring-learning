package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.dto.AdminDtos.SaveCategoryRequest;
import com.campus.barter.dto.AdminDtos.SaveTagRequest;
import com.campus.barter.dto.ItemDtos.CategoryResponse;
import com.campus.barter.dto.ItemDtos.TagResponse;
import com.campus.barter.entity.Category;
import com.campus.barter.entity.Tag;
import com.campus.barter.repository.CategoryRepository;
import com.campus.barter.repository.ItemRepository;
import com.campus.barter.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryTagService {

    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final ItemRepository itemRepository;

    public CategoryTagService(
            CategoryRepository categoryRepository,
            TagRepository tagRepository,
            ItemRepository itemRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.itemRepository = itemRepository;
    }

    public List<CategoryResponse> listEnabledCategories() {
        return categoryRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(this::toCategory)
                .toList();
    }

    public List<CategoryResponse> listAllCategories() {
        return categoryRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(this::toCategory)
                .toList();
    }

    @Transactional
    public CategoryResponse saveCategory(Long id, SaveCategoryRequest req) {
        String name = req.name().trim();
        Category category;
        if (id == null) {
            if (categoryRepository.existsByName(name)) {
                throw new BusinessException("分类名称已存在：" + name);
            }
            category = new Category();
        } else {
            category = categoryRepository.findById(id)
                    .orElseThrow(() -> new BusinessException(404, "分类不存在"));
            categoryRepository.findByName(name).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new BusinessException("分类名称已被占用：" + name);
                }
            });
        }
        category.setName(name);
        category.setIcon(req.icon());
        category.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
        category.setEnabled(req.enabled() == null || req.enabled());
        return toCategory(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new BusinessException(404, "分类不存在");
        }
        if (itemRepository.countByCategoryIdAndDeletedFalse(id) > 0) {
            throw new BusinessException("该分类下仍有物品，无法直接删除，建议改为停用");
        }
        categoryRepository.deleteById(id);
    }

    public List<TagResponse> listEnabledTags(Long categoryId) {
        List<Tag> tags = categoryId == null
                ? tagRepository.findByEnabledTrueOrderBySortOrderAscIdAsc()
                : tagRepository.findByEnabledTrueAndCategoryIdOrderBySortOrderAscIdAsc(categoryId);
        return tags.stream().map(this::toTag).toList();
    }

    public List<TagResponse> listAllTags() {
        return tagRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(this::toTag)
                .toList();
    }

    @Transactional
    public TagResponse saveTag(Long id, SaveTagRequest req) {
        String name = req.name().trim();
        Tag tag;
        if (id == null) {
            if (tagRepository.existsByName(name)) {
                throw new BusinessException("标签名称已存在：" + name);
            }
            tag = new Tag();
        } else {
            tag = tagRepository.findById(id)
                    .orElseThrow(() -> new BusinessException(404, "标签不存在"));
            tagRepository.findByName(name).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new BusinessException("标签名称已被占用：" + name);
                }
            });
        }
        tag.setName(name);
        tag.setCategoryId(req.categoryId());
        tag.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
        tag.setEnabled(req.enabled() == null || req.enabled());
        return toTag(tagRepository.save(tag));
    }

    @Transactional
    public void deleteTag(Long id) {
        if (!tagRepository.existsById(id)) {
            throw new BusinessException(404, "标签不存在");
        }
        tagRepository.deleteById(id);
    }

    @Transactional
    public Tag findOrCreateTagByName(String rawName, Long categoryId) {
        String name = rawName.trim();
        return tagRepository.findByName(name).orElseGet(() -> {
            Tag tag = new Tag();
            tag.setName(name);
            tag.setCategoryId(categoryId);
            tag.setSortOrder(99);
            tag.setEnabled(true);
            return tagRepository.save(tag);
        });
    }

    public CategoryResponse toCategory(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getIcon(), c.getSortOrder(), c.getEnabled());
    }

    public TagResponse toTag(Tag t) {
        return new TagResponse(t.getId(), t.getName(), t.getCategoryId(), t.getSortOrder(), t.getEnabled());
    }
}
