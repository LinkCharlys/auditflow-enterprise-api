package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.ChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {
}