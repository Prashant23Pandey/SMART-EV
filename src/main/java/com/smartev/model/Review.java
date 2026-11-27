package com.smartev.model;

import java.time.LocalDateTime;

/**
 * User review and rating for a charging station.
 */
public class Review {

    private int reviewId;
    private int stationId;
    private int userId;
    private String userName;
    private int rating;         // 1 to 5 stars
    private String comment;
    private String status = "APPROVED"; // APPROVED, PENDING, REJECTED
    private LocalDateTime createdAt;

    public Review() {
        this.createdAt = LocalDateTime.now();
    }

    public Review(int stationId, int userId, String userName, int rating, String comment) {
        this.stationId = stationId;
        this.userId = userId;
        this.userName = userName;
        this.rating = rating;
        this.comment = comment;
        this.status = "APPROVED";
        this.createdAt = LocalDateTime.now();
    }

    public int getReviewId() { return reviewId; }
    public void setReviewId(int reviewId) { this.reviewId = reviewId; }

    public int getStationId() { return stationId; }
    public void setStationId(int stationId) { this.stationId = stationId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
