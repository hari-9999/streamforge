package com.streamforge.catalog;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "titles")
public class Title {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false)
    private String name;
    @Column(length = 2000)
    private String description;
    private String genre;
    private int releaseYear;

    protected Title() {}

    public Title(String name, String description, String genre, int releaseYear) {
        this.name = name;
        this.description = description;
        this.genre = genre;
        this.releaseYear = releaseYear;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getGenre() { return genre; }
    public int getReleaseYear() { return releaseYear; }
}
