package com.veeteq.documentmngr.bootstrap;

import com.veeteq.documentmngr.model.*;
import com.veeteq.documentmngr.repository.*;
import com.veeteq.documentmngr.repository.idgenerator.EntityIdMapping;
import com.veeteq.documentmngr.repository.idgenerator.EntityIdProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Map;

import static com.veeteq.documentmngr.repository.idgenerator.EntityIdMapping.*;

@Component
@Profile("test")
public class DataLoader implements CommandLineRunner {

    private final AccountRepository accountRepository;
    private final ItemRepository itemRepository;
    private final DocumentRepository documentRepository;
    private final EntityIdProvider entityIdProvider;

    public DataLoader(AccountRepository accountRepository, ItemRepository itemRepository, DocumentRepository documentRepository, EntityIdProvider entityIdProvider) {
        this.accountRepository = accountRepository;
        this.itemRepository = itemRepository;
        this.documentRepository = documentRepository;
        this.entityIdProvider = entityIdProvider;
    }

    @Override
    public void run(String... args) {
        loadAccounts();
        loadItems();
        loadDocuments();
    }

    @Transactional
    private void loadAccounts() {
        var list = List.of(
                Account.builder().withId(nextId(ACCOUNT)).withName("ABC").withDescription("ABC Description").withCurrency(Currency.getInstance("PLN")).withImageUrl("https://image.com/abc.png").withDefaultPaymentMethod(PaymentMethod.CASH).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("BCD").withDescription("BCD Description").withCurrency(Currency.getInstance("EUR")).withImageUrl("https://image.com/bcd.png").withDefaultPaymentMethod(PaymentMethod.CREDITCARD).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("CDE").withDescription("CDE Description").withCurrency(Currency.getInstance("CZK")).withImageUrl("https://image.com/cde.png").withDefaultPaymentMethod(PaymentMethod.DEBITCARD).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("DEF").withDescription("DEF Description").withCurrency(Currency.getInstance("USD")).withImageUrl("https://image.com/def.png").withDefaultPaymentMethod(PaymentMethod.BANKTRANSFER).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("EFG").withDescription("EFG Description").withCurrency(Currency.getInstance("GBP")).withImageUrl("https://image.com/efg.png").withDefaultPaymentMethod(PaymentMethod.CASH).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("FGH").withDescription("FGH Description").withCurrency(Currency.getInstance("HRK")).withImageUrl("https://image.com/fgh.png").withDefaultPaymentMethod(PaymentMethod.CREDITCARD).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("GHI").withDescription("GHI Description").withCurrency(Currency.getInstance("HUF")).withImageUrl("https://image.com/ghi.png").withDefaultPaymentMethod(PaymentMethod.DEBITCARD).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("HIJ").withDescription("HIJ Description").withCurrency(Currency.getInstance("BAM")).withImageUrl("https://image.com/hij.png").withDefaultPaymentMethod(PaymentMethod.BANKTRANSFER).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("IJK").withDescription("IJK Description").withCurrency(Currency.getInstance("RON")).withImageUrl("https://image.com/ijk.png").withDefaultPaymentMethod(PaymentMethod.CASH).build(),
                Account.builder().withId(nextId(ACCOUNT)).withName("JKL").withDescription("JKL Description").withCurrency(Currency.getInstance("CAD")).withImageUrl("https://image.com/jkl.png").withDefaultPaymentMethod(PaymentMethod.BANKTRANSFER).build()
        );
        accountRepository.saveAll(list);
    }

