package discodeit.hrbank.demo.domain.file.storage;

public interface FileStorage {

    String save(byte[] data);

    void delete(String storagePath);
}