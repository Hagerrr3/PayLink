package com.paylink.paylink.BillerIntegration;

public class NetCoAdapter extends BillerAdapter implements BatchPaymentProvider {

    @Override
    public void submitBatch(String file) {
        throw new UnsupportedOperationException("not implemented yet");
    }
 
    @Override
    public String getBillerCode() {
        return "NETCO";
    }
}