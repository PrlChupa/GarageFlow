package com.garageflow.report;

import com.garageflow.model.enums.Labeled;

/** The reports offered in the Reports section. */
public enum ReportType implements Labeled {
    REVENUE("Revenue by date range", true),
    ORDERS_BY_STATUS("Repair orders by status", true),
    SERVICES_PERFORMED("Services performed", true),
    PARTS_INVENTORY("Parts inventory", false),
    LOW_STOCK("Low-stock report", false),
    MECHANIC_WORKLOAD("Mechanic workload", false),
    CUSTOMER_STATISTICS("Customer statistics", false);

    private final String title;
    private final boolean dateFiltered;

    ReportType(String title, boolean dateFiltered) {
        this.title = title;
        this.dateFiltered = dateFiltered;
    }

    public boolean isDateFiltered() {
        return dateFiltered;
    }

    @Override
    public String label() {
        return title;
    }

    @Override
    public String toString() {
        return title;
    }
}
