package com.gymmanagement.api.booking.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {
    @GetMapping
    public Map<String, String> index() {
        return Map.of("module", "booking", "status", "available", "message", "Booking module skeleton");
    }
}
