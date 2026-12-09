-- Expanded representative demo environment for Milestone 3.
-- Demo-only ordinary accounts; administrator provisioning remains in PR3.
-- All demo accounts use the documented demo password: DemoPass123!
-- Passwords are stored as PBKDF2 hashes, never plaintext.
-- Flyway executes this migration once; all inserts are constrained by unique keys.

INSERT INTO users (username, password_hash, is_admin)
VALUES
('demo-alex',    'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-bri',     'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-chris',   'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-dana',    'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-eli',     'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-frank',   'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-grace',   'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-harper',  'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-iman',    'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-jordan',  'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-kai',     'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE),
('demo-lena',    'pbkdf2$210000$ik8rfBnT5lChuMTSf5A2qg==$swFJljEsXE10riEda3pXL1gWcBmqhp5+rCSxIsGvXTo=', FALSE)
ON CONFLICT (username) DO NOTHING;

-- Give demo users varied membership combinations.
INSERT INTO user_memberships (user_id, membership_id)
SELECT u.id, m.id
FROM (VALUES
    ('demo-alex', 'Air Miles'), ('demo-alex', 'Visa'), ('demo-alex', 'Scene+'),
    ('demo-bri', 'CAA'), ('demo-bri', 'Costco'),
    ('demo-chris', 'Air Miles'),
    ('demo-dana', 'Visa'), ('demo-dana', 'Scene+'),
    ('demo-eli', 'Costco'), ('demo-eli', 'CAA'),
    ('demo-frank', 'Air Miles'), ('demo-frank', 'CAA'), ('demo-frank', 'Visa'),
    ('demo-grace', 'Scene+'),
    ('demo-harper', 'Costco'), ('demo-harper', 'Visa'),
    ('demo-iman', 'CAA'), ('demo-iman', 'Air Miles'),
    ('demo-jordan', 'Scene+'), ('demo-jordan', 'Visa'),
    ('demo-kai', 'Costco'),
    ('demo-lena', 'Air Miles'), ('demo-lena', 'CAA'), ('demo-lena', 'Scene+')
) AS demo(username, membership_name)
JOIN users u ON u.username = demo.username
JOIN memberships m ON m.name = demo.membership_name
ON CONFLICT (user_id, membership_id) DO NOTHING;

-- Attach the eight perks added by V9 to demo contributors so they appear on profiles.
UPDATE perks p SET created_by = u.id
FROM users u
WHERE (p.title = 'Costco Grocery Savings' AND u.username = 'demo-alex')
   OR (p.title = 'Air Miles Coffee Reward' AND u.username = 'demo-alex')
   OR (p.title = 'Expired Sample Electronics Offer' AND u.username = 'demo-alex')
   OR (p.title = 'Complimentary Rotisserie Chicken' AND u.username = 'demo-bri')
   OR (p.title = 'CAA Hotel Booking Credit' AND u.username = 'demo-bri')
   OR (p.title = 'Scene+ Streaming Rental Credit' AND u.username = 'demo-chris')
   OR (p.title = 'Visa Travel Purchase Offer' AND u.username = 'demo-dana')
   OR (p.title = 'Member Event Access Offer' AND u.username = 'demo-eli');

-- Add twelve more authored perks for a total of twenty representative V9/V10 demo perks.
INSERT INTO perks (
    title, description, product_name, discount_type, discount_value,
    geographic_area, expiry_date, membership_id, created_by
)
SELECT d.title, d.description, d.product_name, d.discount_type, d.discount_value,
       d.geographic_area, d.expiry_date, m.id, u.id
FROM (VALUES
 ('Alex: Air Miles Grocery Bonus', 'Earn bonus rewards on eligible grocery purchases.', 'Groceries', 'PERCENTAGE', 8.00, 'Ontario', DATE '2027-06-30', 'Air Miles', 'demo-alex'),
 ('Alex: Visa Dining Offer', 'Save on eligible meals at participating restaurants.', 'Restaurant Meals', 'PERCENTAGE', 12.00, 'Canada', DATE '2027-07-31', 'Visa', 'demo-alex'),
 ('Alex: Scene+ Movie Night', 'Redeem rewards toward a participating movie ticket.', 'Movie Tickets', 'POINTS_REDEMPTION', 900.00, 'Canada', DATE '2027-08-31', 'Scene+', 'demo-alex'),
 ('Bri: CAA Rental Car Deal', 'Discount on selected rental car bookings.', 'Rental Cars', 'PERCENTAGE', 15.00, 'Canada', DATE '2027-06-30', 'CAA', 'demo-bri'),
 ('Dana: Visa Online Purchase', 'Save on qualifying online purchases.', 'Online Purchases', 'FIXED_AMOUNT', 15.00, 'Canada', DATE '2027-11-30', 'Visa', 'demo-dana'),
 ('Frank: Air Miles Flight Redemption', 'Redeem rewards toward eligible domestic travel.', 'Domestic Flights', 'POINTS_REDEMPTION', 8000.00, 'Canada', DATE '2027-12-31', 'Air Miles', 'demo-frank'),
 ('Grace: Scene+ Restaurant Offer', 'Save at participating restaurants.', 'Restaurant Meals', 'PERCENTAGE', 10.00, 'Ontario', DATE '2027-05-31', 'Scene+', 'demo-grace'),
 ('Harper: Costco Member Event', 'Member-only access to a participating warehouse event.', 'Member Events', 'OTHER', 1.00, 'Ottawa', DATE '2027-04-30', 'Costco', 'demo-harper'),
 ('Iman: CAA Hotel Booking', 'Fixed credit on eligible accommodation bookings.', 'Hotel Bookings', 'FIXED_AMOUNT', 30.00, 'Quebec', DATE '2027-09-30', 'CAA', 'demo-iman'),
 ('Jordan: Scene+ Family Movie', 'Redeem rewards toward a family movie experience.', 'Movie Tickets', 'POINTS_REDEMPTION', 1200.00, 'Ontario', DATE '2027-08-31', 'Scene+', 'demo-jordan'),
 ('Kai: Costco Seasonal Savings', 'Seasonal savings on selected products.', 'Seasonal Goods', 'PERCENTAGE', 5.00, 'Canada', DATE '2027-02-28', 'Costco', 'demo-kai'),
 ('Lena: CAA Roadside Travel', 'Promotional savings on eligible travel services.', 'Travel Services', 'FIXED_AMOUNT', 10.00, 'Ontario', DATE '2027-10-31', 'CAA', 'demo-lena')
) AS d(title, description, product_name, discount_type, discount_value, geographic_area, expiry_date, membership_name, username)
JOIN memberships m ON m.name = d.membership_name
JOIN users u ON u.username = d.username
WHERE NOT EXISTS (SELECT 1 FROM perks p WHERE p.title = d.title);

-- Vote activity drives the real reputation calculation and badge display.
-- All votes are from accounts other than the perk author.
-- Gold: demo-alex receives 11 upvotes on each of six authored perks (66).
INSERT INTO perk_votes (user_id, perk_id, vote_value)
SELECT voter.id, p.id, 1
FROM users author
JOIN perks p ON p.created_by = author.id
CROSS JOIN users voter
WHERE author.username = 'demo-alex'
  AND voter.username LIKE 'demo-%'
  AND voter.id <> author.id
ON CONFLICT (user_id, perk_id) DO NOTHING;

-- Silver: demo-bri receives upvotes from eight distinct demo accounts on each
-- of three perks (24). Exclude the Gold author to keep the example varied.
INSERT INTO perk_votes (user_id, perk_id, vote_value)
SELECT voter.id, p.id, 1
FROM users author
JOIN perks p ON p.created_by = author.id
CROSS JOIN users voter
WHERE author.username = 'demo-bri'
  AND voter.username IN ('demo-chris','demo-dana','demo-eli','demo-frank',
                         'demo-grace','demo-harper','demo-iman','demo-jordan')
ON CONFLICT (user_id, perk_id) DO NOTHING;

-- Bronze: demo-chris receives seven upvotes and one downvote (net 6).
INSERT INTO perk_votes (user_id, perk_id, vote_value)
SELECT voter.id, p.id, CASE WHEN voter.username = 'demo-lena' THEN -1 ELSE 1 END
FROM users author
JOIN perks p ON p.created_by = author.id
JOIN users voter ON voter.username IN ('demo-alex','demo-bri','demo-dana',
                                        'demo-eli','demo-frank','demo-grace','demo-harper','demo-lena')
WHERE author.username = 'demo-chris'
ON CONFLICT (user_id, perk_id) DO NOTHING;
