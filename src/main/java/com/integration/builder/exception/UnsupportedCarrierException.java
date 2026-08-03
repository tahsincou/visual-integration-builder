package com.integration.builder.exception;

public class UnsupportedCarrierException extends RuntimeException {

    private static final long serialVersionUID = 1L;

	public UnsupportedCarrierException(String carrierCode) {
        super("No published integration found for carrier: " + carrierCode);
    }
}