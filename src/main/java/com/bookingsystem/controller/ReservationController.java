package com.bookingsystem.controller;

import com.bookingsystem.dto.request.ReservationAdminUpdateRequest;
import com.bookingsystem.dto.request.ReservationRequest;
import com.bookingsystem.dto.response.ReservationResponse;
import com.bookingsystem.entity.ReservationStatus;
import com.bookingsystem.entity.User;
import com.bookingsystem.service.CurrentUserService;
import com.bookingsystem.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
@Tag(name = "Reservations", description = "Resource bookings. ADMIN sees/manages all; USER sees/manages only their own.")
public class ReservationController {

    private final ReservationService reservationService;
    private final CurrentUserService currentUserService;

    @PostMapping
    @Operation(summary = "Create a reservation for the authenticated user",
            description = "The owning user is always taken from the JWT - the request body has no userId field.")
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request,
                                                        Authentication authentication) {
        User currentUser = currentUserService.getCurrentUser(authentication);
        ReservationResponse response = reservationService.create(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List reservations",
            description = "ADMIN receives all reservations; USER receives only their own. " +
                    "Supports filtering by status/minPrice/maxPrice, pagination and sorting.")
    public ResponseEntity<Page<ReservationResponse>> findAll(
            @Parameter(description = "Filter by status: PENDING, CONFIRMED, CANCELLED") @RequestParam(required = false) ReservationStatus status,
            @Parameter(description = "Minimum price (inclusive)") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "Maximum price (inclusive)") @RequestParam(required = false) BigDecimal maxPrice,
            @PageableDefault(size = 20, sort = "id") Pageable pageable,
            Authentication authentication) {

        User currentUser = currentUserService.getCurrentUser(authentication);
        boolean isAdmin = currentUserService.isAdmin(authentication);
        return ResponseEntity.ok(
                reservationService.findAll(status, minPrice, maxPrice, currentUser, isAdmin, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a reservation by id (owner or ADMIN only)")
    public ResponseEntity<ReservationResponse> findById(@PathVariable Long id, Authentication authentication) {
        User currentUser = currentUserService.getCurrentUser(authentication);
        boolean isAdmin = currentUserService.isAdmin(authentication);
        return ResponseEntity.ok(reservationService.findById(id, currentUser, isAdmin));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update any field of a reservation, including status and price (ADMIN only)")
    public ResponseEntity<ReservationResponse> adminUpdate(@PathVariable Long id,
                                                             @Valid @RequestBody ReservationAdminUpdateRequest request) {
        return ResponseEntity.ok(reservationService.adminUpdate(id, request));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel a reservation (owner or ADMIN only)")
    public ResponseEntity<ReservationResponse> cancel(@PathVariable Long id, Authentication authentication) {
        User currentUser = currentUserService.getCurrentUser(authentication);
        boolean isAdmin = currentUserService.isAdmin(authentication);
        return ResponseEntity.ok(reservationService.cancel(id, currentUser, isAdmin));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Permanently delete a reservation (ADMIN only)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reservationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
