import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileExplorer extends JFrame {
    private JTree fileTree;
    private JList<File> fileList;
    private DefaultListModel<File> listModel;
    private JProgressBar progressBar;
    private JLabel statusLabel;
    private ExecutorService executorService;
    private JButton copyButton;
    private JButton selectDestinationButton;
    private File destinationFolder;

    public FileExplorer() {
        setTitle("File Explorer - Total Commander Style");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);
        
        executorService = Executors.newFixedThreadPool(4);
        
        initializeComponents();
        setupLayout();
        setupEventHandlers();
        
        loadFileTree();
    }

    private void initializeComponents() {
        // File tree on the left
        fileTree = new JTree();
        fileTree.setRootVisible(false);
        
        // List of selected files
        listModel = new DefaultListModel<>();
        fileList = new JList<>(listModel);
        fileList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        
        // Control buttons
        copyButton = new JButton("Copy Files");
        selectDestinationButton = new JButton("Select Destination");
        JButton addFileButton = new JButton("Add File");
        JButton removeFileButton = new JButton("Remove from List");
        JButton clearListButton = new JButton("Clear List");
        
        // Progress bar and status
        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        statusLabel = new JLabel("Ready");
        
        // Button setup
        copyButton.setEnabled(false);
        
        // Button handlers
        addFileButton.addActionListener(e -> addSelectedFile());
        removeFileButton.addActionListener(e -> removeSelectedFiles());
        clearListButton.addActionListener(e -> listModel.clear());
        selectDestinationButton.addActionListener(e -> selectDestinationFolder());
        copyButton.addActionListener(e -> startCopyOperation());
    }

    private void setupLayout() {
        setLayout(new BorderLayout());
        
        // Left panel - file tree
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder("File System"));
        leftPanel.add(new JScrollPane(fileTree), BorderLayout.CENTER);
        leftPanel.setPreferredSize(new Dimension(300, 0));
        
        // Center panel - files to copy
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBorder(BorderFactory.createTitledBorder("Files to Copy"));
        centerPanel.add(new JScrollPane(fileList), BorderLayout.CENTER);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(new JButton("Add File") {{ addActionListener(e -> addSelectedFile()); }});
        buttonPanel.add(new JButton("Remove from List") {{ addActionListener(e -> removeSelectedFiles()); }});
        buttonPanel.add(new JButton("Clear List") {{ addActionListener(e -> listModel.clear()); }});
        
        centerPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        // Right panel - copy control
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createTitledBorder("Copy Control"));
        rightPanel.setPreferredSize(new Dimension(250, 0));
        
        JPanel controlPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        controlPanel.add(selectDestinationButton);
        controlPanel.add(copyButton);
        
        JLabel destLabel = new JLabel("No destination selected");
        destLabel.setForeground(Color.RED);
        
        rightPanel.add(controlPanel, BorderLayout.NORTH);
        rightPanel.add(destLabel, BorderLayout.CENTER);
        
        // Bottom panel - progress and status
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(progressBar, BorderLayout.CENTER);
        bottomPanel.add(statusLabel, BorderLayout.SOUTH);
        
        // Add panels
        add(leftPanel, BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void setupEventHandlers() {
        fileTree.addTreeSelectionListener(e -> {
            TreePath path = e.getPath();
            if (path != null) {
                DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
                if (node.getUserObject() instanceof File) {
                    File selectedFile = (File) node.getUserObject();
                    statusLabel.setText("Selected: " + selectedFile.getAbsolutePath());
                }
            }
        });
    }

    private void loadFileTree() {
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("Computer");
        
        // Add root drives
        File[] roots = File.listRoots();
        for (File fileRoot : roots) {
            DefaultMutableTreeNode driveNode = new DefaultMutableTreeNode(fileRoot);
            root.add(driveNode);
            loadDirectory(driveNode, fileRoot, 2); // Load only 2 levels for performance
        }
        
        fileTree.setModel(new DefaultTreeModel(root));
        
        // Expand first level
        for (int i = 0; i < fileTree.getRowCount(); i++) {
            fileTree.expandRow(i);
        }
    }

    private void loadDirectory(DefaultMutableTreeNode parentNode, File directory, int depth) {
        if (depth <= 0 || !directory.isDirectory()) return;
        
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory() && !file.isHidden()) {
                    DefaultMutableTreeNode childNode = new DefaultMutableTreeNode(file);
                    parentNode.add(childNode);
                    loadDirectory(childNode, file, depth - 1);
                }
            }
        }
    }

    private void addSelectedFile() {
        TreePath path = fileTree.getSelectionPath();
        if (path != null) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
            if (node.getUserObject() instanceof File) {
                File selectedFile = (File) node.getUserObject();
                
                // If it's a folder, add all files from it
                if (selectedFile.isDirectory()) {
                    addFilesFromDirectory(selectedFile);
                } else {
                    // Check that file is not already added
                    if (!listModel.contains(selectedFile)) {
                        listModel.addElement(selectedFile);
                        statusLabel.setText("Added file: " + selectedFile.getName());
                    }
                }
                updateCopyButtonState();
            }
        }
    }

    private void addFilesFromDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile() && !listModel.contains(file)) {
                    listModel.addElement(file);
                }
            }
            statusLabel.setText("Added files from folder: " + files.length);
        }
    }

    private void removeSelectedFiles() {
        int[] selectedIndices = fileList.getSelectedIndices();
        for (int i = selectedIndices.length - 1; i >= 0; i--) {
            listModel.remove(selectedIndices[i]);
        }
        updateCopyButtonState();
        statusLabel.setText("Files removed from list");
    }

    private void selectDestinationFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("Select Destination Folder");
        
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            destinationFolder = chooser.getSelectedFile();
            updateCopyButtonState();
            statusLabel.setText("Destination folder: " + destinationFolder.getAbsolutePath());
            
            // Update label in right panel
            Component[] components = ((JPanel) getContentPane().getComponent(2)).getComponents();
            for (Component comp : components) {
                if (comp instanceof JLabel) {
                    ((JLabel) comp).setText("<html>Destination folder:<br>" + destinationFolder.getName() + "</html>");
                    ((JLabel) comp).setForeground(Color.BLACK);
                    break;
                }
            }
        }
    }

    private void updateCopyButtonState() {
        copyButton.setEnabled(listModel.getSize() > 0 && destinationFolder != null);
    }

    private void startCopyOperation() {
        if (listModel.getSize() == 0 || destinationFolder == null) {
            return;
        }

        copyButton.setEnabled(false);
        progressBar.setValue(0);
        progressBar.setMaximum(listModel.getSize());
        
        // Create copy task in separate thread
        SwingWorker<Void, Integer> copyWorker = new SwingWorker<Void, Integer>() {
            @Override
            protected Void doInBackground() throws Exception {
                for (int i = 0; i < listModel.getSize(); i++) {
                    File sourceFile = listModel.getElementAt(i);
                    File destFile = new File(destinationFolder, sourceFile.getName());
                    
                    try {
                        // Use multithreaded copying through ExecutorService
                        final int index = i;
                        executorService.submit(() -> {
                            try {
                                Files.copy(sourceFile.toPath(), destFile.toPath(), 
                                         StandardCopyOption.REPLACE_EXISTING);
                                
                                SwingUtilities.invokeLater(() -> {
                                    publish(index + 1);
                                });
                            } catch (IOException e) {
                                SwingUtilities.invokeLater(() -> {
                                    statusLabel.setText("Copy error: " + sourceFile.getName());
                                });
                            }
                        });
                        
                        // Small delay to demonstrate progress
                        Thread.sleep(100);
                        
                    } catch (Exception e) {
                        statusLabel.setText("Error: " + e.getMessage());
                    }
                }
                return null;
            }
            
            @Override
            protected void process(java.util.List<Integer> chunks) {
                for (Integer progress : chunks) {
                    progressBar.setValue(progress);
                    statusLabel.setText("Copied files: " + progress + " of " + listModel.getSize());
                }
            }
            
            @Override
            protected void done() {
                copyButton.setEnabled(true);
                statusLabel.setText("Copying completed!");
                
                // Show completion message
                JOptionPane.showMessageDialog(FileExplorer.this, 
                    "Copying " + listModel.getSize() + " files completed successfully!", 
                    "Done", 
                    JOptionPane.INFORMATION_MESSAGE);
            }
        };
        
        copyWorker.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getLookAndFeel());
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            new FileExplorer().setVisible(true);
        });
    }
    
    // Resource cleanup on close
    @Override
    public void dispose() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
        super.dispose();
    }
}
