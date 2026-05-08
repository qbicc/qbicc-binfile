package org.qbicc.binfile;

import java.io.IOException;

/**
 * Thrown when an object file cannot be parsed because the data is not in a
 * recognized format or is malformed.
 */
public class BinaryFileFormatException extends IOException {
    private static final long serialVersionUID = 1L;

    /**
     * Construct a new exception with no message.
     */
    public BinaryFileFormatException() {
    }

    /**
     * Construct a new exception with the given message.
     *
     * @param message the detail message
     */
    public BinaryFileFormatException(String message) {
        super(message);
    }

    /**
     * Construct a new exception with the given message and cause.
     *
     * @param message the detail message
     * @param cause the cause
     */
    public BinaryFileFormatException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Construct a new exception with the given cause.
     *
     * @param cause the cause
     */
    public BinaryFileFormatException(Throwable cause) {
        super(cause);
    }
}
