package com.bookingsystem.dto.request;

import com.bookingsystem.entity.ReservationStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Partial-update payload used by ADMIN to modify a reservation. Any null field is
 * left unchanged.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservationAdminUpdateRequest {

    private Long resourceId;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime endTime;

    private ReservationStatus status;

    @DecimalMin(value = "0.0", message = "price must not be negative")
    private BigDecimal price;

    private String notes;
}
