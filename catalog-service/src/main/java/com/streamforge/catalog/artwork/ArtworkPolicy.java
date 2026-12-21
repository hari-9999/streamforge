package com.streamforge.catalog.artwork;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Rules for accepted artwork. Pure logic, so it is easy to test without S3 or Spring. */
public final class ArtworkPolicy {
    public static final int MAX_BYTES = 5 * 1024 * 1024;

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private ArtworkPolicy() {}

    /** "IMAGE/PNG; charset=binary" becomes "image/png". */
    public static String normalise(String contentType) {
        if (contentType == null) {
            return "";
        }
        int semicolon = contentType.indexOf(';');
        String base = semicolon >= 0 ? contentType.substring(0, semicolon) : contentType;
        return base.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Checks the declared type, the size, and the file's first bytes (the header can be forged, the bytes are
     * harder to fake). Returns the file extension to store the image under.
     */
    public static String validate(String contentType, byte[] data) {
        String type = normalise(contentType);
        String extension = EXTENSIONS.get(type);
        if (extension == null) {
            throw new ArtworkRejectedException(415, "Artwork must be image/jpeg, image/png or image/webp");
        }
        if (data == null || data.length == 0) {
            throw new ArtworkRejectedException(400, "The image is empty");
        }
        if (data.length > MAX_BYTES) {
            throw new ArtworkRejectedException(413, "The image is larger than 5 MB");
        }
        if (!matchesSignature(type, data)) {
            throw new ArtworkRejectedException(415, "The file content does not look like " + type);
        }
        return extension;
    }

    public static String keyFor(UUID titleId, String extension) {
        return "artwork/" + titleId + "/" + UUID.randomUUID() + "." + extension;
    }

    private static boolean matchesSignature(String type, byte[] d) {
        return switch (type) {
            case "image/jpeg" -> d.length >= 3 && unsigned(d[0]) == 0xFF && unsigned(d[1]) == 0xD8 && unsigned(d[2]) == 0xFF;
            case "image/png" -> startsWith(d, 0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
            case "image/webp" -> d.length >= 12
                    && startsWith(d, 0, 'R', 'I', 'F', 'F')
                    && startsWith(d, 8, 'W', 'E', 'B', 'P');
            default -> false;
        };
    }

    private static int unsigned(byte b) {
        return b & 0xFF;
    }

    private static boolean startsWith(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (unsigned(data[offset + i]) != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
