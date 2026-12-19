package com.streamforge.assistant.model;

/** A catalog title prepared for retrieval. */
public record TitleDocument(String titleId, String name, String genre, int releaseYear, String description) {

    public static TitleDocument from(TitleDto title) {
        return new TitleDocument(title.id(), title.name(), title.genre(), title.releaseYear(), title.description());
    }

    /** The text that gets embedded and searched. */
    public String embeddingText() {
        return name + ". " + genre + ". " + (description == null ? "" : description);
    }

    public String summary() {
        return name + " (" + releaseYear + ", " + genre + ")";
    }
}
