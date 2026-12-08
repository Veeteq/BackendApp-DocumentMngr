package com.veeteq.documentmngr.service.jpa;

import static com.veeteq.documentmngr.repository.ItemSpecifications.hasCategory;
import static com.veeteq.documentmngr.repository.ItemSpecifications.nameContains;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.veeteq.documentmngr.exception.ConflictException;
import com.veeteq.documentmngr.exception.NotFoundException;
import com.veeteq.documentmngr.mapper.ItemMapper;
import com.veeteq.documentmngr.model.Item;
import com.veeteq.documentmngr.repository.CategoryRepository;
import com.veeteq.documentmngr.repository.DocumentItemRepository;
import com.veeteq.documentmngr.repository.ItemRepository;
import com.veeteq.documentmngr.rest.dto.ItemDto;
import com.veeteq.documentmngr.rest.dto.ItemRequestDto;
import com.veeteq.documentmngr.rest.dto.ItemsResponseDto;
import com.veeteq.documentmngr.service.ItemService;

@Service
public class ItemServiceImpl implements ItemService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ItemServiceImpl.class);
    private static final String ITEM_REFERENCED = "Item is referenced by Document items";

    private final ItemRepository itemRepository;
    private final CategoryRepository categoryRepository;
    private final DocumentItemRepository documentItemRepository;
    private final ItemMapper itemMapper;

    @Autowired
    public ItemServiceImpl(ItemRepository itemRepository, CategoryRepository categoryRepository, DocumentItemRepository documentItemRepository, ItemMapper itemMapper) {
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
        this.documentItemRepository = documentItemRepository;
        this.itemMapper = itemMapper;
    }

    @Override
    public List<ItemDto> getItems() {
        var result = itemRepository.findAll();
        return result.stream().map(itemMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public ItemsResponseDto getItems(Pageable pageable) {
        var result = itemRepository.findAll(pageable);
        return itemMapper.toDto(result);
    }

    @Override
    public List<ItemDto> searchItemsByNameOrCategory(String name, String categoryName) {
        if (!StringUtils.hasText(name) && !StringUtils.hasText(categoryName)) throw new IllegalArgumentException("At least one search parameter is required");

        Specification<Item> specification = Specification.unrestricted();
        if (StringUtils.hasText(name)) {
            specification = specification.and(nameContains(name));
        }

        if (StringUtils.hasText(categoryName)) {
            var category = categoryRepository
                    .findByNameIgnoreCase(categoryName)
                    .orElseThrow(() -> new NotFoundException("Category '%s' not found".formatted(categoryName)
                    ));
            specification = specification.and(hasCategory(category.getId()));
        }

        List<Item> result = itemRepository.findAll(specification);

        return StreamSupport.stream(result.spliterator(), false)
                .map(itemMapper::toDto)
                .collect(Collectors.toList());
    }

    public ItemsResponseDto getItemsWithPattern(String pattern, Pageable pageable) {
        var result = itemRepository.findByNameContainingIgnoreCase(pattern, pageable);
        return itemMapper.toDto(result);
    }

    @Override
    public ItemDto getItemById(Long id) {
        var result = itemRepository.findById(id);
        return result.map(itemMapper::toDto)
                .orElseThrow(NotFoundException::new);
    }

    @Override
    @Transactional
    public ItemDto save(ItemRequestDto dto) {
        var category = categoryRepository.getReferenceById(dto.getCategoryId());
        var item = itemMapper.toEntity(dto, category);
        var savedItem = itemRepository.save(item);
        return itemMapper.toDto(savedItem);
    }

    @Override
    @Transactional
    public ItemDto updateItem(Long id, ItemRequestDto dto) {
        var category = categoryRepository.getReferenceById(dto.getCategoryId());
        return itemRepository.findById(id)
                .map(item -> {
                    var updated = itemMapper.updateWith(dto, item, category);
                    var savedItem = itemRepository.save(updated);
                    return itemMapper.toDto(savedItem);
                }).orElseThrow(NotFoundException::new);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        var item = itemRepository.findById(id).orElseThrow(() -> new NotFoundException("Item not found"));
        if (isReferenced(item)) throw new ConflictException(ITEM_REFERENCED);

        itemRepository.delete(item);
        try {
            itemRepository.flush();                       // force the DELETE now, inside the method
        } catch (DataIntegrityViolationException e) {
            LOGGER.error(e.getMostSpecificCause().getMessage());
            throw new ConflictException(ITEM_REFERENCED);
        }
    }

    private boolean isReferenced(Item item) {
        return documentItemRepository.existsByExpense_Item(item) ||
               documentItemRepository.existsByIncome_Item(item);
    }
}
