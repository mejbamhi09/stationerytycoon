package com.stationerytycoon.model;

/** A wholesaler. A better discount needs a bigger minimum order. */
public class Supplier {

    private final int supplierId;
    private final String supplierName;
    private final double discount;   // 0.05 = 5% cheaper
    private final int minOrder;

    public Supplier(int supplierId, String supplierName, double discount, int minOrder) {
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.discount = discount;
        this.minOrder = minOrder;
    }

    public int getSupplierId() { return supplierId; }
    public String getSupplierName() { return supplierName; }
    public double getDiscount() { return discount; }
    public int getMinOrder() { return minOrder; }

    /** Tk per unit for this item from this supplier. */
    public double unitPrice(Item item) {
        return item.getListCost() * (1 - discount);
    }

    @Override
    public String toString() {
        return supplierName + " (" + (int) (discount * 100) + "% off, min " + minOrder + " units)";
    }
}