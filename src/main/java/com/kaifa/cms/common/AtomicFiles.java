package com.kaifa.cms.common;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 写文件：先写到同一个文件夹里的临时文件，写完再一下子换上去，读的人不会读到写了一半的文件。
 * 两个人同时写同一个文件（比如同时发布，都要重写首页）时排队一个一个换，不会互相写乱，
 * Windows 上也不会因为两个同时换同一个文件而失败；最后留下的是后写的那份完整的。
 * 临时文件每次起一个不重复的名字。
 */
public final class AtomicFiles {

    /** 按文件位置分到这么多把锁上：同一个文件一定用同一把锁，不同的文件大多不用互相等 */
    private static final int LOCK_COUNT = 64;
    private static final Object[] LOCKS = new Object[LOCK_COUNT];

    static {
        for (int i = 0; i < LOCK_COUNT; i++) {
            LOCKS[i] = new Object();
        }
    }

    private AtomicFiles() {
    }

    public static void write(Path target, byte[] data) throws IOException {
        write(target, temp -> Files.write(temp, data));
    }

    /** 把 data 里的内容一路读一路写进文件，内容不整个放进内存。大文件用 */
    public static void write(Path target, InputStream data) throws IOException {
        write(target, temp -> Files.copy(data, temp, StandardCopyOption.REPLACE_EXISTING));
    }

    private interface TempWriter {
        void writeTo(Path temp) throws IOException;
    }

    private static void write(Path target, TempWriter writer) throws IOException {
        Path file = target.toAbsolutePath().normalize();
        Path folder = file.getParent();
        Files.createDirectories(folder);
        Path temp = Files.createTempFile(folder, "." + file.getFileName(), ".tmp");
        try {
            writer.writeTo(temp);
            synchronized (LOCKS[Math.floorMod(file.hashCode(), LOCK_COUNT)]) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
