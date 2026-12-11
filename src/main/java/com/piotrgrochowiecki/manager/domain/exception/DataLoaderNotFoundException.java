package com.piotrgrochowiecki.manager.domain.exception;

public class DataLoaderNotFoundException extends DomainException {

    public DataLoaderNotFoundException(String dataLoaderUuid) {
        super("No data loader found with uuid " + dataLoaderUuid);
    }

}
