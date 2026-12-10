package com.garageflow.exception;

/** A file could not be written or read, for example while exporting a report. */
public class FileOperationException extends GarageFlowException {
    private static final long serialVersionUID = 1L;

    public FileOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
