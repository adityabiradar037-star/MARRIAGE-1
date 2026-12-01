package com.example.marriagehall.service;

import com.example.marriagehall.dto.HallBookingDTO;
import com.example.marriagehall.entity.MarriageHallBooking;
import com.example.marriagehall.repository.MarriageHallRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class MarriageHallServiceImpl implements MarriageHallService {
    private final MarriageHallRepository repository;
    private static final Map<String, Venue> FIXED_VENUES = Map.of(
        "Royal Orchid Palace", new Venue(800, new BigDecimal("85000.00")),
        "Grand Celebration Hall", new Venue(500, new BigDecimal("65000.00")),
        "Sree Convention Centre", new Venue(350, new BigDecimal("45000.00")),
        "Lotus Wedding Mahal", new Venue(250, new BigDecimal("35000.00")),
        "Pearl Banquet Hall", new Venue(150, new BigDecimal("25000.00"))
    );
    private record Venue(int capacity, BigDecimal rate) {}

    public MarriageHallServiceImpl(MarriageHallRepository repository) {
        this.repository = repository;
    }

    @Override
    public HallBookingDTO addBooking(HallBookingDTO dto) {
        Venue venue = validateConflict(dto, null);
        MarriageHallBooking entity = new MarriageHallBooking();
        copyToEntity(dto, entity, venue);
        return toDto(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HallBookingDTO> getAllBookings() {
        return repository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HallBookingDTO getBookingById(Integer id) {
        return toDto(findEntity(id));
    }

    @Override
    public HallBookingDTO updateBooking(Integer id, HallBookingDTO dto) {
        MarriageHallBooking entity = findEntity(id);
        Venue venue = validateConflict(dto, id);
        copyToEntity(dto, entity, venue);
        return toDto(repository.save(entity));
    }

    @Override
    public void cancelBooking(Integer id) {
        repository.delete(findEntity(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HallBookingDTO> getBookingsByDates(LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a valid start and end date.");
        return repository.findByEventDateBetween(start, end).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HallBookingDTO> getBookingsByCapacity(Integer minCapacity) {
        if (minCapacity == null || minCapacity <= 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minCapacity must be greater than 50.");
        return repository.findByHallCapacityGreaterThanEqual(minCapacity).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HallBookingDTO> getBookingsByStatus(String status) {
        if (status == null || status.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required.");
        return repository.findByBookingStatusIgnoreCase(status.trim()).stream().map(this::toDto).toList();
    }

    private MarriageHallBooking findEntity(Integer id) {
        return repository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found with id: " + id));
    }

    /*
     * The server is the source of truth for each venue package.
     * Capacity and rent supplied by the browser are not trusted or compared
     * with BigDecimal.equals(), which can fail for values such as 45000 and
     * 45000.00 because their scales differ.
     */
    private Venue validateConflict(HallBookingDTO dto, Integer currentId) {
        if (dto.getEventDate() == null || !dto.getEventDate().isAfter(LocalDate.now()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event date must be in the future.");

        String hallName = dto.getHallName() == null ? "" : dto.getHallName().trim();
        Venue venue = FIXED_VENUES.get(hallName);
        if (venue == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please select a hall from the approved venue list.");

        if (!"CANCELLED".equalsIgnoreCase(dto.getBookingStatus())) {
            boolean conflict = currentId == null
                ? repository.existsByHallNameIgnoreCaseAndEventDateAndBookingStatusNotIgnoreCase(hallName, dto.getEventDate(), "CANCELLED")
                : repository.existsByHallNameIgnoreCaseAndEventDateAndBookingStatusNotIgnoreCaseAndBookingIdNot(hallName, dto.getEventDate(), "CANCELLED", currentId);
            if (conflict)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This hall already has an active booking on the selected date.");
        }
        return venue;
    }

    private void copyToEntity(HallBookingDTO dto, MarriageHallBooking entity, Venue venue) {
        entity.setCustomerName(dto.getCustomerName().trim());
        entity.setHallName(dto.getHallName().trim());
        entity.setEventDate(dto.getEventDate());

        // Always persist the exact fixed package for the selected hall.
        entity.setHallCapacity(venue.capacity());
        entity.setRentAmount(venue.rate());

        entity.setBookingStatus(dto.getBookingStatus().trim().toUpperCase());
    }

    private HallBookingDTO toDto(MarriageHallBooking entity) {
        HallBookingDTO dto = new HallBookingDTO();
        dto.setBookingId(entity.getBookingId());
        dto.setCustomerName(entity.getCustomerName());
        dto.setHallName(entity.getHallName());
        dto.setEventDate(entity.getEventDate());
        dto.setHallCapacity(entity.getHallCapacity());
        dto.setRentAmount(entity.getRentAmount());
        dto.setBookingStatus(entity.getBookingStatus());
        return dto;
    }
}
