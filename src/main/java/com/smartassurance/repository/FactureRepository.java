package com.smartassurance.repository;

import com.smartassurance.entity.Facture;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FactureRepository extends JpaRepository<Facture, Long> {
    boolean existsByReference(String reference);
}
