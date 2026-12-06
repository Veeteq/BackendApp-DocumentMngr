package com.veeteq.documentmngr.repository;

import com.veeteq.documentmngr.model.DocumentItem;
import com.veeteq.documentmngr.model.DocumentItemId;
import com.veeteq.documentmngr.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentItemRepository extends JpaRepository<DocumentItem, DocumentItemId> {

    boolean existsByExpense_Item(Item item);

    boolean existsByIncome_Item(Item item);
}
