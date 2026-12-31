package com.hotel.booking.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "room_images")
public class RoomImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "image_url", nullable = false, length = 1000)
    private String imageUrl;

    @Column(nullable = false, length = 180)
    private String caption;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected RoomImage() {
    }

    public RoomImage(Room room, String imageUrl, String caption, int sortOrder) {
        this.room = room;
        this.imageUrl = imageUrl;
        this.caption = caption;
        this.sortOrder = sortOrder;
    }

    public String getImageUrl() { return imageUrl; }
    public String getCaption() { return caption; }
    public int getSortOrder() { return sortOrder; }
}
