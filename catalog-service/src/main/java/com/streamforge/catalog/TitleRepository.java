package com.streamforge.catalog;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TitleRepository extends JpaRepository<Title, UUID> {
}
