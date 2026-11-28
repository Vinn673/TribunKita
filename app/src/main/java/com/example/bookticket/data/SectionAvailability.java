package com.example.bookticket.data;

public class SectionAvailability {
    public final int sectionId;
    public final int price;
    public final int remaining;

    public SectionAvailability(int sectionId, int price, int remaining) {
        this.sectionId = sectionId;
        this.price = price;
        this.remaining = remaining;
    }
}
