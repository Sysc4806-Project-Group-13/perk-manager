-- Sample perk that has already expired, for testing expired perk handling
INSERT INTO perks (
    title,
    description,
    product_name,
    discount_type,
    discount_value,
    geographic_area,
    expiry_date,
    membership_id
)
VALUES (
           'Holiday Shopping Discount',
           'Receive 10% off select holiday gifts at chosen stores.',
           'Holiday Gifts',
           'PERCENTAGE',
           10,
           'Canada',
           DATE '2025-12-31',
           (SELECT id FROM memberships WHERE name = 'Costco')
       );