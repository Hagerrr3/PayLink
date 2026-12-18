package com.paylink.paylink.FeesAndCommissions.exception;


    /** Thrown when a fee request contains invalid or incomplete data. */
    public class InvalidFeeRequestException extends IllegalArgumentException {
        public InvalidFeeRequestException(String message) {
            super(message);
        }
    }


