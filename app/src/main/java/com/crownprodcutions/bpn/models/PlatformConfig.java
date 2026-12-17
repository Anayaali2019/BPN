package com.crownprodcutions.bpn.models;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlatformConfig {
    public String platformName;
    public String currency = "PKR";
    public int biddingWindowSeconds = 300;
    public boolean prepaymentRequired = true;
    public List<String> supportedPaperSizes = new ArrayList<>();
    public Map<String, Double> defaultBasePricing = new HashMap<>();
    public BankInstructions bankTransferInstructions = new BankInstructions();
    public int tempFileRetentionDays = 7;
    public int maxUploadSizeMb = 50;
    public long serverTimestamp;

    public static class BankInstructions {
        public String bankName;
        public String accountTitle;
        public String accountNumber;
        public String iban;
        public String instructions;
    }
}
