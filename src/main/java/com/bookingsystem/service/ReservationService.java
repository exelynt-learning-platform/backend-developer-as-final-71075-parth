package com.bookingsystem.service;

import com.bookingsystem.dto.request.ReservationAdminUpdateRequest;
import com.bookingsystem.dto.request.ReservationRequest;
import com.bookingsystem.dto.response.ReservationResponse;
import com.bookingsystem.entity.Reservation;
import com.bookingsystem.entity.ReservationStatus;
import com.bookingsystem.entity.Resource;
import com.bookingsystem.entity.User;
import com.bookingsystem.exception.BadRequestException;
import com.bookingsystem.exception.ResourceNotFoundException;
import com.bookingsystem.repository.ReservationRepository;
import com.bookingsystem.specification.ReservationSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ResourceService resourceService;

    /**
     * Creates a reservation for the currently authenticated user. The owning user is
     * always taken from {@code currentUser} (resolved from the JWT) and never from
     * client-supplied input, satisfying the "identity from JWT" requirement.
     */
    @Transactional
    public ReservationResponse create(ReservationRequest request, User currentUser) {
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }

        Resource resource = resourceService.getEntityOrThrow(request.getResourceId());

        if (!resource.isAvailable()) {
            throw new BadRequestException("Resource '" + resource.getName() + "' is not available for booking");
        }

        boolean overlap = reservationRepository.exists((root, query, cb) -> cb.and(
                cb.equal(root.get("resource").get("id"), resource.getId()),
                cb.notEqual(root.get("status"), ReservationStatus.CANCELLED),
                cb.lessThan(root.get("startTime"), request.getEndTime()),
                cb.greaterThan(root.get("endTime"), request.getStartTime())
        ));
        if (overlap) {
            throw new BadRequestException("Resource is already booked for the requested time range");
        }

        Reservation reservation = Reservation.builder()
                .resource(resource)
                .user(currentUser)
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .status(ReservationStatus.PENDING)
                .price(request.getPrice())
                .notes(request.getNotes())
                .build();

        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional(readOnly = true)
    public Page<ReservationResponse> findAll(ReservationStatus status,
                                              BigDecimal minPrice,
                                              BigDecimal maxPrice,
                                              User currentUser,
                                              boolean isAdmin,
                                              Pageable pageable) {
        validatePriceRange(minPrice, maxPrice);
        Long ownerFilter = isAdmin ? null : currentUser.getId();
        return reservationRepository
                .findAll(ReservationSpecification.withFilters(status, minPrice, maxPrice, ownerFilter), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ReservationResponse findById(Long id, User currentUser, boolean isAdmin) {
        Reservation reservation = getEntityOrThrow(id);
        assertOwnerOrAdmin(reservation, currentUser, isAdmin);
        return toResponse(reservation);
    }

    /** ADMIN-only full/partial update of any reservation field. */
    @Transactional
    public ReservationResponse adminUpdate(Long id, ReservationAdminUpdateRequest request) {
        Reservation reservation = getEntityOrThrow(id);

        if (request.getResourceId() != null) {
            reservation.setResource(resourceService.getEntityOrThrow(request.getResourceId()));
        }
        if (request.getStartTime() != null) {
            reservation.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            reservation.setEndTime(request.getEndTime());
        }
        if (reservation.getEndTime() != null && reservation.getStartTime() != null
                && !reservation.getEndTime().isAfter(reservation.getStartTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }
        if (request.getStatus() != null) {
            reservation.setStatus(request.getStatus());
        }
        if (request.getPrice() != null) {
            reservation.setPrice(request.getPrice());
        }
        if (request.getNotes() != null) {
            reservation.setNotes(request.getNotes());
        }

        return toResponse(reservationRepository.save(reservation));
    }

    /** Owner (USER) or ADMIN can cancel a reservation. */
    @Transactional
    public ReservationResponse cancel(Long id, User currentUser, boolean isAdmin) {
        Reservation reservation = getEntityOrThrow(id);
        assertOwnerOrAdmin(reservation, currentUser, isAdmin);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new BadRequestException("Reservation is already cancelled");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public void delete(Long id) {
        Reservation reservation = getEntityOrThrow(id);
        reservationRepository.delete(reservation);
    }

    private void assertOwnerOrAdmin(Reservation reservation, User currentUser, boolean isAdmin) {
        if (!isAdmin && !reservation.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You may only access your own reservations");
        }
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("minPrice must not be greater than maxPrice");
        }
    }

    private Reservation getEntityOrThrow(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + id));
    }

    private ReservationResponse toResponse(Reservation r) {
        return ReservationResponse.builder()
                .id(r.getId())
                .resourceId(r.getResource().getId())
                .resourceName(r.getResource().getName())
                .userId(r.getUser().getId())
                .username(r.getUser().getUsername())
                .startTime(r.getStartTime())
                .endTime(r.getEndTime())
                .status(r.getStatus())
                .price(r.getPrice())
                .notes(r.getNotes())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
