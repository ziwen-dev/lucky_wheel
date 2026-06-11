package com.company.luckywheel.model;

public class Participant {
    private Long id;
    private String name;
    private Long assignedPrizeId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getAssignedPrizeId() {
        return assignedPrizeId;
    }

    public void setAssignedPrizeId(Long assignedPrizeId) {
        this.assignedPrizeId = assignedPrizeId;
    }
}
