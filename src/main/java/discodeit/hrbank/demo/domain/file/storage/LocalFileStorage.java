package discodeit.hrbank.demo.domain.file.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.NoSuchElementException;
import java.util.UUID;

import discodeit.hrbank.demo.domain.file.exception.FileStorageException;

@Component
public class LocalFileStorage implements FileStorage {

    private final Path rootPath;
    private final Path trashPath;
    private final Path backupPath;

    public LocalFileStorage(
            @Value("${hrbank.file.storage-path}") String storagePath
    ) {
        this.rootPath = Path.of(storagePath)
                .toAbsolutePath()
                .normalize();

        this.backupPath = rootPath.resolve(".hrbank");
        this.trashPath = rootPath.resolve(".trash");
    }

    @Override
    public String save(byte[] data) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "파일 데이터는 필수입니다."
            );
        }

        String storagePath = UUID.randomUUID().toString();
        Path targetPath = resolvePath(storagePath);

        try {
            Files.createDirectories(rootPath);
            Files.createFile(targetPath);

            try {
                Files.write(
                        targetPath,
                        data,
                        StandardOpenOption.WRITE
                );
            } catch (IOException | RuntimeException e) {
                try {
                    Files.deleteIfExists(targetPath);
                } catch (IOException | RuntimeException cleanupException) {
                    e.addSuppressed(cleanupException);
                }

                throw e;
            }

            return storagePath;

        } catch (IOException | SecurityException e) {
            throw new FileStorageException(
                    "파일 저장에 실패했습니다.", e
            );
        }
    }

    @Override
    public byte[] read(String storagePath) {
        Path targetPath = resolvePath(storagePath);

        try {
            return Files.readAllBytes(targetPath);

        } catch (NoSuchFileException e) {
            throw new NoSuchElementException(
                    "Stored file not found.", e
            );

        } catch (IOException | SecurityException e) {
            throw new FileStorageException(
                    "Failed to read file.", e
            );
        }
    }

    @Override
    public void delete(String storagePath) {
        Path targetPath = resolvePath(storagePath);

        try {
            Files.deleteIfExists(targetPath);
        } catch (IOException | SecurityException e) {
            throw new FileStorageException(
                    "파일 삭제에 실패했습니다.", e
            );
        }
    }

    @Override
    public boolean moveToTrash(String storagePath) {
        Path source = resolvePath(storagePath);
        Path target = resolveTrashPath(storagePath);

        try {
            Files.createDirectories(trashPath);

            if (Files.notExists(source, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
                    throw new FileStorageException(
                            "A pending deletion already exists."
                    );
                }

                return false;
            }

            if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
                throw new FileStorageException(
                        "Invalid stored file."
                );
            }

            Files.move(source, target);

            return true;

        } catch (IOException | SecurityException e) {
            throw new FileStorageException(
                    "Failed to move file to trash.", e
            );
        }
    }

    @Override
    public void restoreFromTrash(String storagePath) {
        Path source = resolveTrashPath(storagePath);
        Path target = resolvePath(storagePath);

        try {
            Files.move(source, target);

        } catch (NoSuchFileException e) {
            throw new FileStorageException(
                    "File to restore was not found.", e
            );
        } catch (IOException | SecurityException e) {
            throw new FileStorageException(
                    "Failed to restore file from trash.", e
            );
        }
    }

    @Override
    public void deleteFromTrash(String storagePath) {
        Path target = resolveTrashPath(storagePath);

        try {
            Files.deleteIfExists(target);

        } catch (IOException | SecurityException e) {
            throw new FileStorageException(
                    "Failed to delete file from trash.", e
            );
        }
    }

    private Path resolveTrashPath(String storagePath) {
        Path originalPath = resolvePath(storagePath);

        Path targetPath = trashPath
                .resolve(originalPath.getFileName())
                .normalize();

        if (!targetPath.startsWith(trashPath)
                || Files.isSymbolicLink(trashPath)) {
            throw new IllegalArgumentException(
                    "Invalid trash storage path."
            );
        }

        return targetPath;
    }

    private Path resolvePath(String storagePath) {
        if (storagePath == null) {
            throw new IllegalArgumentException("유효하지 않은 파일 저장 경로입니다.");
        }

        boolean isBackupFile =
                storagePath.matches("^hrbank_backup_(batch|manual)_\\d{8}_\\d{6}\\.csv$")
                        || storagePath.matches("^hrbank_backup_error_(batch|manual)_\\d{8}_\\d{6}\\.log$");

        boolean isValidFile =
                storagePath.matches("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
                        || isBackupFile;

        if (!isValidFile) {
            throw new IllegalArgumentException("유효하지 않은 파일 저장 경로입니다.");
        }

        Path basePath = isBackupFile ? backupPath : rootPath;
        Path targetPath = basePath.resolve(storagePath).normalize();

        if (!targetPath.startsWith(basePath)) {
            throw new IllegalArgumentException(
                    "허용되지 않는 파일 저장 경로입니다."
            );
        }

        return targetPath;
    }
}