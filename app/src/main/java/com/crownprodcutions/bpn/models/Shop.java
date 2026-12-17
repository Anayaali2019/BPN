package com.crownprodcutions.bpn.models;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Shop {
    public String id;
    public String ownerUid;
    public String ownerName;
    public String name;
    public String contactPhone;
    public String address;
    public String city;
    public double latitude;
    public double longitude;
    public String imageUrl;
    public List<String> services = new ArrayList<>();
    public boolean isOpen;
    public String status;
    public String workingHours;
    public boolean deliveryAvailable;
    public double deliveryCharge;
    public double bindingCharge;
    public double laminationCharge;
    public Map<String, Double> pricing = new HashMap<>();
    public double ratingAverage;
    public int reviewCount;
    public Double distanceKm;

    public Shop() {}
}
