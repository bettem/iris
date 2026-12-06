package com.github.bettem.iris.domain.repository;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.model.Paste;

import java.util.Optional;

public interface PasteRepository {

    Optional<Paste> findById(PasteId id);

    Optional<Paste> findByName(String name);

    void save(Paste paste);

    int count();
}
