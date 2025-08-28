import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.Callable;

public class FileCopyTask implements Callable<Boolean> {
    private final File sourceFile;
    private final File destinationFile;
    private final FileCopyCallback callback;
    
    public interface FileCopyCallback {
        void onProgress(String fileName, boolean success);
        void onError(String fileName, String error);
    }
    
    public FileCopyTask(File sourceFile, File destinationFile, FileCopyCallback callback) {
        this.sourceFile = sourceFile;
        this.destinationFile = destinationFile;
        this.callback = callback;
    }
    
    @Override
    public Boolean call() throws Exception {
        try {
            // Создаём родительские директории если они не существуют
            if (!destinationFile.getParentFile().exists()) {
                destinationFile.getParentFile().mkdirs();
            }
            
            // Копируем файл
            Files.copy(sourceFile.toPath(), destinationFile.toPath(), 
                      StandardCopyOption.REPLACE_EXISTING);
            
            // Уведомляем о успешном копировании
            if (callback != null) {
                callback.onProgress(sourceFile.getName(), true);
            }
            
            return true;
            
        } catch (IOException e) {
            // Уведомляем об ошибке
            if (callback != null) {
                callback.onError(sourceFile.getName(), e.getMessage());
            }
            return false;
        }
    }
}
