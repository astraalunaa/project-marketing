package com.example.yes;

import java.time.LocalDateTime;

public class TransactionHistory {
    private Integer orderId;
    private String username;
    private String productName;
    private Integer quantity;
    private String totalPrice;
    private String status;
    private LocalDateTime orderDate;

    public TransactionHistory(Integer orderId, String username, String productName,
                              Integer quantity, String totalPrice, String status, LocalDateTime orderDate) {
        this.orderId = orderId;
        this.username = username;
        this.productName = productName;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.status = status;
        this.orderDate = orderDate;
    }

    // Getter dan Setter untuk PropertyValueFactory JavaFX
    public Integer getOrderId() { return orderId; }
    public String getUsername() { return username; }
    public String getProductName() { return productName; }
    public Integer getQuantity() { return quantity; }
    public String getTotalPrice() { return totalPrice; }
    public String getStatus() { return status; }
    public LocalDateTime getOrderDate() { return orderDate; }
}