package com.example.bookticket.data;

public class SectionAvailability {
    public final int sectionId;
    public final int price;
    public final int remaining;
    public final int total;

    public SectionAvailability(int sectionId, int price, int remaining, int total) {
        this.sectionId = sectionId;
        this.price = price;
        this.remaining = remaining;
        this.total = total;
    }
}
