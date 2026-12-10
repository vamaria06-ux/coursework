package org.example.storage;

import org.example.model.DataRecord;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class StorageCoordinator {

    public synchronized void save(
            DataStorage storage,
            List<DataRecord> records,
            WriteMode mode)  throws IOException {
        storage.save(records, mode);
    }

    public synchronized List<DataRecord> readAll(
            DataStorage storage) throws IOException {

        return storage.readAll();
    }
}
