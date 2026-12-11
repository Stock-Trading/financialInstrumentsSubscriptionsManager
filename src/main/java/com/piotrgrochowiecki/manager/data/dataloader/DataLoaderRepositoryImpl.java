package com.piotrgrochowiecki.manager.data.dataloader;

import com.piotrgrochowiecki.manager.domain.component.DataLoaderParametersProvider;
import com.piotrgrochowiecki.manager.domain.exception.DataLoaderAlreadyRegisteredException;
import com.piotrgrochowiecki.manager.domain.exception.DataLoaderNotFoundException;
import com.piotrgrochowiecki.manager.domain.model.DataLoaderModel;
import com.piotrgrochowiecki.manager.domain.port.DataLoaderRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@Log4j2
class DataLoaderRepositoryImpl implements DataLoaderRepository {

    private static final String UNIQUE_VIOLATION_SQL_STATE = "23505";

    private final DataLoaderJpaRepository jpaRepository;
    private final DataLoaderEntityMapper mapper;
    private final DataLoaderParametersProvider parametersProvider;
    private int limit;

    @PostConstruct
    void initialize() {
        limit = parametersProvider.getNumberOfDataLoadersHandledByManagerInOneCycle();
    }

    @Override
    @Transactional
    public DataLoaderModel save(DataLoaderModel dataLoaderModel) {
        DataLoaderEntity entityToBeSaved = mapper.mapToDataLoaderEntity(dataLoaderModel);
        DataLoaderEntity savedEntity;
        try {
            savedEntity = jpaRepository.saveAndFlush(entityToBeSaved);
        } catch (DataIntegrityViolationException e) {
            if (isUuidUniqueViolation(e)) {
                throw new DataLoaderAlreadyRegisteredException(dataLoaderModel.getUuid(), e);
            }
            throw e;
        }
        log.info("Saved data loader entity {}", savedEntity);
        return mapper.mapToDataLoaderModel(savedEntity);
    }

    @Override
    public DataLoaderModel findByUuid(String dataLoaderUUID) {
        Optional<DataLoaderEntity> dataLoaderEntityOptional = jpaRepository.findByUuid(dataLoaderUUID);
        return mapper.mapToDataLoaderModel(dataLoaderEntityOptional.orElseThrow(
                () -> new DataLoaderNotFoundException(dataLoaderUUID))
        );
    }

    @Override
    public Collection<DataLoaderModel> findActiveDataLoadersWithTooLowOrNullLoadStatus() {
        Sort sort = mapper.mapToSort(DataLoaderRepository.OrderBy.LAST_CONNECTED_ON_ASC);
        Pageable pageable = PageRequest.of(0, limit, sort);
        List<String> allowedStatuses = List.of(
                DataLoaderModel.Status.TOO_LOW.getDbValue()
        );
        return jpaRepository.findActiveDataLoadersWithAllowedStatuses(allowedStatuses, pageable)
                .stream()
                .map(mapper::mapToDataLoaderModel)
                .toList();
    }

    @Override
    public List<DataLoaderModel> findActiveDataLoaders() {
        Sort sort = mapper.mapToSort(DataLoaderRepository.OrderBy.LAST_LOAD_STATUS_UPDATE_ASC);
        Pageable pageable = PageRequest.of(0, limit, sort);
        return jpaRepository.findByActiveStatus(true, pageable)
                .stream()
                .map(mapper::mapToDataLoaderModel)
                .toList();
    }

    @Override
    public List<DataLoaderModel> findInactiveDataLoaders() {
        Sort sort = mapper.mapToSort(DataLoaderRepository.OrderBy.LAST_LOAD_STATUS_UPDATE_ASC);
        Pageable pageable = PageRequest.of(0, limit, sort);
        return jpaRepository.findByActiveStatus(false, pageable)
                .stream()
                .map(mapper::mapToDataLoaderModel)
                .toList();
    }

    /**
     * Sets <i>Active</i> flag to <b>false</b> and <i>LoadStatus</i> to <b>null</b> of DataLoaders that are active (=true),
     * but they have not connected to the service in specified threshold.
     *
     * @param lastConnectedOn Instant of last time when Data Loader connected to the service
     * @return number of updated rows
     */
    @Override
    public Integer setActiveToFalseAndLoadStatusToNullOfInactiveDataLoaders(Instant lastConnectedOn) {
        return jpaRepository.setActiveToFalseAndLoadStatusToNullOfInactiveDataLoaders(lastConnectedOn);
    }

    @Override
    public Collection<Long> findIdOfDataLoadersWithTooHighLoadStatusAndActiveFlagSetToTrue() {
        Sort sort = mapper.mapToSort(DataLoaderRepository.OrderBy.LAST_INSTANT_OF_FINANCIAL_INSTRUMENTS_ASSIGNMENT_ASC);
        Pageable pageable = PageRequest.of(0, limit, sort);
        String loadStatusStr = DataLoaderModel.Status.TOO_HIGH.getDbValue();
        boolean active = true;
        return jpaRepository.findIdByLoadStatusAndActive(loadStatusStr,
                        active,
                        pageable)
                .stream()
                .toList();
    }

    @Override
    public boolean existsByUuid(String dataLoaderUUUID) {
        return jpaRepository.existsByUuid(dataLoaderUUUID);
    }

    private static boolean isUuidUniqueViolation(DataIntegrityViolationException e) {
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && UNIQUE_VIOLATION_SQL_STATE.equals(sqlException.getSQLState())
                    && sqlException.getMessage() != null
                    && sqlException.getMessage().contains("Key (uuid)=")) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return false;
    }

}
