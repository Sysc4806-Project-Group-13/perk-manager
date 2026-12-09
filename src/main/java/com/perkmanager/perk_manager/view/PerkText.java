package com.perkmanager.perk_manager.view;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.Locale;

import com.perkmanager.perk_manager.model.Perk;

// Turns a perk's stored values into the short phrases shown in the UI.
public final class PerkText {

    private static final Locale CANADA = Locale.CANADA;
    private static final int ENDING_SOON_DAYS = 30;

    private PerkText() { }

    // "10% off", "$25 off", "Free", "10,000 points", or "" when there is nothing to headline
    public static String benefit(Perk perk) {
        BigDecimal value = perk.getDiscountValue();
        if (perk.getDiscountType() == null) {
            return "";
        }
        return switch (perk.getDiscountType()) {
            case PERCENTAGE -> value == null ? "" : plain(value) + "% off";
            case FIXED_AMOUNT -> value == null ? "" : dollars(value) + " off";
            case FREE_ITEM -> "Free";
            case POINTS_REDEMPTION -> value == null ? "" : grouped(value) + " points";
            case OTHER -> "";
        };
    }

    public static boolean endsSoon(Perk perk, LocalDate today) {
        LocalDate expiry = perk.getExpiryDate();
        return expiry != null && !expiry.isBefore(today) && !expiry.isAfter(today.plusDays(ENDING_SOON_DAYS));
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static String dollars(BigDecimal value) {
        NumberFormat currency = NumberFormat.getCurrencyInstance(CANADA);
        if (value.stripTrailingZeros().scale() <= 0) {
            currency.setMaximumFractionDigits(0);
        }
        return currency.format(value);
    }

    // A perk is still valid on its expiry date, and expired from the next day
    public static boolean isExpired(Perk perk, LocalDate today) {
        LocalDate expiry = perk.getExpiryDate();
        return expiry != null && expiry.isBefore(today);
    }

    private static String grouped(BigDecimal value) {
        return NumberFormat.getIntegerInstance(CANADA).format(value);
    }
}
