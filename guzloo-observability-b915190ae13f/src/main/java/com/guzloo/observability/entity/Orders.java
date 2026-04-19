//package com.guzloo.observability.entity;
//
//import jakarta.persistence.*;
//import lombok.Getter;
//import lombok.NoArgsConstructor;
//import lombok.Setter;
//import java.math.BigDecimal;
//import java.time.ZonedDateTime;
//
//
//@Entity
//@Table(name = "orders")
//@Getter
//@Setter
//@NoArgsConstructor
//public class Orders {
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    Long id;
//    @Column(name = "customer_id")
//    Integer customerId;
//    @Column(name = "order_date")
//    ZonedDateTime orderDate;
//    @Column(name = "total_amount")
//    BigDecimal totalAmount;
//}