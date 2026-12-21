package com.streamforge.catalog.artwork;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ArtworkPolicyTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};

    private static int statusOf(String contentType, byte[] data) {
        try {
            ArtworkPolicy.validate(contentType, data);
            return 200;
        } catch (ArtworkRejectedException e) {
            return e.status();
        }
    }

    @Test
    void acceptsGenuineJpegPngAndWebpAndReturnsTheExtension() {
        assertThat(ArtworkPolicy.validate("image/jpeg", JPEG)).isEqualTo("jpg");
        assertThat(ArtworkPolicy.validate("image/png", PNG)).isEqualTo("png");
        assertThat(ArtworkPolicy.validate("image/webp", WEBP)).isEqualTo("webp");
    }

    @Test
    void contentTypeIsCaseAndParameterInsensitive() {
        assertThat(ArtworkPolicy.normalise("IMAGE/PNG; charset=binary")).isEqualTo("image/png");
        assertThat(ArtworkPolicy.validate("Image/Png ; x=y", PNG)).isEqualTo("png");
    }

    @Test
    void rejectsUnsupportedTypesWith415() {
        assertThat(statusOf("image/gif", PNG)).isEqualTo(415);
        assertThat(statusOf("text/html", PNG)).isEqualTo(415);
        assertThat(statusOf(null, PNG)).isEqualTo(415);
    }

    @Test
    void rejectsFilesWhoseBytesDoNotMatchTheDeclaredType() {
        byte[] script = "<script>alert(1)</script>".getBytes();
        assertThat(statusOf("image/png", script)).isEqualTo(415);
        assertThat(statusOf("image/jpeg", PNG)).isEqualTo(415);
        assertThat(statusOf("image/webp", JPEG)).isEqualTo(415);
    }

    @Test
    void rejectsEmptyUploadsWith400() {
        assertThat(statusOf("image/png", new byte[0])).isEqualTo(400);
        assertThat(statusOf("image/png", null)).isEqualTo(400);
    }

    @Test
    void rejectsOversizeUploadsWith413ButAcceptsExactlyTheLimit() {
        byte[] atLimit = Arrays.copyOf(PNG, ArtworkPolicy.MAX_BYTES);
        byte[] overLimit = Arrays.copyOf(PNG, ArtworkPolicy.MAX_BYTES + 1);

        assertThat(statusOf("image/png", atLimit)).isEqualTo(200);
        assertThat(statusOf("image/png", overLimit)).isEqualTo(413);
    }

    @Test
    void truncatedSignaturesAreRejectedInsteadOfCrashing() {
        assertThat(statusOf("image/png", new byte[] {(byte) 0x89, 'P'})).isEqualTo(415);
        assertThat(statusOf("image/webp", new byte[] {'R', 'I', 'F', 'F'})).isEqualTo(415);
        assertThat(statusOf("image/jpeg", new byte[] {(byte) 0xFF})).isEqualTo(415);
    }

    @Test
    void keysAreScopedToTheTitleAndUnique() {
        UUID titleId = UUID.randomUUID();

        String first = ArtworkPolicy.keyFor(titleId, "png");
        String second = ArtworkPolicy.keyFor(titleId, "png");

        assertThat(first).startsWith("artwork/" + titleId + "/").endsWith(".png");
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void rejectionCarriesAReadableMessage() {
        assertThatThrownBy(() -> ArtworkPolicy.validate("image/gif", PNG))
                .isInstanceOf(ArtworkRejectedException.class)
                .hasMessageContaining("image/jpeg");
    }
}
