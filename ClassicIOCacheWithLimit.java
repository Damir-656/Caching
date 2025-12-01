import java.io.*;
import java.util.*;


public class ClassicIOCacheWithLimit {

   
    private final Map<String, FileCacheEntry> cache = new HashMap<>();

    
    private final int maxSize;

    
    private static class FileCacheEntry {
        String content;
        long lastReadTime;
        long lastModifiedTimeAtRead;

        FileCacheEntry(String content, long lastReadTime, long lastModifiedTimeAtRead) {
            this.content = content;
            this.lastReadTime = lastReadTime;
            this.lastModifiedTimeAtRead = lastModifiedTimeAtRead;
        }
    }

    

    public ClassicIOCacheWithLimit(int maxSize) {
        this.maxSize = maxSize;
    }

    public ClassicIOCacheWithLimit() {
        this(100);
    }

   

    public String readFile(String filePath) throws IOException {
        File file = new File(filePath);

        if (!file.exists()) {
            throw new FileNotFoundException("Файл не найден: " + filePath);
        }

        String absolute = file.getAbsolutePath();
        long currentModifiedTime = file.lastModified();

        FileCacheEntry entry = cache.get(absolute);

        
        if (entry != null && isCacheValid(entry, currentModifiedTime)) {
            entry.lastReadTime = System.currentTimeMillis();
            return entry.content;
        }

        
        return updateCache(file, absolute, currentModifiedTime);
    }

    

    private boolean isCacheValid(FileCacheEntry cachedEntry, long currentModifiedTime) {
        return cachedEntry.lastModifiedTimeAtRead == currentModifiedTime;
    }

    private String updateCache(File file, String absolutePath, long currentModifiedTime) throws IOException {
        String content = readFileContent(file);

        
        if (cache.size() >= maxSize) {
            evictLeastRecentlyUsed();
        }

        FileCacheEntry entry = new FileCacheEntry(
                content,
                System.currentTimeMillis(),
                currentModifiedTime
        );

        cache.put(absolutePath, entry);

        return content;
    }

    private String readFileContent(File file) throws IOException {
        StringBuilder builder = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(new FileReader(file), 8192)) { // 8KB buffer
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append(System.lineSeparator());
            }
        }

        return builder.toString();
    }

    
    private void evictLeastRecentlyUsed() {
        String oldestKey = null;
        long oldestTime = Long.MAX_VALUE;

        for (Map.Entry<String, FileCacheEntry> e : cache.entrySet()) {
            if (e.getValue().lastReadTime < oldestTime) {
                oldestTime = e.getValue().lastReadTime;
                oldestKey = e.getKey();
            }
        }

        if (oldestKey != null) {
            cache.remove(oldestKey);
        }
    }

    

    public void invalidate(String filePath) {
        File file = new File(filePath);
        cache.remove(file.getAbsolutePath());
    }

    public void invalidateAll() {
        cache.clear();
    }

    public boolean isCached(String filePath) {
        File file = new File(filePath);
        return cache.containsKey(file.getAbsolutePath());
    }

    public int getCachedFilesCount() {
        return cache.size();
    }

    

    public long getCacheSizeInMemory() {
        long size = 0;
        for (FileCacheEntry entry : cache.values()) {
            size += entry.content.length() * 2L;
        }
        return size;
    }

    public void printCacheStats() {
        System.out.println("------- Cache Stats --------");
        System.out.println("Файлов в кэше: " + cache.size());
        System.out.println("Размер в памяти: " + getCacheSizeInMemory() + " байт");
        System.out.println("Максимальный размер: " + maxSize);
        System.out.println("Список файлов:");

        for (Map.Entry<String, FileCacheEntry> e : cache.entrySet()) {
            System.out.println(" - " + e.getKey()
                    + " | размер=" + (e.getValue().content.length() * 2) + "B"
                    + " | last read: " + e.getValue().lastReadTime);
        }
        System.out.println("----------------------------");
    }

    

    public static void main(String[] args) throws Exception {
        ClassicIOCacheWithLimit cache = new ClassicIOCacheWithLimit(3);

      
        List<String> files = Arrays.asList("test1.txt", "test2.txt", "test3.txt", "test4.txt");

        for (String f : files) {
            try (FileWriter w = new FileWriter(f)) {
                w.write("Содержимое файла " + f + "\nВремя: " + System.currentTimeMillis());
            }
        }

        
        System.out.println(">>> Первое чтение test1 (с диска)");
        System.out.println(cache.readFile("test1.txt"));

        System.out.println("\n>>> Повторное чтение test1 (из кэша)");
        System.out.println(cache.readFile("test1.txt"));

        
        cache.readFile("test2.txt");
        cache.readFile("test3.txt");

        
        System.out.println("\n>>> Чтение test4 (вытеснение LRU)");
        cache.readFile("test4.txt");

        cache.printCacheStats();

        
        System.out.println("\n>>> test1 в кэше? " + cache.isCached("test1.txt"));

        
        cache.invalidate("test2.txt");
        System.out.println(">>> После invalidate test2:");
        cache.printCacheStats();

        cache.invalidateAll();
        System.out.println("\n>>> После очистки всего кэша:");
        cache.printCacheStats();

       
        for (String f : files) {
            new File(f).delete();
        }
    }
}
