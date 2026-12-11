package com.piotrgrochowiecki.manager.domain.exception;

public class ModelAlreadyExistsException extends DomainException{

    public ModelAlreadyExistsException(String message) {
        super(message);
    }
}
