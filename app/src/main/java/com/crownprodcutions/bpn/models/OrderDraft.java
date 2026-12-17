package com.crownprodcutions.bpn.models;

import java.io.Serializable;

public class OrderDraft implements Serializable {
    public String service = "PRINT";
    public String shopId;
    public String shopName;
    public String documentId;
    public String documentName;
    public Integer pageCount;
    public String pageCountStatus = "unknown";
    public String paperSize = "A4";
    public String colorMode = "blackandwhite";
    public String sideMode = "sgl";
    public int copies = 1;
    public String pageSelection = "all";
    public boolean binding = false;
    public boolean lamination = false;
    public String instructions = "";
    public String fulfillmentType = "pickup";
    public String deliveryAddress = "";
    public double estimatedTotal = 0.0;
}