    private void loadItems() {
        Map<Long, Category> categories = Map.of(
                1L, Category.builder().withId(nextId(CATEGORY)).withName("CAT_01").withCategoryType(CategoryType.Exp).build(),
                2L, Category.builder().withId(nextId(CATEGORY)).withName("CAT_02").withCategoryType(CategoryType.Exp).build(),
                3L, Category.builder().withId(nextId(CATEGORY)).withName("CAT_03").withCategoryType(CategoryType.Inc).build(),
                4L, Category.builder().withId(nextId(CATEGORY)).withName("CAT_04").withCategoryType(CategoryType.Inc).build(),
                5L, Category.builder().withId(nextId(CATEGORY)).withName("CAT_05").withCategoryType(CategoryType.Both).build()
        );

        var list = List.of(
                Item.builder().withId(0L).withName("TRANSFER").withCategory(categories.get(5L)).build(),

                Item.builder().withId(nextId(ITEM)).withName("Item_01").withCategory(categories.get(1L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_02").withCategory(categories.get(2L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_03").withCategory(categories.get(3L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_04").withCategory(categories.get(4L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_05").withCategory(categories.get(5L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_06").withCategory(categories.get(1L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_07").withCategory(categories.get(2L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_08").withCategory(categories.get(3L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_09").withCategory(categories.get(4L)).build(),
                Item.builder().withId(nextId(ITEM)).withName("Item_10").withCategory(categories.get(5L)).build()
        );
        itemRepository.saveAll(list);
    }

    private void loadDocuments() {
        var document1 = createExpense();
        documentRepository.save(document1);
        var document2 = createTransfer();
        documentRepository.save(document2);
        var document3 = createIncome();
        documentRepository.save(document3);
    }

    private Document createExpense() {
        var accRef = accountRepository.getReferenceById(3L);
        var document = Document.builder()
                .withDocumentDate(LocalDate.now())
                .withDocumentType(DocumentType.INVOICE)
                .withDocumentName("Car insurance")
                .withDocumentDescription("January invoice for Car Insurance, 1st installment")
                .withInvoiceNumber("CAR/INS/2025/17900")
                .withPaymentMethod(PaymentMethod.BANKTRANSFER)
                .withAccount(accRef)
                .withCurrencyCode(Currency.getInstance("PLN").getCurrencyCode())
                .withExchangeRate(BigDecimal.ONE)
                .withCounterpartyId(1L)
                .build();
        document.addToDocumentItems(
                DocumentItem.builder()
                        .withDocument(document)
                        .withDocumentItemType(DocumentItemType.EXP)
                        .withItem(itemRepository.getReferenceById(2L))
                        .withItemQuantity(BigDecimal.ONE)
                        .withItemPrice(BigDecimal.TWO)
                        .withItemComment("Personal Liability")
                        .build()
        );
        return document;
    }

    @Transactional
    private Document createTransfer() {
        var sourceAccount = accountRepository.findById(4L).orElseThrow();
        var targetAccount = accountRepository.findById(5L).orElseThrow();

        var document = Document.builder()
                .withDocumentDate(LocalDate.now().minusDays(1))
                .withDocumentType(DocumentType.TRANSFER)
                .withPaymentMethod(PaymentMethod.BANKTRANSFER)
                .withAccount(sourceAccount)
                .withTargetAccount(targetAccount)
                .withCurrencyCode(targetAccount.getCurrency().getCurrencyCode())
                .withExchangeRate(BigDecimal.TEN)
                .withTransferAmount(BigDecimal.valueOf(99.99))
                .withTransferItem(itemRepository.findById(10L).orElseThrow())
                .build();
        return document;
    }

    private Document createIncome() {
        var accRef = accountRepository.getReferenceById(6L);

        var document = Document.builder()
                .withDocumentDate(LocalDate.now())
                .withDocumentType(DocumentType.NOTE)
                .withDocumentName("Monthly salary")
                .withDocumentDescription("Salary for November 2026")
                .withPaymentMethod(PaymentMethod.BANKTRANSFER)
                .withAccount(accRef)
                .withCurrencyCode(Currency.getInstance("PLN").getCurrencyCode())
                .withExchangeRate(BigDecimal.ONE)
                .withCounterpartyId(null) //Explicitly leave it empty
                .build();

        document.addToDocumentItems(
                DocumentItem.builder()
                        .withDocument(document)
                        .withDocumentItemType(DocumentItemType.INC)
                        .withItem(itemRepository.getReferenceById(3L))
                        .withItemQuantity(BigDecimal.ONE)
                        .withItemPrice(new BigDecimal("12500.00"))
                        .withItemComment("November salary")
                        .build()
        );
        return document;
    }

    private Long nextId(EntityIdMapping entityIdMapping) {
        var id = entityIdProvider.getNextId(entityIdMapping);
        return id;
    }
}
