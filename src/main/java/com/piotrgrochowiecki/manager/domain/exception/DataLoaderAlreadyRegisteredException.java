package com.piotrgrochowiecki.manager.domain.exception;

public class DataLoaderAlreadyRegisteredException extends ModelAlreadyExistsException {

    public DataLoaderAlreadyRegisteredException(String dataLoaderUuid) {
        super("Data loader with uuid " + dataLoaderUuid + " has already been registered");
    }

    public DataLoaderAlreadyRegisteredException(String dataLoaderUuid, Throwable cause) {
        this(dataLoaderUuid);
        initCause(cause);
    }

}
