package com.example.RideSync.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Trip {
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id ;
    private String source;
    private String destination;
    private LocalDateTime departureTime;
    private int availableSeats;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
    private double sourceLatitude;
    private double sourceLongitude;

    private double destinationLatitude;
    private double destinationLongitude;

}
