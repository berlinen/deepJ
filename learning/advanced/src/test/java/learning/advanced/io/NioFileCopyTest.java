package learning.advanced.io;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("NioFileCopy")
class NioFileCopyTest {

    @Test
    void nio_byte_buffer_bio_and_transfer_produce_same_bytes(@TempDir Path dir) throws Exception {
        Path src = dir.resolve("src.bin");
        Path dst1 = dir.resolve("out1.bin");
        Path dst2 = dir.resolve("out2.bin");
        Path dst3 = dir.resolve("out3.bin");

        byte[] payload = new byte[32_000];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) (i % 251);
        }
        Files.write(src, payload);

        NioFileCopy.copyWithNioByteBuffer(src, dst1);
        NioFileCopy.copyWithBio(src, dst2);
        NioFileCopy.copyWithTransferFrom(src, dst3);

        assertEquals(-1L, Files.mismatch(src, dst1));
        assertEquals(-1L, Files.mismatch(src, dst2));
        assertEquals(-1L, Files.mismatch(src, dst3));
    }
}
