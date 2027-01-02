UPDATE room_categories SET base_price = ROUND(base_price * 83, 2);
UPDATE rooms SET price_per_night = ROUND(price_per_night * 83, 2);
UPDATE bookings
SET total_price = ROUND(total_price * 83, 2),
    currency = 'INR';
UPDATE payments
SET amount = ROUND(amount * 83, 2),
    refunded_amount = ROUND(refunded_amount * 83, 2),
    currency = 'INR';
UPDATE invoices SET amount = ROUND(amount * 83, 2);

ALTER TABLE bookings ALTER COLUMN currency SET DEFAULT 'INR';
ALTER TABLE payments ALTER COLUMN currency SET DEFAULT 'INR';
