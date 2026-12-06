package com.veeteq.documentmngr.service;

import com.veeteq.documentmngr.DocumentMngrApp;
import com.veeteq.documentmngr.exception.ConflictException;
import com.veeteq.documentmngr.model.Category;
import com.veeteq.documentmngr.model.Item;
import com.veeteq.documentmngr.repository.CategoryRepository;
import com.veeteq.documentmngr.repository.DocumentItemRepository;
import com.veeteq.documentmngr.repository.ItemRepository;
import com.veeteq.documentmngr.rest.dto.ItemRequestDto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(classes = DocumentMngrApp.class)
@ActiveProfiles("test")
public class ItemServiceTransactionTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private CategoryRepository categoryRepository;

    @MockitoSpyBean
    private ItemRepository itemRepository;

    @MockitoSpyBean
    private DocumentItemRepository  documentItemRepository;

    private Category category;
    private Item item;

    @BeforeEach
    void setUp() {
        category = categoryRepository.findAll().getFirst();
        item = itemRepository.save(Item.builder()
                .withId(123L)
                .withName("Tx boundary item")
                .withCategory(category)
                .build());
    }

    @AfterEach
    void tearDown() {
        itemRepository.findById(item.getId()).ifPresent(itemRepository::delete);
    }

    @Test
    void deleteById_checksAndDeletesInOneTransaction() {
        var names = new ArrayList<String>();
        doAnswer(recordingTransactionName(names)).when(documentItemRepository).existsByExpense_Item(any(Item.class));
        doAnswer(recordingTransactionName(names)).when(documentItemRepository).existsByIncome_Item(any(Item.class));
        doAnswer(recordingTransactionName(names)).when(itemRepository).delete(any(Item.class));

        itemService.deleteById(item.getId());

        assertThat(names).hasSize(3).allSatisfy(name -> assertThat(name).endsWith("ItemServiceImpl.deleteById"));
    }

    @Test
    void updateItem_readsAndSavesInOneTransaction() {
        var names = new ArrayList<String>();
        doAnswer(recordingTransactionName(names)).when(itemRepository).findById(any());
        doAnswer(recordingTransactionName(names)).when(itemRepository).save(any());
        var request = new ItemRequestDto()
                .itemName("Tx boundary item (changed)")
                .categoryId(category.getId());

        itemService.updateItem(item.getId(), request);

        assertThat(names).hasSize(2).allSatisfy(name -> assertThat(name).endsWith("ItemServiceImpl.updateItem"));
    }

    @Test
    void deleteById_throwsConflict_whenItemBecomesReferencedAfterTheCheck() {
        // an item that really is referenced (sample data), found with the real count
        var referenced = itemRepository.findAll().stream()
                .filter(candidate -> documentItemRepository.existsByExpense_Item(candidate))
                .findFirst()
                .orElseThrow();

        // the race: the check sees no references, while the foreign key still has them
        doReturn(false).when(documentItemRepository).existsByExpense_Item(any());
        doReturn(false).when(documentItemRepository).existsByIncome_Item(any());

        assertThatThrownBy(() -> itemService.deleteById(referenced.getId()))
                .isInstanceOf(ConflictException.class);

        assertThat(itemRepository.findById(referenced.getId())).isPresent();   // rolled back, still there
        verify(itemRepository).delete(any(Item.class));
    }

    @Test
    void deleteById_throwsConflict_whenItemIsReferencedOnlyByIncome() {
        var incomeOnly = itemRepository.findAll().stream()
                .filter(candidate -> documentItemRepository.existsByIncome_Item(candidate))
                .filter(candidate -> !documentItemRepository.existsByExpense_Item(candidate))
                .findFirst()
                .orElseThrow();

        assertThatThrownBy(() -> itemService.deleteById(incomeOnly.getId()))
                .isInstanceOf(ConflictException.class);

        verify(itemRepository, never()).delete(any(Item.class));                       // stopped by the explicit check
        assertThat(itemRepository.findById(incomeOnly.getId())).isPresent();
    }

    private static Answer<Object> recordingTransactionName(List<String> names) {
        return invocation -> {
            names.add(TransactionSynchronizationManager.getCurrentTransactionName());
            var defaultAnswer = Mockito.mockingDetails(invocation.getMock())
                    .getMockCreationSettings()
                    .getDefaultAnswer();                 // Spring's delegation to the real repository
            return defaultAnswer.answer(invocation);
        };
    }
}
