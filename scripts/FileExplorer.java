package scripts;

import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JScrollPane;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JButton;
import javax.swing.JProgressBar;
import javax.swing.JOptionPane;
import javax.swing.BorderFactory;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileExplorer extends JFrame {
    private JTable leftTable, rightTable;
    private DefaultTableModel leftModel, rightModel;
    private File leftCurrentDir, rightCurrentDir;
    private JLabel leftPathLabel, rightPathLabel;
    private JProgressBar progressBar;
    private JLabel statusLabel;
    private ExecutorService executorService;
    private List<File> selectedFiles;

    public FileExplorer() {
        setTitle("File Explorer - Total Commander Style");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        
        executorService = Executors.newFixedThreadPool(4);
        selectedFiles = new ArrayList<>();
        
        initializeComponents();
        setupLayout();
        setupEventHandlers();
        
        // Инициализация с домашней директорией
        leftCurrentDir = new File(System.getProperty("user.home"));
        rightCurrentDir = new File(System.getProperty("user.home"));
        
        refreshLeftPanel();
        refreshRightPanel();
    }

    private void initializeComponents() {
        // Создание таблиц для файлов
        String[] columnNames = {"Имя", "Расширение", "Размер", "Дата", "Атрибуты"};
        
        leftModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        rightModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        leftTable = new JTable(leftModel);
        rightTable = new JTable(rightModel);
        
        // Настройка таблиц
        setupTable(leftTable);
        setupTable(rightTable);
        
        // Метки путей
        leftPathLabel = new JLabel();
        rightPathLabel = new JLabel();
        leftPathLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        rightPathLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        
        // Прогресс бар и статус
        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setVisible(false);
        
        statusLabel = new JLabel("Готов");
        statusLabel.setBorder(BorderFactory.createLoweredBevelBorder());
    }

    private void setupTable(JTable table) {
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setRowSelectionAllowed(true);
        table.setColumnSelectionAllowed(false);
        table.getTableHeader().setReorderingAllowed(false);
        
        // Настройка ширины колонок
        table.getColumnModel().getColumn(0).setPreferredWidth(200); // Имя
        table.getColumnModel().getColumn(1).setPreferredWidth(80);  // Расширение
        table.getColumnModel().getColumn(2).setPreferredWidth(100); // Размер
        table.getColumnModel().getColumn(3).setPreferredWidth(120); // Дата
        table.getColumnModel().getColumn(4).setPreferredWidth(80);  // Атрибуты
    }

    private void setupLayout() {
        setLayout(new BorderLayout());
        
        // Главная панель с двумя панелями файлов
        JPanel mainPanel = new JPanel(new GridLayout(1, 2, 5, 0));
        
        // Левая панель
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder("Левая панель"));
        leftPanel.add(leftPathLabel, BorderLayout.NORTH);
        leftPanel.add(new JScrollPane(leftTable), BorderLayout.CENTER);
        
        // Правая панель
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createTitledBorder("Правая панель"));
        rightPanel.add(rightPathLabel, BorderLayout.NORTH);
        rightPanel.add(new JScrollPane(rightTable), BorderLayout.CENTER);
        
        mainPanel.add(leftPanel);
        mainPanel.add(rightPanel);
        
        // Панель кнопок (как в Total Commander)
        JPanel buttonPanel = new JPanel(new FlowLayout());
        
        JButton f3Button = new JButton("F3 Просмотр");
        JButton f4Button = new JButton("F4 Редактор");
        JButton f5Button = new JButton("F5 Копировать");
        JButton f6Button = new JButton("F6 Переместить");
        JButton f7Button = new JButton("F7 Папка");
        JButton f8Button = new JButton("F8 Удалить");
        JButton exitButton = new JButton("Alt+F4 Выход");
        
        buttonPanel.add(f3Button);
        buttonPanel.add(f4Button);
        buttonPanel.add(f5Button);
        buttonPanel.add(f6Button);
        buttonPanel.add(f7Button);
        buttonPanel.add(f8Button);
        buttonPanel.add(exitButton);
        
        // Панель статуса
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.add(progressBar, BorderLayout.CENTER);
        statusPanel.add(statusLabel, BorderLayout.SOUTH);
        
        add(mainPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
        add(statusPanel, BorderLayout.PAGE_END);
        
        // Обработчики кнопок
        f5Button.addActionListener(e -> copyFiles());
        f7Button.addActionListener(e -> createFolder());
        f8Button.addActionListener(e -> deleteFiles());
        exitButton.addActionListener(e -> System.exit(0));
    }

    private void setupEventHandlers() {
        // Двойной клик для навигации
        leftTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    navigateLeft();
                }
            }
        });
        
        rightTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    navigateRight();
                }
            }
        });
    }

    private void refreshLeftPanel() {
        refreshPanel(leftModel, leftCurrentDir, leftPathLabel);
    }

    private void refreshRightPanel() {
        refreshPanel(rightModel, rightCurrentDir, rightPathLabel);
    }

    private void refreshPanel(DefaultTableModel model, File directory, JLabel pathLabel) {
        model.setRowCount(0);
        pathLabel.setText(directory.getAbsolutePath());
        
        if (directory.exists() && directory.isDirectory()) {
            // Добавляем ".." для возврата в родительскую папку
            if (directory.getParent() != null) {
                model.addRow(new Object[]{"..", "<DIR>", "", "", ""});
            }
            
            File[] files = directory.listFiles();
            if (files != null) {
                SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm");
                
                for (File file : files) {
                    String name = file.getName();
                    String extension = "";
                    String size = "";
                    String date = dateFormat.format(new Date(file.lastModified()));
                    String attributes = "";
                    
                    if (file.isDirectory()) {
                        extension = "<DIR>";
                        attributes = "D";
                    } else {
                        int dotIndex = name.lastIndexOf('.');
                        if (dotIndex > 0) {
                            extension = name.substring(dotIndex + 1).toUpperCase();
                        }
                        size = formatFileSize(file.length());
                        if (file.isHidden()) attributes += "H";
                        if (!file.canWrite()) attributes += "R";
                    }
                    
                    model.addRow(new Object[]{name, extension, size, date, attributes});
                }
            }
        }
    }

    private String formatFileSize(long size) {
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0);
        if (size < 1024 * 1024 * 1024) return String.format("%.1f MB", size / (1024.0 * 1024));
        return String.format("%.1f GB", size / (1024.0 * 1024 * 1024));
    }

    private void navigateLeft() {
        int selectedRow = leftTable.getSelectedRow();
        if (selectedRow >= 0) {
            String fileName = (String) leftModel.getValueAt(selectedRow, 0);
            if ("..".equals(fileName)) {
                leftCurrentDir = leftCurrentDir.getParentFile();
            } else {
                File newDir = new File(leftCurrentDir, fileName);
                if (newDir.isDirectory()) {
                    leftCurrentDir = newDir;
                }
            }
            refreshLeftPanel();
        }
    }

    private void navigateRight() {
        int selectedRow = rightTable.getSelectedRow();
        if (selectedRow >= 0) {
            String fileName = (String) rightModel.getValueAt(selectedRow, 0);
            if ("..".equals(fileName)) {
                rightCurrentDir = rightCurrentDir.getParentFile();
            } else {
                File newDir = new File(rightCurrentDir, fileName);
                if (newDir.isDirectory()) {
                    rightCurrentDir = newDir;
                }
            }
            refreshRightPanel();
        }
    }

    private void copyFiles() {
        int[] selectedRows = leftTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Выберите файлы для копирования");
            return;
        }
        
        List<File> filesToCopy = new ArrayList<>();
        for (int row : selectedRows) {
            String fileName = (String) leftModel.getValueAt(row, 0);
            if (!"..".equals(fileName)) {
                File file = new File(leftCurrentDir, fileName);
                if (file.exists()) {
                    filesToCopy.add(file);
                }
            }
        }
        
        if (filesToCopy.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Нет файлов для копирования");
            return;
        }
        
        // Многопоточное копирование
        SwingWorker<Void, Integer> copyWorker = new SwingWorker<Void, Integer>() {
            @Override
            protected Void doInBackground() throws Exception {
                progressBar.setVisible(true);
                progressBar.setMaximum(filesToCopy.size());
                progressBar.setValue(0);
                
                for (int i = 0; i < filesToCopy.size(); i++) {
                    File sourceFile = filesToCopy.get(i);
                    File destFile = new File(rightCurrentDir, sourceFile.getName());
                    
                    statusLabel.setText("Копирование: " + sourceFile.getName());
                    
                    try {
                        if (sourceFile.isDirectory()) {
                            copyDirectory(sourceFile.toPath(), destFile.toPath());
                        } else {
                            Files.copy(sourceFile.toPath(), destFile.toPath(), 
                                     StandardCopyOption.REPLACE_EXISTING);
                        }
                    } catch (IOException e) {
                        SwingUtilities.invokeLater(() -> 
                            JOptionPane.showMessageDialog(FileExplorer.this, 
                                "Ошибка копирования " + sourceFile.getName() + ": " + e.getMessage()));
                    }
                    
                    publish(i + 1);
                }
                
                return null;
            }
            
            @Override
            protected void process(List<Integer> chunks) {
                for (Integer progress : chunks) {
                    progressBar.setValue(progress);
                    progressBar.setString(progress + " из " + filesToCopy.size());
                }
            }
            
            @Override
            protected void done() {
                progressBar.setVisible(false);
                statusLabel.setText("Копирование завершено");
                refreshRightPanel();
            }
        };
        
        copyWorker.execute();
    }

    private void copyDirectory(Path source, Path target) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, java.nio.file.attribute.BasicFileAttributes attrs) throws IOException {
                Path targetDir = target.resolve(source.relativize(dir));
                Files.createDirectories(targetDir);
                return FileVisitResult.CONTINUE;
            }
            
            @Override
            public FileVisitResult visitFile(Path file, java.nio.file.attribute.BasicFileAttributes attrs) throws IOException {
                Files.copy(file, target.resolve(source.relativize(file)), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void createFolder() {
        String folderName = JOptionPane.showInputDialog(this, "Введите имя папки:");
        if (folderName != null && !folderName.trim().isEmpty()) {
            File newFolder = new File(rightCurrentDir, folderName.trim());
            if (newFolder.mkdir()) {
                refreshRightPanel();
                statusLabel.setText("Папка создана: " + folderName);
            } else {
                JOptionPane.showMessageDialog(this, "Не удалось создать папку");
            }
        }
    }

    private void deleteFiles() {
        int[] selectedRows = leftTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Выберите файлы для удаления");
            return;
        }
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Удалить выбранные файлы?", "Подтверждение", 
            JOptionPane.YES_NO_OPTION);
            
        if (confirm == JOptionPane.YES_OPTION) {
            for (int row : selectedRows) {
                String fileName = (String) leftModel.getValueAt(row, 0);
                if (!"..".equals(fileName)) {
                    File file = new File(leftCurrentDir, fileName);
                    if (file.exists()) {
                        if (file.isDirectory()) {
                            deleteDirectory(file);
                        } else {
                            file.delete();
                        }
                    }
                }
            }
            refreshLeftPanel();
            statusLabel.setText("Файлы удалены");
        }
    }

    private void deleteDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            new FileExplorer().setVisible(true);
        });
    }
}
