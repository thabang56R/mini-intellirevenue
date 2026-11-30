package za.co.miniintellirevenue.dto;
import za.co.miniintellirevenue.entity.Product;import java.math.BigDecimal;import java.time.LocalDate;
public class Requests {
 public record Calculate(String customerId,Product product,BigDecimal amount,LocalDate transactionDate,BigDecimal actualCharged){}
 public record WhatIf(Product product,BigDecimal newPrice){}
 public record ProductRequest(Product product){}
}
