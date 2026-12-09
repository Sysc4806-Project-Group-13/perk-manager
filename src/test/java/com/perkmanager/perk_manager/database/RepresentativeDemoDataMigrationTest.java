package com.perkmanager.perk_manager.database;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RepresentativeDemoDataMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void representativePerksCoverDiscountTypesExpiryAndGeographicRestrictions() {
        Integer perkCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM perks WHERE title IN (?, ?, ?, ?, ?, ?, ?, ?)",
                Integer.class,
                "Costco Grocery Savings",
                "Complimentary Rotisserie Chicken",
                "CAA Hotel Booking Credit",
                "Air Miles Coffee Reward",
                "Scene+ Streaming Rental Credit",
                "Visa Travel Purchase Offer",
                "Member Event Access Offer",
                "Expired Sample Electronics Offer");

        assertTrue(perkCount != null && perkCount == 8,
                "V9 should insert all eight representative demo perks");

        Integer freeItems = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM perks WHERE title = ? AND discount_type = 'FREE_ITEM' AND discount_value IS NULL",
                Integer.class, "Complimentary Rotisserie Chicken");
        assertTrue(freeItems != null && freeItems == 1);

        Integer expiredExamples = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM perks WHERE title = ? AND expiry_date < CURRENT_DATE",
                Integer.class, "Expired Sample Electronics Offer");
        assertTrue(expiredExamples != null && expiredExamples == 1);

        Integer areas = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT geographic_area) FROM perks WHERE title IN (?, ?, ?, ?, ?, ?, ?, ?)",
                Integer.class,
                "Costco Grocery Savings",
                "Complimentary Rotisserie Chicken",
                "CAA Hotel Booking Credit",
                "Air Miles Coffee Reward",
                "Scene+ Streaming Rental Credit",
                "Visa Travel Purchase Offer",
                "Member Event Access Offer",
                "Expired Sample Electronics Offer");
        assertTrue(areas != null && areas >= 3,
                "Demo perks should include multiple geographic restrictions");
    }
}
