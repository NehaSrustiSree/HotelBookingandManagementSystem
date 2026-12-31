package com.hotel.booking.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_number", nullable = false, unique = true, length = 16)
    private String roomNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private RoomCategory category;

    @Column(nullable = false, length = 1500)
    private String description;

    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Column(name = "max_guests", nullable = false)
    private int maxGuests;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private RoomStatus status;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    @Column(nullable = false)
    private long version;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "room_amenities", joinColumns = @JoinColumn(name = "room_id"))
    @Column(name = "amenity", nullable = false, length = 80)
    private Set<String> amenities = new HashSet<>();

    @OneToMany(mappedBy = "room", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<RoomImage> images = new ArrayList<>();

    protected Room() {
    }

    public Room(String roomNumber, RoomCategory category, String description, BigDecimal pricePerNight,
                int maxGuests, RoomStatus status, Set<String> amenities) {
        this.roomNumber = roomNumber;
        this.category = category;
        this.description = description;
        this.pricePerNight = pricePerNight;
        this.maxGuests = maxGuests;
        this.status = status;
        this.amenities.addAll(amenities);
    }

    public Long getId() { return id; }
    public String getRoomNumber() { return roomNumber; }
    public RoomCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getPricePerNight() { return pricePerNight; }
    public int getMaxGuests() { return maxGuests; }
    public RoomStatus getStatus() { return status; }
    public boolean isActive() { return active; }
    public Set<String> getAmenities() { return amenities; }
    public List<RoomImage> getImages() { return images; }
    public void addImage(RoomImage image) { this.images.add(image); }

    public void update(String roomNumber, RoomCategory category, String description, BigDecimal price, int maxGuests,
                       RoomStatus status, boolean active, Set<String> amenities) {
        this.roomNumber = roomNumber;
        this.category = category;
        this.description = description;
        this.pricePerNight = price;
        this.maxGuests = maxGuests;
        this.status = status;
        this.active = active;
        Set<String> replacementAmenities = new HashSet<>(amenities);
        this.amenities.clear();
        this.amenities.addAll(replacementAmenities);
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }
}
