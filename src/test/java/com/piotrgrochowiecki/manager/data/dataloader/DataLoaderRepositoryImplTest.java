package com.piotrgrochowiecki.manager.data.dataloader;

import com.piotrgrochowiecki.manager.domain.component.DataLoaderParametersProvider;
import com.piotrgrochowiecki.manager.domain.exception.DataLoaderAlreadyRegisteredException;
import com.piotrgrochowiecki.manager.domain.model.DataLoaderModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataLoaderRepositoryImplTest {

    @Mock
    private DataLoaderJpaRepository jpaRepository;

    @Mock
    private DataLoaderParametersProvider parametersProvider;

    private final DataLoaderEntityMapper mapper = new DataLoaderEntityMapper();

    private DataLoaderModel newModel(String uuid) {
        return DataLoaderModel.builder()
                .uuid(uuid)
                .lastConnectedOn(Instant.now())
                .active(true)
                .loadStatus(DataLoaderModel.Status.TOO_LOW)
                .build();
    }

    private DataLoaderRepositoryImpl repository() {
        return new DataLoaderRepositoryImpl(jpaRepository, mapper, parametersProvider);
    }

    @Test
    @DisplayName("""
            Given database rejects save because of duplicated uuid,
            when saving data loader,
            then should throw DataLoaderAlreadyRegisteredException
            """)
    void should_throwDataLoaderAlreadyRegisteredExceptionWhenUuidDuplicated() {
        String uuid = UUID.randomUUID().toString();
        SQLException sqlException = new SQLException(
                "ERROR: duplicate key value violates unique constraint\n  Detail: Key (uuid)=(" + uuid + ") already exists.",
                "23505");

        when(jpaRepository.saveAndFlush(any(DataLoaderEntity.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate", sqlException));

        assertThrows(DataLoaderAlreadyRegisteredException.class, () -> repository().save(newModel(uuid)));
    }

    @Test
    @DisplayName("""
            Given database rejects save because of not-null violation,
            when saving data loader,
            then should propagate original DataIntegrityViolationException
            """)
    void should_propagateDataIntegrityViolationExceptionWhenNotNullViolated() {
        SQLException sqlException = new SQLException(
                "ERROR: null value in column \"last_connected_on\" violates not-null constraint", "23502");
        DataIntegrityViolationException original = new DataIntegrityViolationException("not null", sqlException);

        when(jpaRepository.saveAndFlush(any(DataLoaderEntity.class))).thenThrow(original);

        DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class,
                () -> repository().save(newModel(UUID.randomUUID().toString())));

        assertThat(thrown).isSameAs(original);
    }

    @Test
    @DisplayName("""
            Given database rejects save because of unique violation on other column,
            when saving data loader,
            then should propagate original DataIntegrityViolationException
            """)
    void should_propagateDataIntegrityViolationExceptionWhenOtherUniqueViolated() {
        SQLException sqlException = new SQLException(
                "ERROR: duplicate key\n  Detail: Key (id)=(3) already exists.", "23505");
        DataIntegrityViolationException original = new DataIntegrityViolationException("dup id", sqlException);

        when(jpaRepository.saveAndFlush(any(DataLoaderEntity.class))).thenThrow(original);

        DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class,
                () -> repository().save(newModel(UUID.randomUUID().toString())));

        assertThat(thrown).isSameAs(original);
    }

}
