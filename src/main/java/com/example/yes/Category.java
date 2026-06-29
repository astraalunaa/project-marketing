package com.example.yes;

public class Category {
    private Integer category_id;
    private String name;

    public Category(Integer category_id, String name) {
        this.category_id = category_id;
        this.name = name;
    }

    public Integer getCategoryId() { return category_id; }
    public void setCategoryId(Integer category_id) { this.category_id = category_id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}