package com.smartev.service;

import com.smartev.model.Review;
import com.smartev.repository.ReviewRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;

    public ReviewService(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    public List<Review> findByStation(int stationId) {
        return reviewRepository.findByStation(stationId);
    }

    public List<Review> findAll() {
        return reviewRepository.findAll();
    }

    public Review addReview(int stationId, int userId, String userName, int rating, String comment) {
        if (rating < 1 || rating > 5) throw new IllegalArgumentException("Rating must be between 1 and 5.");
        Review r = new Review(stationId, userId, userName, rating, comment);
        reviewRepository.save(r);
        return r;
    }

    public void updateStatus(int reviewId, String status) {
        reviewRepository.updateStatus(reviewId, status);
    }
}
