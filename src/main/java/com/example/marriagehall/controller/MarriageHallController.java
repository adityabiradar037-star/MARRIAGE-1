package com.example.marriagehall.controller;

import com.example.marriagehall.dto.HallBookingDTO;
import com.example.marriagehall.service.MarriageHallService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/hall-bookings")
@CrossOrigin
public class MarriageHallController {
    private final MarriageHallService service;

    public MarriageHallController(MarriageHallService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HallBookingDTO addBooking(@Valid @RequestBody HallBookingDTO dto) {
        return service.addBooking(dto);
    }

    @GetMapping
    public List<HallBookingDTO> getAllBookings() {
        return service.getAllBookings();
    }

    @GetMapping("/{id}")
    public HallBookingDTO getBookingById(@PathVariable Integer id) {
        return service.getBookingById(id);
    }

    @PutMapping("/{id}")
    public HallBookingDTO updateBooking(@PathVariable Integer id, @Valid @RequestBody HallBookingDTO dto) {
        return service.updateBooking(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelBooking(@PathVariable Integer id) {
        service.cancelBooking(id);
    }

    @GetMapping("/reports/dates")
    public List<HallBookingDTO> byDates(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return service.getBookingsByDates(start, end);
    }

    @GetMapping("/reports/capacity")
    public List<HallBookingDTO> byCapacity(@RequestParam Integer minCapacity) {
        return service.getBookingsByCapacity(minCapacity);
    }

    @GetMapping("/reports/status")
    public List<HallBookingDTO> byStatus(@RequestParam String status) {
        return service.getBookingsByStatus(status);
    }
}
