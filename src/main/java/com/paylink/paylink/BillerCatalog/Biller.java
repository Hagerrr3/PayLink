package com.paylink.paylink.BillerCatalog;

import com.paylink.paylink.BillerIntegration.BillerAdapter;
import java.util.List;

public class Biller {
    private Long id;
    private String name;
    private String category;
    private boolean active;
    private List<Service> services;
    private BillerAdapter adapter;

    public Biller(Long id, String name, String category, boolean active,
                  List<Service> services, BillerAdapter adapter) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.active = active;
        this.services = services;
        this.adapter = adapter;
        for (Service service : services) {
            service.setBiller(this);
        }
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public boolean isActive() { return active; }
    public List<Service> getServices() { return services; }
    public BillerAdapter getAdapter() { return adapter; }
}