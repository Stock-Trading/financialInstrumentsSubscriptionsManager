package com.piotrgrochowiecki.manager.domain.usecase;

import com.piotrgrochowiecki.manager.domain.exception.DataLoaderAlreadyRegisteredException;
import com.piotrgrochowiecki.manager.domain.exception.InvalidDataLoaderUuidException;
import com.piotrgrochowiecki.manager.domain.model.DataLoaderModel;
import com.piotrgrochowiecki.manager.domain.port.DataLoaderRepository;
import com.piotrgrochowiecki.manager.domain.service.TimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RegisterDataLoaderUseCase {

    private final DataLoaderRepository dataLoaderRepository;
    private final TimeService timeService;

    @Transactional
    public DataLoaderModel register(String dataLoaderUuid) {
        if (dataLoaderUuid == null || dataLoaderUuid.isBlank()) {
            throw new InvalidDataLoaderUuidException("Data loader uuid must not be blank");
        }
        if (dataLoaderRepository.existsByUuid(dataLoaderUuid)) {
            throw new DataLoaderAlreadyRegisteredException(dataLoaderUuid);
        }
        DataLoaderModel dataLoaderModel = DataLoaderModel.builder()
                .uuid(dataLoaderUuid)
                .lastConnectedOn(timeService.getInstantUTC())
                .active(true)
                .loadStatus(DataLoaderModel.Status.TOO_LOW)
                .build();
        return dataLoaderRepository.save(dataLoaderModel);
    }

}
