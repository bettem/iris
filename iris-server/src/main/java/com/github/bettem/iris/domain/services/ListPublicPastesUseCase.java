package com.github.bettem.iris.domain.services;

import com.github.bettem.iris.domain.model.PasteSummary;

import java.util.List;

public interface ListPublicPastesUseCase {

    int DEFAULT_LIMIT = 50;
    int MAX_LIMIT = 100;
    int MAX_QUERY_LENGTH = 100;

    List<PasteSummary> execute(String query, int limit);

}
