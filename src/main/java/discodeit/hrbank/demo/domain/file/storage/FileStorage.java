package discodeit.hrbank.demo.domain.file.storage;

public interface FileStorage {

    String save(byte[] data);

    byte[] read(String storagePath);

    void delete(String storagePath);

    boolean moveToTrash(String storagePath);

    void restoreFromTrash(String storagePath);

    void deleteFromTrash(String storagePath);
}