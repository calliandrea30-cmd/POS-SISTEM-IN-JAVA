package com.pos.util;

import java.text.NumberFormat;
import java.util.Locale;

public class CurrencyFormatter {

    private static final NumberFormat CURRENCY_FORMAT;

    static {
        // Use Italy locale for Euro formatting (1.234,56 €)
        // or customize to match "€ 1.234,56" exactly as per Python script if needed.
        // Python script: f"{CURRENCY} {value:,.2f}".replace(",", "X").replace(".", ",").replace("X", ".")
        // e.g. 1000.50 -> 1,000.50 -> 1.000,50
        CURRENCY_FORMAT = NumberFormat.getInstance(Locale.ITALY);
        CURRENCY_FORMAT.setMinimumFractionDigits(2);
        CURRENCY_FORMAT.setMaximumFractionDigits(2);
    }

    public static String format(double value) {
        return "€ " + CURRENCY_FORMAT.format(value);
    }

    public static double parse(String value) {
        // Remove currency symbol and spaces
        String clean = value.replace("€", "").trim();
        // Just parsing simple numbers if needed, but usually we handle doubles internally.
        // This is a placeholder if we need UI parsing.
        return 0.0;
    }
}
