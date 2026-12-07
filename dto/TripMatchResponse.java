package com.example.RideSync.dto;

import com.example.RideSync.entity.Trip;

public class TripMatchResponse {
    private Trip trip;
    private int matchScore;
    public TripMatchResponse(){

    }
    public TripMatchResponse(Trip trip , int matchScore){
        this.trip = trip ;
        this.matchScore= matchScore;

    }
    public Trip getTrip(){
        return trip;
    }
    public void setTrip(Trip trip){
        this.trip= trip;
    }
    public int getMatchScore(){
        return matchScore;
    }
    public void setMatchScore(int matchScore){
        this.matchScore = matchScore;
    }



}
