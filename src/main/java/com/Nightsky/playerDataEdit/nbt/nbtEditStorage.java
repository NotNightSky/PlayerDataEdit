package com.Nightsky.playerDataEdit.nbt;

import com.Nightsky.playerDataEdit.PlayerDataEdit;
import de.tr7zw.nbtapi.NBT;
import de.tr7zw.nbtapi.iface.ReadWriteNBT;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class nbtEditStorage {

    private static final DateTimeFormatter BACKUP_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private nbtEditStorage() {
    }

    public static ReadWriteNBT read(Path dataFile) throws IOException {
        return NBT.readFile(dataFile.toFile());
    }

    public static Path writeWithBackup(Path dataFile, ReadWriteNBT root, UUID targetId) throws IOException {
        Path tempFile = Files.createTempFile(dataFile.getParent(), dataFile.getFileName().toString(), ".tmp");
        boolean moved = false;
        try {
            NBT.writeFile(tempFile.toFile(), root);
            Path backup = createBackup(dataFile, targetId);
            try {
                Files.move(tempFile, dataFile,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
            return backup;
        } finally {
            if (!moved) {
                Files.deleteIfExists(tempFile);
            }
        }
    }

    private static Path createBackup(Path dataFile, UUID targetId) throws IOException {
        PlayerDataEdit plugin = JavaPlugin.getPlugin(PlayerDataEdit.class);
        Path backupDirectory = plugin.getDataFolder().toPath().resolve("backups");
        Files.createDirectories(backupDirectory);

        String timestamp = BACKUP_TIMESTAMP.format(LocalDateTime.now());
        Path backup = backupDirectory.resolve(targetId + "-" + timestamp + ".dat");
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = backupDirectory.resolve(targetId + "-" + timestamp + "-" + suffix + ".dat");
            suffix++;
        }
        Files.copy(dataFile, backup);
        return backup;
    }
}
