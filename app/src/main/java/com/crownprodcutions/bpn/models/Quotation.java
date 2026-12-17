package com.crownprodcutions.bpn.models;

public class Quotation {
    public String id;
    public String orderId;
    public String shopId;
    public String shopName;
    public String shopkeeperUid;
    public double unitPricePerPage;
    public double printingSubtotal;
    public double finishingCharges;
    public double deliveryCharge;
    public double totalAmount;
    public String notes;
    public String status;
    public long createdAt;
    public long expiresAt;

    public Quotation() {}
}
