INSERT INTO roles (name) VALUES ('CUSTOMER'), ('ADMIN'), ('RECEPTIONIST');

INSERT INTO room_categories (name, slug, description, base_price, max_capacity) VALUES
('Standard Room', 'standard', 'A calm, well-appointed room with thoughtful essentials.', 119.00, 2),
('Deluxe Room', 'deluxe', 'An airy retreat with a lounge area and elevated finishes.', 189.00, 2),
('Executive Room', 'executive', 'A refined room with a dedicated work space and club access.', 249.00, 2),
('Family Suite', 'family-suite', 'A generous suite with separate sleeping areas for families.', 329.00, 5),
('Luxury Suite', 'luxury-suite', 'A spacious suite with panoramic views and a private living room.', 479.00, 4),
('Presidential Suite', 'presidential-suite', 'Our signature residence with exceptional space and service.', 899.00, 6);

INSERT INTO rooms (room_number, category_id, description, price_per_night, max_guests, status) VALUES
('101', 1, 'Ivory linens, warm oak details, and a quiet garden outlook.', 119.00, 2, 'AVAILABLE'),
('204', 2, 'A sunlit corner room with a deep soaking tub and city views.', 189.00, 2, 'AVAILABLE'),
('305', 3, 'Executive comfort with a generous desk and evening lounge access.', 249.00, 2, 'AVAILABLE'),
('402', 4, 'A flexible suite with separate sleeping and living spaces.', 329.00, 5, 'AVAILABLE'),
('501', 5, 'A private balcony and open-plan lounge overlooking the city.', 479.00, 4, 'AVAILABLE'),
('601', 6, 'The signature penthouse with a dining room and private terrace.', 899.00, 6, 'AVAILABLE');

INSERT INTO room_amenities (room_id, amenity) VALUES
(1, 'King bed'), (1, 'Wi-Fi'), (1, 'Rain shower'), (1, 'Air conditioning'),
(2, 'King bed'), (2, 'City view'), (2, 'Soaking tub'), (2, 'Wi-Fi'),
(3, 'King bed'), (3, 'Work desk'), (3, 'Lounge access'), (3, 'Espresso machine'),
(4, 'Two bedrooms'), (4, 'Living room'), (4, 'Mini fridge'), (4, 'Wi-Fi'),
(5, 'Balcony'), (5, 'Living room'), (5, 'Rain shower'), (5, 'Nespresso machine'),
(6, 'Private terrace'), (6, 'Dining room'), (6, 'Butler service'), (6, 'Panoramic view');

INSERT INTO room_images (room_id, image_url, caption, sort_order) VALUES
(1, 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1400&q=85', 'Standard room', 0),
(2, 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1400&q=85', 'Deluxe room', 0),
(3, 'https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1400&q=85', 'Executive room', 0),
(4, 'https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=1400&q=85', 'Family suite', 0),
(5, 'https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=1400&q=85', 'Luxury suite', 0),
(6, 'https://images.unsplash.com/photo-1600607687939-ce8a6c25118c?auto=format&fit=crop&w=1400&q=85', 'Presidential suite', 0);
