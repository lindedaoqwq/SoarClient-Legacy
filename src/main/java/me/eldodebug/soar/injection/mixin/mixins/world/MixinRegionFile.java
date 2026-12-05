package me.eldodebug.soar.injection.mixin.mixins.world;

import java.io.RandomAccessFile;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import me.eldodebug.soar.logger.SoarLogger;
import net.minecraft.world.chunk.storage.RegionFile;

/**
 * Vanilla 1.8.9 RegionFile constructor bug: sectorFree is sized as
 * {@code (int) dataFile.length() / 4096}, but the constructor then marks the
 * two header sectors with set(0) and set(1). A region file truncated to
 * exactly 4096 bytes (only the offset table survived, which happens after a
 * hard kill / disk-full on iOS) makes size == 1 and the second set throws
 * IndexOutOfBoundsException while the integrated server loads a chunk.
 *
 * Padding the file to at least two header sectors before the original
 * constructor runs gives sectorFree a size of at least 2. The offset table is
 * left untouched; missing chunks are simply reported as not present.
 */
@Mixin(RegionFile.class)
public class MixinRegionFile {

	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/io/RandomAccessFile;length()J", ordinal = 0))
	private long soar$ensureMinimumRegionSize(RandomAccessFile file) {

		try {
			long length = file.length();

			// 4096 bytes means the offset table exists but the timestamp
			// table (and therefore the second header sector) is missing.
			// Shorter files are formatted by the original constructor, so
			// leave those untouched.
			if (length >= 4096L && length < 8192L) {
				file.setLength(8192L);
				SoarLogger.warn("Padded truncated region file from " + length + " to 8192 bytes");
				return 8192L;
			}

			return length;

		} catch (Throwable t) {
			SoarLogger.error("Failed to pad truncated region file", new Exception(t));
			return 0L;
		}
	}
}
