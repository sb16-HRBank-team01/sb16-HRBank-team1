package discodeit.hrbank.demo.domain.file.storage;

import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Component
public class LocalFileStorage implements FileStorage {

    private final Path rootPath;
    private final Path trashPath;

    public LocalFileStorage(
            @Value("${hrbank.file.storage-path}") String storagePath
    ) {
        this.rootPath = Path.of(storagePath)
                .toAbsolutePath()
                .normalize();

        this.trashPath = rootPath.resolve(".trash");
    }

    @Override
    public String save(byte[] data) {
        if (data == null) {
            throw new BusinessLogicException(
                    ExceptionCode.FILE_DATA_REQUIRED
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
            throw new BusinessLogicException(
                    ExceptionCode.FILE_SAVE_FAILED, e
            );
        }
    }

    @Override
    public byte[] read(String storagePath) {
        Path targetPath = resolvePath(storagePath);

        try {
            return Files.readAllBytes(targetPath);

        } catch (NoSuchFileException e) {
            throw new BusinessLogicException(
                    ExceptionCode.STORED_FILE_NOT_FOUND, e
            );

        } catch (IOException | SecurityException e) {
            throw new BusinessLogicException(
                    ExceptionCode.FILE_READ_FAILED, e
            );
        }
    }

    @Override
    public void delete(String storagePath) {
        Path targetPath = resolvePath(storagePath);

        try {
            Files.deleteIfExists(targetPath);
        } catch (IOException | SecurityException e) {
            throw new BusinessLogicException(
                    ExceptionCode.FILE_DELETE_FAILED, e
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
                    throw new BusinessLogicException(
                            ExceptionCode.FILE_PENDING_DELETION_EXISTS
                    );
                }

                return false;
            }

            if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
                throw new BusinessLogicException(
                        ExceptionCode.INVALID_STORED_FILE
                );
            }

            Files.move(source, target);

            return true;

        } catch (IOException | SecurityException e) {
            throw new BusinessLogicException(
                    ExceptionCode.FILE_TRASH_MOVE_FAILED, e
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
            throw new BusinessLogicException(
                    ExceptionCode.FILE_RESTORE_NOT_FOUND, e
            );
        } catch (IOException | SecurityException e) {
            throw new BusinessLogicException(
                    ExceptionCode.FILE_RESTORE_FAILED, e
            );
        }
    }

    @Override
    public void deleteFromTrash(String storagePath) {
        Path target = resolveTrashPath(storagePath);

        try {
            Files.deleteIfExists(target);

        } catch (IOException | SecurityException e) {
            throw new BusinessLogicException(
                    ExceptionCode.FILE_TRASH_DELETE_FAILED, e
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
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_TRASH_STORAGE_PATH
            );
        }

        return targetPath;
    }

    private Path resolvePath(String storagePath) {
        if (storagePath == null ||
                !storagePath.matches(
                        "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
                )) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_FILE_STORAGE_PATH
            );
        }

        Path targetPath = rootPath
                .resolve(storagePath)
                .normalize();

        if (!targetPath.startsWith(rootPath)) {
            throw new BusinessLogicException(
                    ExceptionCode.FORBIDDEN_FILE_STORAGE_PATH
            );
        }

        return targetPath;
    }
}