package com.streamforge.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/titles")
public class TitleController {

    public record CreateTitleRequest(
            @NotBlank String name,
            @Size(max = 2000) String description,
            @NotBlank String genre,
            @Min(1900) @Max(2100) int releaseYear) {}

    private final TitleRepository repository;

    public TitleController(TitleRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Title> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Title get(@PathVariable UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Title not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Title create(@Valid @RequestBody CreateTitleRequest req) {
        return repository.save(new Title(req.name(), req.description(), req.genre(), req.releaseYear()));
    }
}
