package com.crownprodcutions.bpn.utils;

import java.text.NumberFormat;
import java.util.Locale;

public final class PriceFormatter {
    private PriceFormatter() {}

    public static String format(String currency, double amount) {
        String code = (currency == null || currency.isEmpty()) ? "PKR" : currency;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(0);
        nf.setMaximumFractionDigits(2);
        return code + " " + nf.format(amount);
    }
}
