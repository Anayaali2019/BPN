package com.crownprodcutions.bpn.models;

public class Order {
    public String id;
    public String customerUid;
    public String customerName;
    public String shopId;
    public String shopName;
    public String service; // PRINT or PHOTOCOPY
    public String documentId;
    public String documentName;
    public Integer pageCount;
    public String pageCountStatus;
    public String paperSize;
    public String colorMode;
    public String sideMode;
    public int copies;
    public String pageSelection;
    public boolean binding;
    public boolean lamination;
    public String instructions;
    public String fulfillmentType; // pickup or delivery
    public String deliveryAddress;
    public double estimatedTotal;
    public Double finalTotal;
    public String currency;
    public boolean prepaymentRequired;
    public String acceptedQuotationId;
    public Long biddingExpiresAt;
    public String status;
    public String paymentStatus;
    public long createdAt;
    public long updatedAt;

    public Order() {}
}
