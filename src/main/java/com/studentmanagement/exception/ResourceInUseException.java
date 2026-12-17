package com.studentmanagement.exception;

public class ResourceInUseException extends RuntimeException {

    public ResourceInUseException(String resourceName, Object id, String usedBy) {
        super(String.format("%s %s is in use by %s and cannot be deleted", resourceName, id, usedBy));
    }
}
