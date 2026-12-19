package za.co.miniintellirevenue.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import za.co.miniintellirevenue.entity.Product;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Requests {

    public record Calculate(

            @NotBlank(message = "Customer ID is required")
            String customerId,

            @NotNull(message = "Product is required")
            Product product,

            @NotNull(message = "Amount is required")
            @DecimalMin(
                    value = "0.00",
                    message = "Amount must be nonnegative"
            )
            BigDecimal amount,

            @NotNull(message = "Transaction date is required")
            LocalDate transactionDate,

            @DecimalMin(
                    value = "0.00",
                    message = "Actual charged must be nonnegative"
            )
            BigDecimal actualCharged
    ) {}

    public record WhatIf(
            @NotNull(message = "Product is required")
            Product product,

            @NotNull(message = "New price is required")
            @DecimalMin(
                    value = "0.00",
                    message = "New price must be nonnegative"
            )
            BigDecimal newPrice
    ) {}

    public record ProductRequest(
            @NotNull(message = "Product is required")
            Product product
    ) {}
}