package org.example.storage;

import org.example.model.DataRecord;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StorageCoordinator {

    public synchronized void save(
            DataStorage storage,
            List<DataRecord> records,
            WriteMode mode) {
        try {
            storage.save(records, mode);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to save polling results", e
            );
        }
    }
}
