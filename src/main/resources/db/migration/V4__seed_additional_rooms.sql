INSERT INTO rooms (room_number, category_id, description, price_per_night, max_guests, status)
SELECT '102', id, 'A peaceful standard room with garden views and premium bedding.', 129.00, 2, 'AVAILABLE'
FROM room_categories WHERE slug = 'standard';

INSERT INTO rooms (room_number, category_id, description, price_per_night, max_guests, status)
SELECT '205', id, 'A deluxe king room with a lounge chair and city-facing windows.', 199.00, 2, 'AVAILABLE'
FROM room_categories WHERE slug = 'deluxe';

INSERT INTO rooms (room_number, category_id, description, price_per_night, max_guests, status)
SELECT '306', id, 'An executive room with a work area and complimentary lounge access.', 259.00, 2, 'AVAILABLE'
FROM room_categories WHERE slug = 'executive';

INSERT INTO rooms (room_number, category_id, description, price_per_night, max_guests, status)
SELECT '403', id, 'A family suite with flexible sleeping arrangements and a living area.', 349.00, 5, 'AVAILABLE'
FROM room_categories WHERE slug = 'family-suite';

INSERT INTO rooms (room_number, category_id, description, price_per_night, max_guests, status)
SELECT '502', id, 'A luxury suite with a private balcony and spacious lounge.', 499.00, 4, 'AVAILABLE'
FROM room_categories WHERE slug = 'luxury-suite';

INSERT INTO rooms (room_number, category_id, description, price_per_night, max_guests, status)
SELECT '602', id, 'A second presidential residence with panoramic views and private dining.', 949.00, 6, 'AVAILABLE'
FROM room_categories WHERE slug = 'presidential-suite';

INSERT INTO room_amenities (room_id, amenity)
SELECT id, 'King bed' FROM rooms WHERE room_number = '102'
UNION ALL SELECT id, 'Garden view' FROM rooms WHERE room_number = '102'
UNION ALL SELECT id, 'Wi-Fi' FROM rooms WHERE room_number = '102';

INSERT INTO room_amenities (room_id, amenity)
SELECT id, 'King bed' FROM rooms WHERE room_number = '205'
UNION ALL SELECT id, 'City view' FROM rooms WHERE room_number = '205'
UNION ALL SELECT id, 'Wi-Fi' FROM rooms WHERE room_number = '205';

INSERT INTO room_amenities (room_id, amenity)
SELECT id, 'Work desk' FROM rooms WHERE room_number = '306'
UNION ALL SELECT id, 'Lounge access' FROM rooms WHERE room_number = '306'
UNION ALL SELECT id, 'Espresso machine' FROM rooms WHERE room_number = '306';

INSERT INTO room_amenities (room_id, amenity)
SELECT id, 'Two bedrooms' FROM rooms WHERE room_number = '403'
UNION ALL SELECT id, 'Living room' FROM rooms WHERE room_number = '403'
UNION ALL SELECT id, 'Mini fridge' FROM rooms WHERE room_number = '403';

INSERT INTO room_amenities (room_id, amenity)
SELECT id, 'Private balcony' FROM rooms WHERE room_number = '502'
UNION ALL SELECT id, 'Living room' FROM rooms WHERE room_number = '502'
UNION ALL SELECT id, 'Nespresso machine' FROM rooms WHERE room_number = '502';

INSERT INTO room_amenities (room_id, amenity)
SELECT id, 'Private terrace' FROM rooms WHERE room_number = '602'
UNION ALL SELECT id, 'Dining room' FROM rooms WHERE room_number = '602'
UNION ALL SELECT id, 'Butler service' FROM rooms WHERE room_number = '602';

INSERT INTO room_images (room_id, image_url, caption, sort_order)
SELECT id, 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1400&q=85', 'Standard room', 0 FROM rooms WHERE room_number = '102';

INSERT INTO room_images (room_id, image_url, caption, sort_order)
SELECT id, 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1400&q=85', 'Deluxe room', 0 FROM rooms WHERE room_number = '205';

INSERT INTO room_images (room_id, image_url, caption, sort_order)
SELECT id, 'https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1400&q=85', 'Executive room', 0 FROM rooms WHERE room_number = '306';

INSERT INTO room_images (room_id, image_url, caption, sort_order)
SELECT id, 'https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=1400&q=85', 'Family suite', 0 FROM rooms WHERE room_number = '403';

INSERT INTO room_images (room_id, image_url, caption, sort_order)
SELECT id, 'https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=1400&q=85', 'Luxury suite', 0 FROM rooms WHERE room_number = '502';

INSERT INTO room_images (room_id, image_url, caption, sort_order)
SELECT id, 'https://images.unsplash.com/photo-1600607687939-ce8a6c25118c?auto=format&fit=crop&w=1400&q=85', 'Presidential suite', 0 FROM rooms WHERE room_number = '602';
