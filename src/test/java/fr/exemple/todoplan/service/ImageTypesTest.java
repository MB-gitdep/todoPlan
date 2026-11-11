package fr.exemple.todoplan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ImageTypesTest {

    private static byte[] padded(int... head) {
        byte[] data = new byte[32];
        for (int i = 0; i < head.length; i++) {
            data[i] = (byte) head[i];
        }
        return data;
    }

    @Test
    void recognisesTheAcceptedFormatsFromTheirContent() {
        assertEquals("image/png", ImageTypes.detect(padded(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)));
        assertEquals("image/jpeg", ImageTypes.detect(padded(0xFF, 0xD8, 0xFF, 0xE0)));
        assertEquals("image/gif", ImageTypes.detect(padded('G', 'I', 'F', '8', '9', 'a')));
        assertEquals("image/gif", ImageTypes.detect(padded('G', 'I', 'F', '8', '7', 'a')));
        assertEquals("image/webp", ImageTypes.detect(padded('R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P')));
        assertEquals("image/x-icon", ImageTypes.detect(padded(0, 0, 1, 0, 1, 0)));
    }

    @Test
    void rejectsSvgHtmlAndOtherContent() {
        assertNull(ImageTypes.detect("<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>"
                .getBytes(StandardCharsets.UTF_8)));
        assertNull(ImageTypes.detect("<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8)));
        assertNull(ImageTypes.detect("MZ executable".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void rejectsNullAndTooShortData() {
        assertNull(ImageTypes.detect(null));
        assertNull(ImageTypes.detect(new byte[0]));
        assertNull(ImageTypes.detect(new byte[] {(byte) 0x89, 'P', 'N', 'G'}));
    }

    @Test
    void anIconWithZeroImagesIsRejected() {
        assertNull(ImageTypes.detect(padded(0, 0, 1, 0, 0, 0)));
    }
}
