package learning.advanced.io;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * 文件复制：NIO {@link FileChannel} + {@link ByteBuffer} 与经典 BIO 字节流对比（阶段二 · 模块四）。
 */
public final class NioFileCopy {

    /** 默认缓冲区大小（字节）。 */
    public static final int DEFAULT_BUFFER_SIZE = 8192;

    private NioFileCopy() {
        throw new AssertionError("No instances.");
    }

    /**
     * 使用 {@link FileChannel} 与 {@link ByteBuffer} 复制文件（堆内缓冲区）。
     *
     * @param source 源文件（须存在）
     * @param target 目标文件（父目录须存在或可创建）
     * @throws IOException IO 异常
     */
    public static void copyWithNioByteBuffer(Path source, Path target) throws IOException {
        try (FileChannel in = FileChannel.open(source, StandardOpenOption.READ);
                FileChannel out =
                        FileChannel.open(
                                target,
                                StandardOpenOption.WRITE,
                                StandardOpenOption.CREATE,
                                StandardOpenOption.TRUNCATE_EXISTING)) {
            ByteBuffer buffer = ByteBuffer.allocate(DEFAULT_BUFFER_SIZE);
            while (in.read(buffer) != -1) {
                buffer.flip();
                while (buffer.hasRemaining()) {
                    out.write(buffer);
                }
                buffer.clear();
            }
        }
    }

    /**
     * 使用传统 BIO：{@link InputStream} / {@link OutputStream} + 字节数组缓冲复制（用于与 NIO 对比）。
     *
     * @param source 源文件
     * @param target 目标文件
     * @throws IOException IO 异常
     */
    public static void copyWithBio(Path source, Path target) throws IOException {
        try (InputStream in = Files.newInputStream(source);
                OutputStream out = Files.newOutputStream(target)) {
            byte[] buf = new byte[DEFAULT_BUFFER_SIZE];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
        }
    }

    /**
     * 使用目标通道的 {@link FileChannel#transferFrom(ReadableByteChannel, long, long)} 批量传输（通常很快；与 ByteBuffer 循环互为补充）。
     *
     * @param source 源文件
     * @param target 目标文件
     * @throws IOException IO 异常
     */
    public static void copyWithTransferFrom(Path source, Path target) throws IOException {
        try (FileChannel in = FileChannel.open(source, StandardOpenOption.READ);
                FileChannel out =
                        FileChannel.open(
                                target,
                                StandardOpenOption.WRITE,
                                StandardOpenOption.CREATE,
                                StandardOpenOption.TRUNCATE_EXISTING)) {
            long size = in.size();
            long position = 0;
            while (position < size) {
                long transferred = out.transferFrom(in, position, size - position);
                if (transferred <= 0) {
                    break;
                }
                position += transferred;
            }
        }
    }
}
