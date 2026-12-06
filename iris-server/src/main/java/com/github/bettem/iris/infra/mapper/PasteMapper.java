package com.github.bettem.iris.infra.mapper;

import com.github.bettem.iris.domain.model.Paste;

public interface PasteMapper<T> {

    T toEntity(Paste paste);

    Paste toDomain(T entity);

}
