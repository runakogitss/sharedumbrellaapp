package com.umbrellashare.app;

public class Station {
    private String name;
    private String address;
    private int available;
    private int capacity;

    public Station(String name, String address, int available, int capacity) {
        this.name = name;
        this.address = address;
        this.available = available;
        this.capacity = capacity;
    }

    public String getName() { return name; }
    public String getAddress() { return address; }
    public int getAvailable() { return available; }
    public int getCapacity() { return capacity; }
    
    public void setAvailable(int available) { this.available = available; }
}