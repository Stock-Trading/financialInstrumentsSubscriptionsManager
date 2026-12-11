package com.piotrgrochowiecki.manager.domain.service;

import com.piotrgrochowiecki.manager.domain.exception.IllegalModelStateException;
import com.piotrgrochowiecki.manager.domain.model.FinancialInstrumentModel;
import com.piotrgrochowiecki.manager.domain.port.FinancialInstrumentRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;

@Service
@AllArgsConstructor
public class FinancialInstrumentService {

    private final FinancialInstrumentRepository financialInstrumentRepository;

    @Transactional
    public FinancialInstrumentModel update(FinancialInstrumentModel financialInstrumentModel) {
        return Optional.of(financialInstrumentModel)
                .filter(it -> Objects.nonNull(it.getId()))
                .map(financialInstrumentRepository::save)
                .orElseThrow(() -> new IllegalModelStateException("Cannot update Financial Instrument as its id is null"));
    }

}

