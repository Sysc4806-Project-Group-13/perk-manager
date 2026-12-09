-- Additional representative perks for Milestone 3 demonstrations.
-- This migration is data-only; the existing schema and JPA mappings do not change.

INSERT INTO perks (
    title, description, product_name, discount_type, discount_value,
    geographic_area, expiry_date, membership_id
)
VALUES
    (
        'Costco Grocery Savings',
        'Save on selected grocery items during the promotional period. Check the warehouse for participating products.',
        'Groceries', 'PERCENTAGE', 10.00, 'Canada', DATE '2027-06-30',
        (SELECT id FROM memberships WHERE name = 'Costco')
    ),
    (
        'Complimentary Rotisserie Chicken',
        'Receive one eligible rotisserie chicken with qualifying in-warehouse purchases while supplies last.',
        'Rotisserie Chicken', 'FREE_ITEM', NULL, 'Ontario', NULL,
        (SELECT id FROM memberships WHERE name = 'Costco')
    ),
    (
        'CAA Hotel Booking Credit',
        'Receive a fixed credit on an eligible hotel booking made through a participating CAA travel partner.',
        'Hotel Bookings', 'FIXED_AMOUNT', 25.00, 'Canada', DATE '2027-09-30',
        (SELECT id FROM memberships WHERE name = 'CAA')
    ),
    (
        'Air Miles Coffee Reward',
        'Redeem points toward an eligible coffee purchase at participating locations.',
        'Coffee', 'POINTS_REDEMPTION', 250.00, 'Ontario', DATE '2027-05-31',
        (SELECT id FROM memberships WHERE name = 'Air Miles')
    ),
    (
        'Scene+ Streaming Rental Credit',
        'Use a rewards credit toward a participating digital movie rental.',
        'Movie Rentals', 'FIXED_AMOUNT', 3.00, 'Canada', DATE '2027-03-31',
        (SELECT id FROM memberships WHERE name = 'Scene+')
    ),
    (
        'Visa Travel Purchase Offer',
        'Receive a promotional discount on eligible travel purchases made with a participating Visa card.',
        'Travel Purchases', 'PERCENTAGE', 15.00, 'Canada', DATE '2027-12-31',
        (SELECT id FROM memberships WHERE name = 'Visa')
    ),
    (
        'Member Event Access Offer',
        'A member-only event access promotion. Check the event listing for eligibility and availability.',
        'Member Events', 'OTHER', 1.00, 'Toronto', DATE '2027-04-30',
        (SELECT id FROM memberships WHERE name = 'CAA')
    ),
    (
        'Expired Sample Electronics Offer',
        'An intentionally expired example for demonstrating expired-perk display and filtering.',
        'Electronics', 'FIXED_AMOUNT', 20.00, 'Canada', DATE '2026-11-30',
        (SELECT id FROM memberships WHERE name = 'Costco')
    );
