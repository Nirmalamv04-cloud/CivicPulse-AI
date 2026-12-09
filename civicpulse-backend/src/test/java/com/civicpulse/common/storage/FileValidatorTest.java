package com.civicpulse.common.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.civicpulse.common.exception.InvalidFileException;
import com.civicpulse.support.TestProperties;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class FileValidatorTest {

    private final FileValidator validator = new FileValidator(TestProperties.create());

    private static byte[] jpeg() {
        byte[] b = new byte[64];
        b[0] = (byte) 0xFF;
        b[1] = (byte) 0xD8;
        b[2] = (byte) 0xFF;
        b[3] = (byte) 0xE0;
        return b;
    }

    private static byte[] png() {
        byte[] b = new byte[64];
        byte[] sig = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(sig, 0, b, 0, sig.length);
        return b;
    }

    @Test
    void acceptsRealJpeg() {
        FileValidator.ValidatedFile v = validator.validate(new MockMultipartFile("f", "pothole.jpg", "image/jpeg", jpeg()));
        assertThat(v.contentType()).isEqualTo("image/jpeg");
        assertThat(v.extension()).isEqualTo("jpg");
        assertThat(v.safeName()).isEqualTo("pothole.jpg");
    }

    @Test
    void acceptsRealPng() {
        assertThat(validator.validate(new MockMultipartFile("f", "a.png", "image/png", png())).extension())
                .isEqualTo("png");
    }

    @Test
    void rejectsScriptDisguisedAsImage() {
        byte[] html = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> validator.validate(new MockMultipartFile("f", "evil.jpg", "image/jpeg", html)))
                .isInstanceOf(InvalidFileException.class);
    }

    @Test
    void rejectsDeclaredTypeThatDoesNotMatchContent() {
        assertThatThrownBy(() -> validator.validate(new MockMultipartFile("f", "a.png", "image/png", jpeg())))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    void rejectsEmptyFile() {
        assertThatThrownBy(() -> validator.validate(new MockMultipartFile("f", "a.jpg", "image/jpeg", new byte[0])))
                .isInstanceOf(InvalidFileException.class);
    }

    @Test
    void rejectsOversizedFile() {
        byte[] big = new byte[11 * 1024 * 1024];
        big[0] = (byte) 0xFF;
        big[1] = (byte) 0xD8;
        big[2] = (byte) 0xFF;
        assertThatThrownBy(() -> validator.validate(new MockMultipartFile("f", "big.jpg", "image/jpeg", big)))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("maximum");
    }

    @Test
    void stripsPathFromClientFileName() {
        FileValidator.ValidatedFile v =
                validator.validate(new MockMultipartFile("f", "../../etc/evil.jpg", "image/jpeg", jpeg()));
        assertThat(v.safeName()).isEqualTo("evil.jpg");
    }
}
