/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package pointofsale;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import javax.swing.table.DefaultTableModel;
import javax.swing.JOptionPane;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Image;
import java.io.File;
import javax.swing.SwingUtilities;


/**
 *
 * @author user
 */
public class ManageAccount extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(AdminDashboard.class.getName());
   
    private static final String DB_URL = "jdbc:mysql://localhost:3306/pos_system";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";
    
    // Store selected image path
    private String selectedImagePath = null;
    
    private String loggedInAdminID = "1";
    
    public ManageAccount() {
        initComponents();
        loadUserData();
        refreshIDComboBox();
        setupTableSelection();
        
        loadAdminProfile();
        
        javax.swing.SwingUtilities.invokeLater(() -> {
            loadAdminProfile();
        });
        
        jPanel3.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent evt) {
                // Reload admin image when panel resizes
                reloadAdminImage();
            }
        });
        
        jPanel4.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent evt) {
                if (selectedImagePath != null) {
                    displayImageInPanel(selectedImagePath);
                }
            }
        });
    }
    
    private Connection connectDB() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            String url = "jdbc:mysql://localhost:3306/pos_system";
            String dbUser = "root";      // CHANGE to your MySQL username
            String dbPass = "";          // CHANGE to your MySQL password
            return DriverManager.getConnection(url, dbUser, dbPass);
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, 
                "MySQL Driver not found! Add mysql-connector-java.jar to Libraries.", 
                "Driver Error", JOptionPane.ERROR_MESSAGE);
            return null;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Database connection failed: " + e.getMessage(), 
                "Connection Error", JOptionPane.ERROR_MESSAGE);
            return null;
        }
        
    }
    
    private void addUser() {
        String fullName = txtUsername.getText().trim();
        String contact = txtUsername1.getText().trim();
        String user = txtUsername2.getText().trim();
        String pass = new String(txtPassword.getPassword());

        if (fullName.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Full Name, Username and Password are required!", 
                "Missing Fields", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = connectDB();
        if (conn == null) return;

        String sql = "INSERT INTO users (full_name, username, password, contact_number, role, profile_picture) " +
                     "VALUES (?, ?, ?, ?, 'cashier', ?)";

        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, fullName);
            pst.setString(2, user);
            pst.setString(3, pass);
            pst.setString(4, contact.isEmpty() ? null : contact);
            pst.setString(5, selectedImagePath); // Save image path
            
            pst.executeUpdate();
            
            JOptionPane.showMessageDialog(this, 
                "User added successfully!", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
            
            clearFields();
            clearProfilePicture(); // Clear image
            loadUserData();
            refreshIDComboBox();
            
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate")) {
                JOptionPane.showMessageDialog(this, 
                    "Username already exists!", 
                    "Error", JOptionPane.ERROR_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, 
                    "Error: " + e.getMessage(), 
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void deleteUser() {
        // 1. Get selected ID from dropdown
        String selectedID = (String) txtID.getSelectedItem();
        
        // 2. Validate selection
        if (selectedID == null || selectedID.equals("ID")) {
            JOptionPane.showMessageDialog(this, 
                "Please select a User ID from the dropdown!", 
                "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 3. Get user details for confirmation message
        String username = "";
        Connection conn = connectDB();
        if (conn == null) return;

        try (PreparedStatement pst = conn.prepareStatement("SELECT username FROM users WHERE user_id = ?")) {
            pst.setInt(1, Integer.parseInt(selectedID));
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                username = rs.getString("username");
            }
            rs.close();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Error fetching user: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 4. Confirm deletion
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to delete user '" + username + "' (ID: " + selectedID + ")?\n\nThis action cannot be undone!", 
            "Confirm Delete", 
            JOptionPane.YES_NO_OPTION, 
            JOptionPane.WARNING_MESSAGE);
        
        if (confirm != JOptionPane.YES_OPTION) {
            return; // User cancelled
        }

        // 5. Prevent deleting the last admin
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as admin_count FROM users WHERE role = 'admin'")) {
            
            rs.next();
            int adminCount = rs.getInt("admin_count");
            
            // Check if deleting an admin and it's the last one
            PreparedStatement checkRole = conn.prepareStatement("SELECT role FROM users WHERE user_id = ?");
            checkRole.setInt(1, Integer.parseInt(selectedID));
            ResultSet roleRs = checkRole.executeQuery();
            
            if (roleRs.next() && "admin".equals(roleRs.getString("role")) && adminCount <= 1) {
                JOptionPane.showMessageDialog(this, 
                    "Cannot delete the last admin account!\nAt least one admin must exist.", 
                    "Delete Prevented", JOptionPane.ERROR_MESSAGE);
                roleRs.close();
                checkRole.close();
                conn.close();
                return;
            }
            roleRs.close();
            checkRole.close();
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Error checking admin count: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }

        // 6. Execute delete
        String sql = "DELETE FROM users WHERE user_id = ?";
        
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, Integer.parseInt(selectedID));
            
            int rowsAffected = pst.executeUpdate();
            
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this, 
                    "User '" + username + "' deleted successfully!", 
                    "Deleted", JOptionPane.INFORMATION_MESSAGE);
                
                // Clear form fields
                clearFields();
                
                // Refresh the ID dropdown (you'll need to implement this)
                loadUserData();
                refreshIDComboBox();
                
            } else {
                JOptionPane.showMessageDialog(this, 
                    "User not found or already deleted.", 
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Error deleting user: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearFields() {
        txtUsername.setText("");
        txtUsername1.setText("");
        txtUsername2.setText("");
        txtPassword.setText("");
        txtID.setSelectedItem("ID");
        jTable1.clearSelection();
        clearProfilePicture();
        
        selectedImagePath = null;
        jPanel4.removeAll();
        jPanel4.setBackground(new java.awt.Color(255, 255, 255));
        jPanel4.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));
        jPanel4.revalidate();
        jPanel4.repaint();
    }

    private void refreshIDComboBox() {
        txtID.removeAllItems();
        txtID.addItem("ID");
        
        Connection conn = connectDB();
        if (conn == null) return;

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT user_id FROM users ORDER BY user_id")) {
            
            while (rs.next()) {
                txtID.addItem(String.valueOf(rs.getInt("user_id")));
            }
            
        } catch (SQLException e) {
            System.out.println("Error refreshing dropdown: " + e.getMessage());
        }
    }
    
    private void loadUserByID(String userID) {
        if (userID == null || userID.equals("ID")) return;

        Connection conn = connectDB();
        if (conn == null) return;

        String sql = "SELECT full_name, username, contact_number, profile_picture FROM users WHERE user_id = ?";
        
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, Integer.parseInt(userID));
            ResultSet rs = pst.executeQuery();
            
            if (rs.next()) {
                txtUsername.setText(rs.getString("full_name"));
                txtUsername1.setText(rs.getString("contact_number"));
                txtUsername2.setText(rs.getString("username"));
                txtPassword.setText("");
                
                // Load profile picture if exists
                String imagePath = rs.getString("profile_picture");
                if (imagePath != null && !imagePath.isEmpty()) {
                    selectedImagePath = imagePath;
                    displayImageInPanel(imagePath);
                } else {
                    clearProfilePicture();
                }
            }
            rs.close();
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Error loading user: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateUser() {
        String selectedID = (String) txtID.getSelectedItem();
        
        if (selectedID == null || selectedID.equals("ID")) {
            JOptionPane.showMessageDialog(this, 
                "Please select a User ID!", 
                "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String fullName = txtUsername.getText().trim();
        String contact = txtUsername1.getText().trim();
        String user = txtUsername2.getText().trim();
        String pass = new String(txtPassword.getPassword());

        if (fullName.isEmpty() || user.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Full Name and Username are required!", 
                "Missing Fields", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Connection conn = connectDB();
        if (conn == null) return;

        // Check for duplicate username
        try (PreparedStatement check = conn.prepareStatement(
                "SELECT user_id FROM users WHERE username = ? AND user_id != ?")) {
            check.setString(1, user);
            check.setInt(2, Integer.parseInt(selectedID));
            ResultSet rs = check.executeQuery();
            if (rs.next()) {
                JOptionPane.showMessageDialog(this, 
                    "Username already taken!", 
                    "Duplicate", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
            return;
        }

        // Build update query
        String sql;
        boolean updatePassword = !pass.isEmpty();
        boolean updateImage = selectedImagePath != null;
        
        if (updatePassword && updateImage) {
            sql = "UPDATE users SET full_name=?, username=?, password=?, contact_number=?, profile_picture=? WHERE user_id=?";
        } else if (updatePassword) {
            sql = "UPDATE users SET full_name=?, username=?, password=?, contact_number=? WHERE user_id=?";
        } else if (updateImage) {
            sql = "UPDATE users SET full_name=?, username=?, contact_number=?, profile_picture=? WHERE user_id=?";
        } else {
            sql = "UPDATE users SET full_name=?, username=?, contact_number=? WHERE user_id=?";
        }

        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            int paramIndex = 1;
            
            pst.setString(paramIndex++, fullName);
            pst.setString(paramIndex++, user);
            
            if (updatePassword) {
                pst.setString(paramIndex++, pass);
            }
            
            pst.setString(paramIndex++, contact.isEmpty() ? null : contact);
            
            if (updateImage) {
                pst.setString(paramIndex++, selectedImagePath);
            }
            
            pst.setInt(paramIndex, Integer.parseInt(selectedID));
            
            pst.executeUpdate();
            
            JOptionPane.showMessageDialog(this, 
                "User updated successfully!", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
            
            clearFields();
            clearProfilePicture();
            loadUserData();
            refreshIDComboBox();
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Error: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void loadUserData() {
        Connection conn = connectDB();
        if (conn == null) return;

        // Query to get all users
        String sql = "SELECT user_id, full_name, username, password, contact_number FROM users ORDER BY user_id";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            // Get the table model
            DefaultTableModel model = (DefaultTableModel) jTable1.getModel();
            
            // Clear existing rows
            model.setRowCount(0);
            
            // Loop through results and add to table
            while (rs.next()) {
                Object[] row = {
                    rs.getInt("user_id"),        // USER ID
                    rs.getString("full_name"),    // NAME
                    rs.getString("username"),     // USERNAME
                    rs.getString("password"),     // PASSWORD
                    rs.getString("contact_number") // CONTACT #
                };
                model.addRow(row);
            }
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Error loading users: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void setupTableSelection() {
        jTable1.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int selectedRow = jTable1.getSelectedRow();
                if (selectedRow >= 0) {
                    // Get user ID from selected row (column 0)
                    String userID = jTable1.getValueAt(selectedRow, 0).toString();
                    txtID.setSelectedItem(userID);
                    loadUserByID(userID);
                }
            }
        });
    }
    
    private void searchUser() {
        String keyword = jTextField1.getText().trim();
        
        // If search is empty, show all users
        if (keyword.isEmpty()) {
            loadUserData();
            return;
        }

        Connection conn = connectDB();
        if (conn == null) return;

        // Search across multiple columns
        String sql = "SELECT user_id, full_name, username, password, contact_number " +
                     "FROM users " +
                     "WHERE user_id LIKE ? " +
                     "OR full_name LIKE ? " +
                     "OR username LIKE ? " +
                     "OR contact_number LIKE ? " +
                     "ORDER BY user_id";
        
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            
            // Add wildcards for partial matching
            String searchPattern = "%" + keyword + "%";
            
            // Set all parameters
            pst.setString(1, searchPattern); // user_id (as string for LIKE)
            pst.setString(2, searchPattern); // full_name
            pst.setString(3, searchPattern); // username
            pst.setString(4, searchPattern); // contact_number
            
            ResultSet rs = pst.executeQuery();
            
            DefaultTableModel model = (DefaultTableModel) jTable1.getModel();
            model.setRowCount(0); // Clear table
            
            boolean found = false;
            
            while (rs.next()) {
                found = true;
                Object[] row = {
                    rs.getInt("user_id"),
                    rs.getString("full_name"),
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getString("contact_number")
                };
                model.addRow(row);
            }
            
            rs.close();
            
            // Show message if no results
            if (!found) {
                JOptionPane.showMessageDialog(this, 
                    "No users found matching '" + keyword + "'", 
                    "Search Result", JOptionPane.INFORMATION_MESSAGE);
            }
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Search error: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void chooseProfilePictureForAccount() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setCurrentDirectory(new File(System.getProperty("user.home")));
        
        FileNameExtensionFilter filter = new FileNameExtensionFilter(
            "Image Files (*.jpg, *.jpeg, *.png, *.gif)", 
            "jpg", "jpeg", "png", "gif"
        );
        fileChooser.setFileFilter(filter);
        
        int result = fileChooser.showOpenDialog(this);
        
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            selectedImagePath = selectedFile.getAbsolutePath();
            
            // Display in bottom panel (jPanel4) - Account section
            displayImageInPanel(jPanel4, selectedImagePath);
        }
    }

    private void displayImageInPanel(String imagePath) {
        try {
            // Load image
            ImageIcon originalIcon = new ImageIcon(imagePath);
            
            // Get panel dimensions
            int panelWidth = jPanel4.getWidth();
            int panelHeight = jPanel4.getHeight();
            
            // If panel not yet visible, use preferred size
            if (panelWidth == 0 || panelHeight == 0) {
                panelWidth = 150;
                panelHeight = 150;
            }
            
            // Scale image to fit panel while maintaining aspect ratio
            Image originalImage = originalIcon.getImage();
            Image scaledImage = originalImage.getScaledInstance(
                panelWidth, 
                panelHeight, 
                Image.SCALE_SMOOTH
            );
            
            // Create new icon with scaled image
            ImageIcon scaledIcon = new ImageIcon(scaledImage);
            
            // Create JLabel with image and add to panel
            javax.swing.JLabel imageLabel = new javax.swing.JLabel(scaledIcon);
            imageLabel.setBounds(0, 0, panelWidth, panelHeight);
            
            // Clear panel and add image
            jPanel4.removeAll();
            jPanel4.setLayout(null);
            jPanel4.add(imageLabel);
            jPanel4.revalidate();
            jPanel4.repaint();
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, 
                "Error loading image: " + e.getMessage(), 
                "Image Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearProfilePicture() {
        selectedImagePath = null;
        jPanel4.removeAll();
        jPanel4.setBackground(new java.awt.Color(255, 255, 255));
        jPanel4.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));
        jPanel4.revalidate();
        jPanel4.repaint();
    }
    
    private void displayImageInPanel(javax.swing.JPanel panel, String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            panel.removeAll();
            panel.setBackground(new java.awt.Color(255, 255, 255));
            panel.revalidate();
            panel.repaint();
            return;
        }
        
        try {
            File imgFile = new File(imagePath);
            if (!imgFile.exists()) {
                System.out.println("Image not found: " + imagePath);
                return;
            }
            
            ImageIcon originalIcon = new ImageIcon(imagePath);
            Image originalImage = originalIcon.getImage();
            
            // Get panel dimensions
            int panelWidth = panel.getWidth();
            int panelHeight = panel.getHeight();
            
            // Use preferred size if panel not visible yet
            if (panelWidth <= 0 || panelHeight <= 0) {
                java.awt.Dimension pref = panel.getPreferredSize();
                panelWidth = pref.width > 0 ? pref.width : 150;
                panelHeight = pref.height > 0 ? pref.height : 150;
            }
            
            // Scale image to fit panel
            Image scaledImage = originalImage.getScaledInstance(
                panelWidth, panelHeight, Image.SCALE_SMOOTH
            );
            
            ImageIcon scaledIcon = new ImageIcon(scaledImage);
            javax.swing.JLabel imageLabel = new javax.swing.JLabel(scaledIcon);
            imageLabel.setBounds(0, 0, panelWidth, panelHeight);
            
            panel.removeAll();
            panel.setLayout(null);
            panel.add(imageLabel);
            panel.revalidate();
            panel.repaint();
            
        } catch (Exception e) {
            System.out.println("Error displaying image: " + e.getMessage());
        }
    }
    
    private void loadAdminProfile() {
        Connection conn = connectDB();
        if (conn == null) return;

        String sql = "SELECT full_name, profile_picture FROM users WHERE user_id = ? AND role = 'admin'";
        
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, Integer.parseInt(loggedInAdminID));
            ResultSet rs = pst.executeQuery();
            
            if (rs.next()) {
                String adminName = rs.getString("full_name");
                String imagePath = rs.getString("profile_picture");
                
                // Display name below panel (jButton7)
                jButton7.setText(adminName.toUpperCase());
                
                // Display image in top-left panel (jPanel3)
                if (imagePath != null && !imagePath.isEmpty()) {
                    // Use invokeLater to ensure panel has size
                    SwingUtilities.invokeLater(() -> {
                        displayImageInPanel(jPanel3, imagePath);
                    });
                }
            }
            rs.close();
            
        } catch (SQLException e) {
            System.out.println("Error loading admin profile: " + e.getMessage());
        }
    }
    
    private void reloadAdminImage() {
        Connection conn = connectDB();
        if (conn == null) return;
        
        try (PreparedStatement pst = conn.prepareStatement(
                "SELECT profile_picture FROM users WHERE user_id = ?")) {
            pst.setInt(1, Integer.parseInt(loggedInAdminID));
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                String path = rs.getString("profile_picture");
                if (path != null) {
                    displayImageInPanel(jPanel3, path);
                }
            }
            rs.close();
        } catch (Exception e) {
            System.out.println("Error reloading image: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        jButton2 = new javax.swing.JButton();
        jButton5 = new javax.swing.JButton();
        btnBrowse = new javax.swing.JButton();
        jPanel1 = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        jPanel3 = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton4 = new javax.swing.JButton();
        jButton6 = new javax.swing.JButton();
        jButton7 = new javax.swing.JButton();
        jPanel5 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        jButton8 = new javax.swing.JButton();
        jTextField1 = new javax.swing.JTextField();
        jPanel4 = new javax.swing.JPanel();
        jPanel6 = new javax.swing.JPanel();
        txtUsername = new javax.swing.JTextField();
        txtUsername1 = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        txtUsername2 = new javax.swing.JTextField();
        jLabel6 = new javax.swing.JLabel();
        txtPassword = new javax.swing.JPasswordField();
        jLabel7 = new javax.swing.JLabel();
        btnUpdate = new javax.swing.JButton();
        btnAdd = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        jLabel8 = new javax.swing.JLabel();
        txtID = new javax.swing.JComboBox<>();
        btnBrowse1 = new javax.swing.JButton();

        jLabel2.setText("jLabel2");

        jButton2.setText("jButton1");

        jButton5.setText("jButton1");

        btnBrowse.setBackground(new java.awt.Color(102, 102, 102));
        btnBrowse.setText("Choose profile");
        btnBrowse.addActionListener(this::btnBrowseActionPerformed);

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jPanel1.setBackground(new java.awt.Color(33, 16, 0));
        jPanel1.setPreferredSize(new java.awt.Dimension(1000, 610));

        jPanel2.setBackground(new java.awt.Color(0, 51, 0));

        jPanel3.setBackground(new java.awt.Color(255, 255, 255));
        jPanel3.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));
        jPanel3.setPreferredSize(new java.awt.Dimension(175, 150));

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 148, Short.MAX_VALUE)
        );

        jButton1.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jButton1.setText("TRANSACTIONS");
        jButton1.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton1.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        jButton1.addActionListener(this::jButton1ActionPerformed);

        jButton3.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jButton3.setText("PRODUCTS");
        jButton3.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton3.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        jButton3.addActionListener(this::jButton3ActionPerformed);

        jButton4.setBackground(new java.awt.Color(255, 0, 0));
        jButton4.setText("LOGOUT");
        jButton4.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton4.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        jButton4.addActionListener(this::jButton4ActionPerformed);

        jButton6.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jButton6.setText("MANAGE ACCOUNTS");
        jButton6.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton6.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));

        jButton7.setBackground(new java.awt.Color(0, 51, 0));
        jButton7.setFont(new java.awt.Font("Courier New", 0, 15)); // NOI18N
        jButton7.setForeground(new java.awt.Color(255, 255, 255));
        jButton7.setText("ADMIN");
        jButton7.setBorder(null);
        jButton7.addActionListener(this::jButton7ActionPerformed);

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel3, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jButton1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jButton4, javax.swing.GroupLayout.DEFAULT_SIZE, 175, Short.MAX_VALUE)
                    .addComponent(jButton3, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 175, Short.MAX_VALUE)
                    .addComponent(jButton6, javax.swing.GroupLayout.DEFAULT_SIZE, 175, Short.MAX_VALUE))
                .addContainerGap())
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jButton7)
                .addGap(69, 69, 69))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jButton7)
                .addGap(67, 67, 67)
                .addComponent(jButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jButton6, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 122, Short.MAX_VALUE)
                .addComponent(jButton4, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        jPanel5.setBackground(new java.awt.Color(30, 15, 0));

        jLabel1.setBackground(new java.awt.Color(30, 15, 0));
        jLabel1.setFont(new java.awt.Font("Copperplate Gothic Bold", 1, 25)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(255, 255, 255));
        jLabel1.setText("Manage Accounts");

        jTable1.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jTable1.setFont(new java.awt.Font("Courier New", 1, 10)); // NOI18N
        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "USER ID", "NAME", "USERNAME", "PASSWORD", "CONTACT #"
            }
        ));
        jScrollPane1.setViewportView(jTable1);

        jButton8.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jButton8.setText("SEARCH");
        jButton8.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton8.addActionListener(this::jButton8ActionPerformed);

        jTextField1.setBorder(javax.swing.BorderFactory.createEtchedBorder());

        jPanel4.setBackground(new java.awt.Color(255, 255, 255));
        jPanel4.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));
        jPanel4.setPreferredSize(new java.awt.Dimension(175, 150));

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 148, Short.MAX_VALUE)
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 150, Short.MAX_VALUE)
        );

        jPanel6.setBackground(new java.awt.Color(30, 15, 0));

        txtUsername.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        txtUsername.addActionListener(this::txtUsernameActionPerformed);

        txtUsername1.setBorder(javax.swing.BorderFactory.createEtchedBorder());

        jLabel3.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(255, 255, 255));
        jLabel3.setText("FULL NAME");

        jLabel4.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(255, 255, 255));
        jLabel4.setText("CONTACT NUMBER");

        txtUsername2.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        txtUsername2.addActionListener(this::txtUsername2ActionPerformed);

        jLabel6.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(255, 255, 255));
        jLabel6.setText("USERNAME");

        txtPassword.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        txtPassword.addActionListener(this::txtPasswordActionPerformed);

        jLabel7.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(255, 255, 255));
        jLabel7.setText("PASSWORD");

        javax.swing.GroupLayout jPanel6Layout = new javax.swing.GroupLayout(jPanel6);
        jPanel6.setLayout(jPanel6Layout);
        jPanel6Layout.setHorizontalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel3)
                    .addComponent(jLabel4)
                    .addComponent(txtUsername, javax.swing.GroupLayout.DEFAULT_SIZE, 199, Short.MAX_VALUE)
                    .addComponent(txtUsername1))
                .addGap(18, 18, 18)
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel6Layout.createSequentialGroup()
                        .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(txtPassword)
                            .addComponent(txtUsername2))
                        .addGap(217, 217, 217))
                    .addGroup(jPanel6Layout.createSequentialGroup()
                        .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel6)
                            .addComponent(jLabel7))
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
        );
        jPanel6Layout.setVerticalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(jLabel6))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtUsername, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtUsername2, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 28, Short.MAX_VALUE)
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(jLabel7))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txtUsername1, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtPassword)))
        );

        btnUpdate.setBackground(new java.awt.Color(0, 0, 153));
        btnUpdate.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        btnUpdate.setForeground(new java.awt.Color(255, 255, 255));
        btnUpdate.setText("EDIT USER");
        btnUpdate.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        btnUpdate.addActionListener(this::btnUpdateActionPerformed);

        btnAdd.setBackground(new java.awt.Color(0, 153, 0));
        btnAdd.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        btnAdd.setForeground(new java.awt.Color(255, 255, 255));
        btnAdd.setText("ADD USER");
        btnAdd.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        btnAdd.addActionListener(this::btnAddActionPerformed);

        btnDelete.setBackground(new java.awt.Color(153, 0, 0));
        btnDelete.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        btnDelete.setForeground(new java.awt.Color(255, 255, 255));
        btnDelete.setText("DELETE USER");
        btnDelete.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        btnDelete.addActionListener(this::btnDeleteActionPerformed);

        jLabel8.setFont(new java.awt.Font("Courier New", 1, 15)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(255, 255, 255));
        jLabel8.setText("ACCOUNT");

        txtID.setFont(new java.awt.Font("Courier New", 1, 12)); // NOI18N
        txtID.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "ID", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10" }));
        txtID.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        txtID.addActionListener(this::txtIDActionPerformed);

        btnBrowse1.setFont(new java.awt.Font("Courier New", 1, 10)); // NOI18N
        btnBrowse1.setText("CHOOSE PROFILE");
        btnBrowse1.addActionListener(this::btnBrowse1ActionPerformed);

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1)
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addComponent(btnUpdate, javax.swing.GroupLayout.DEFAULT_SIZE, 253, Short.MAX_VALUE)
                        .addGap(18, 18, 18)
                        .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel1)
                            .addComponent(jLabel8)
                            .addGroup(jPanel5Layout.createSequentialGroup()
                                .addComponent(jButton8)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, 388, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(txtID, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnBrowse1))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jPanel6, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jButton8)
                    .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtID, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel8)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGap(4, 4, 4)
                        .addComponent(jPanel6, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18))
                    .addComponent(jPanel4, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 152, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnBrowse1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(40, 40, 40))
        );

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 3, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void jButton3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton3ActionPerformed
      ProductList pd = new ProductList();
        pd.show();
        dispose();  // TODO add your handling code here:
    }//GEN-LAST:event_jButton3ActionPerformed

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        Transaction pd = new Transaction();
        pd.show();
        dispose(); // TODO add your handling code here:
    }//GEN-LAST:event_jButton1ActionPerformed

    private void jButton8ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton8ActionPerformed
        searchUser();
    }//GEN-LAST:event_jButton8ActionPerformed

    private void btnBrowseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBrowseActionPerformed
        
    }//GEN-LAST:event_btnBrowseActionPerformed

    private void txtIDActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtIDActionPerformed
        String selectedID = (String) txtID.getSelectedItem();
        if (selectedID != null && !selectedID.equals("ID")) {
            loadUserByID(selectedID);
        }
    }//GEN-LAST:event_txtIDActionPerformed

    private void jButton4ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton4ActionPerformed
    System.exit(0);       // TODO add your handling code here:
    }//GEN-LAST:event_jButton4ActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        updateUser();
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        addUser();
    }//GEN-LAST:event_btnAddActionPerformed

    private void btnDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteActionPerformed
        deleteUser();
    }//GEN-LAST:event_btnDeleteActionPerformed

    private void txtPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtPasswordActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtPasswordActionPerformed

    private void btnBrowse1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBrowse1ActionPerformed
        chooseProfilePictureForAccount();
    }//GEN-LAST:event_btnBrowse1ActionPerformed

    private void jButton7ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton7ActionPerformed
    AdminDashboard ad = new AdminDashboard();
        ad.show();
        dispose();
    }//GEN-LAST:event_jButton7ActionPerformed

    private void txtUsernameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtUsernameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtUsernameActionPerformed

    private void txtUsername2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtUsername2ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtUsername2ActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new AdminDashboard().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnBrowse;
    private javax.swing.JButton btnBrowse1;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton4;
    private javax.swing.JButton jButton5;
    private javax.swing.JButton jButton6;
    private javax.swing.JButton jButton7;
    private javax.swing.JButton jButton8;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable jTable1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JComboBox<String> txtID;
    private javax.swing.JPasswordField txtPassword;
    private javax.swing.JTextField txtUsername;
    private javax.swing.JTextField txtUsername1;
    private javax.swing.JTextField txtUsername2;
    // End of variables declaration//GEN-END:variables
}
