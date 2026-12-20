package com.unittesting.checkout.model;

/** Formats an amount in cents: 130 -> "1,30 €", -180 -> "-1,80 €". */
public final class Money {
    private Money() { }

    public static String format(int cents) {
        long amount = Math.abs((long) cents);
        return String.format("%s%d,%02d €", cents < 0 ? "-" : "", amount / 100, amount % 100);
    }
}
