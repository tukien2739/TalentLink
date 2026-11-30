package com.example.talentlink.model;

public enum ProfileVisibility {
    PRIVATE("Riêng tư"),
    PENDING("Chờ duyệt"),
    PUBLIC("Công khai"),
    REJECTED("Bị từ chối");

    private final String label;

    ProfileVisibility(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
