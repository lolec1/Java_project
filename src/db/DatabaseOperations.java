package db;

import model.KeyValue;
import java.util.ArrayList;

// Contract for database record operations
public interface DatabaseOperations {
    int addRecord(KeyValue[] data);
    int deleteRecord(KeyValue[] data);
    int deleteMultipleRecords(KeyValue[] data);
    int updateRecord(KeyValue[] conditions, KeyValue[] updates);
    ArrayList<ArrayList<String>> sortRecords(KeyValue[] data);
    ArrayList<ArrayList<String>> searchRecord(KeyValue[] data);
    ArrayList<ArrayList<String>> searchMultipleRecords(KeyValue[] data);
    ArrayList<ArrayList<String>> getAllRecords();
}
