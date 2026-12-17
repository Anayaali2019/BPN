package com.crownprodcutions.bpn.models;

public class Payment {
    public String id;
    public String orderId;
    public String quotationId;
    public String customerUid;
    public String shopId;
    public String shopName;
    public double expectedAmount;
    public double submittedAmount;
    public String bankReference;
    public String bankName;
    public String receiptFileId;
    public String status;
    public String verificationNotes;
    public long createdAt;
    public Long verifiedAt;

    public Payment() {}
}
