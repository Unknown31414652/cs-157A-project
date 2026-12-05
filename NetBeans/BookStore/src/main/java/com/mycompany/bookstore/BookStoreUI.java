/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.bookstore;

import com.mycompany.bookstore.backend.BookstoreBackend;
import com.mycompany.bookstore.backend.model.Book;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

import java.awt.Color;
import javax.swing.BorderFactory;
import javax.swing.border.Border;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.util.ArrayList;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.mycompany.bookstore.backend.service.*;
import com.mycompany.bookstore.backend.model.*;


/**
 *
 * @author Wayfleh
 */




public class BookStoreUI extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(BookStoreUI.class.getName());
    private final java.awt.CardLayout card;
    private Customer currentUser = null;
    // Text field borders
    private final Border defaultBorder;
    private final Border invalidBorder = BorderFactory.createLineBorder(Color.RED, 2);
    
    private boolean signUpPasswordsMatch = false;
    
    // Keep track of all timers across every card
    private final List<Timer> allCardTimers = new ArrayList<>();
    
    /**
     * Creates new form BookStoreUI
     */
    public BookStoreUI() {
        initComponents();
        
        this.card = (java.awt.CardLayout) mainPanel.getLayout();
        
        // Login initializations
        this.defaultBorder = emailTextFieldLogin.getBorder();
        loginWarningLabel.setVisible(false);
        
        // Sign Up initializations
        statusWarningLabel.setVisible(false);
        passwordsWarningLabel.setVisible(false);
        
        // Register Admin initializations
        bookCatToRegisterAdmin.setVisible(false);
        
        
        loadCatalog();
        setupAllCards();
    }

    private void loadCatalog() {
        CatalogTableModel tableModel = new CatalogTableModel();
        jTable2.setModel(tableModel);
        SwingWorker<List<Book>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Book> doInBackground() throws Exception {
                BookstoreBackend backend = BookstoreBackend.open("bookstore.db");
                return backend.catalog.listBooks();
            }

            @Override
            protected void done() {
                try {
                    tableModel.setBooks(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    logger.log(java.util.logging.Level.SEVERE, "Could not load catalog", ex.getCause());
                    JOptionPane.showMessageDialog(BookStoreUI.this,
                            "Could not load the book catalog. " + ex.getCause().getMessage(),
                            "Catalog error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }
    
    private void setupAllCards() {

       bindDebouncedCard(signUp, passwordTextField2, 500, false, () -> {
           if (passwordTextField2.getText().equals(passwordTextField1.getText())){ // Check if passwords match
               signUpPasswordsMatch = true;
               passwordTextField2.setBorder(defaultBorder);
               passwordTextField1.setBorder(defaultBorder);
               passwordsWarningLabel.setVisible(false);
           }
           else{
               signUpPasswordsMatch = false;
               passwordTextField1.setBorder(invalidBorder);
               passwordTextField2.setBorder(invalidBorder);
               passwordsWarningLabel.setVisible(true);
               passwordsWarningLabel.setText("Passwords must match");
           }
       });
       
       bindDebouncedCard(signUp, passwordTextField1, 500, false, () ->{ // Check if initial password is valid
           try {
               AuthService.checkPassword(passwordTextField1.getText());
               passwordsWarningLabel.setVisible(false);
               passwordTextField1.setBorder(defaultBorder);
           }
           catch(BookstoreException e){
               passwordTextField1.setBorder(invalidBorder);
               passwordsWarningLabel.setVisible(true);
               passwordsWarningLabel.setText(e.getMessage());
           }
       });
       
       bindDebouncedCard(login, emailTextFieldLogin, 10, false, () ->{
           loginDebounce(emailTextFieldLogin);
       });
       
       bindDebouncedCard(login, passwordTextField, 10, false, () ->{
           loginDebounce(passwordTextField);
       });
        
    }
    
    private void loginDebounce(JTextField field){
        field.setBorder(defaultBorder);
        loginWarningLabel.setVisible(false);
    }
    

    /**
     * Links a CardLayout JPanel, JTextField, and debounce Timer together.
     */
    private void bindDebouncedCard(JPanel card, JTextField field, int delayMs, boolean runOnEnter, Runnable onAction) {
        Timer timer = new Timer(delayMs, e -> onAction.run());
        timer.setRepeats(false);
        allCardTimers.add(timer);

        // 1. Restart timer when typing
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { timer.restart(); }
            @Override
            public void removeUpdate(DocumentEvent e) { timer.restart(); }
            @Override
            public void changedUpdate(DocumentEvent e) { timer.restart(); }
        });

        // 2. Manage lifecycle when CardLayout switches cards
        card.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                if (runOnEnter) {
                    onAction.run();
                }
                field.requestFocusInWindow();
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                if (timer.isRunning()) {
                    timer.stop();
                }
            }
        });
    }

    // the one below this but the other way around; also excluding the admin button
    private void userLoggedIn(){
        card.show(mainPanel, "bookCatalog");
        bookCatToLogIn.setVisible(false);
        bookCatToSignUpOrSignOut.setText("Sign Out");
        bookCatToAccountOrders.setVisible(true);
    }
    
    // hide login, account orders, and register admin buttons; reset sign up button
    private void userLoggedOut(){
        card.show(mainPanel, "bookCatalog");
        bookCatToLogIn.setVisible(true);
        bookCatToSignUpOrSignOut.setText("Sign Up");
        bookCatToAccountOrders.setVisible(false);
        bookCatToRegisterAdmin.setVisible(false);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        mainPanel = new javax.swing.JPanel();
        bookCatalog = new javax.swing.JPanel();
        bookCatToShopCartButton = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTable2 = new javax.swing.JTable();
        bookCatToLogIn = new javax.swing.JButton();
        bookCatToSignUpOrSignOut = new javax.swing.JButton();
        bookCatToAccountOrders = new javax.swing.JButton();
        bookCatToAccountReviews = new javax.swing.JButton();
        bookCatToRegisterAdmin = new javax.swing.JButton();
        shoppingCart = new javax.swing.JPanel();
        shopCartToBookCatButton = new javax.swing.JButton();
        jScrollPane3 = new javax.swing.JScrollPane();
        jTable3 = new javax.swing.JTable();
        jTextArea1 = new javax.swing.JTextArea();
        jTextArea2 = new javax.swing.JTextArea();
        submitOrder = new javax.swing.JButton();
        order = new javax.swing.JPanel();
        addressTextField = new javax.swing.JTextField();
        addressLabel = new javax.swing.JLabel();
        saveAddressCheck = new javax.swing.JCheckBox();
        cityTextField = new javax.swing.JTextField();
        cityLabel = new javax.swing.JLabel();
        stateTextField = new javax.swing.JTextField();
        stateLabel = new javax.swing.JLabel();
        zipcodeTextField = new javax.swing.JTextField();
        zipcodeLabel = new javax.swing.JLabel();
        purchaseBooksButton = new javax.swing.JButton();
        jTextArea4 = new javax.swing.JTextArea();
        jScrollPane5 = new javax.swing.JScrollPane();
        jTable5 = new javax.swing.JTable();
        removeBooksButton = new javax.swing.JButton();
        orderToBookCat = new javax.swing.JButton();
        signUp = new javax.swing.JPanel();
        usernameTextField1 = new javax.swing.JTextField();
        usernameLabel1 = new javax.swing.JLabel();
        passwordTextField1 = new javax.swing.JTextField();
        passwordLabel1 = new javax.swing.JLabel();
        signUpButton = new javax.swing.JButton();
        passwordTextField2 = new javax.swing.JTextField();
        passwordLabel2 = new javax.swing.JLabel();
        signUpToBookCat1 = new javax.swing.JButton();
        emailTextField = new javax.swing.JTextField();
        emailLabel = new javax.swing.JLabel();
        passwordsWarningLabel = new javax.swing.JLabel();
        statusWarningLabel = new javax.swing.JLabel();
        login = new javax.swing.JPanel();
        emailTextFieldLogin = new javax.swing.JTextField();
        emailLabelLogin = new javax.swing.JLabel();
        passwordTextField = new javax.swing.JTextField();
        passwordLabel = new javax.swing.JLabel();
        logInButton = new javax.swing.JButton();
        loginToBookCat = new javax.swing.JButton();
        loginWarningLabel = new javax.swing.JLabel();
        accountOrders = new javax.swing.JPanel();
        jScrollPane4 = new javax.swing.JScrollPane();
        jTable4 = new javax.swing.JTable();
        accOrdersToBookCat = new javax.swing.JButton();

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jTable1.setPreferredSize(new java.awt.Dimension(800, 300));
        jScrollPane1.setViewportView(jTable1);

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        mainPanel.setLayout(new java.awt.CardLayout());

        bookCatToShopCartButton.setText("Shopping Cart");
        bookCatToShopCartButton.addActionListener(this::bookCatToShopCartButtonActionPerformed);

        jTable2.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "ISBN", "Title", "Author", "Genre", "Price", "# In Stock"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Double.class, java.lang.Integer.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane2.setViewportView(jTable2);

        bookCatToLogIn.setText("Log In");
        bookCatToLogIn.addActionListener(this::bookCatToLogInActionPerformed);

        bookCatToSignUpOrSignOut.setText("Sign Up");
        bookCatToSignUpOrSignOut.addActionListener(this::bookCatToSignUpOrSignOutActionPerformed);

        bookCatToAccountOrders.setText("Orders");
        bookCatToAccountOrders.addActionListener(this::bookCatToAccountOrdersActionPerformed);

        bookCatToAccountReviews.setText("Reviews");

        bookCatToRegisterAdmin.setText("Register Admin");
        bookCatToRegisterAdmin.addActionListener(this::bookCatToRegisterAdminActionPerformed);

        javax.swing.GroupLayout bookCatalogLayout = new javax.swing.GroupLayout(bookCatalog);
        bookCatalog.setLayout(bookCatalogLayout);
        bookCatalogLayout.setHorizontalGroup(
            bookCatalogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, bookCatalogLayout.createSequentialGroup()
                .addContainerGap(113, Short.MAX_VALUE)
                .addGroup(bookCatalogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, bookCatalogLayout.createSequentialGroup()
                        .addComponent(bookCatToAccountOrders)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(bookCatToAccountReviews)
                        .addGap(577, 577, 577)
                        .addComponent(bookCatToRegisterAdmin)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(bookCatToLogIn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(bookCatToSignUpOrSignOut))
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 917, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 32, Short.MAX_VALUE)
                .addComponent(bookCatToShopCartButton)
                .addGap(35, 35, 35))
        );
        bookCatalogLayout.setVerticalGroup(
            bookCatalogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(bookCatalogLayout.createSequentialGroup()
                .addGap(43, 43, 43)
                .addGroup(bookCatalogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(bookCatToShopCartButton)
                    .addComponent(bookCatToLogIn)
                    .addComponent(bookCatToSignUpOrSignOut)
                    .addComponent(bookCatToAccountOrders)
                    .addComponent(bookCatToAccountReviews)
                    .addComponent(bookCatToRegisterAdmin))
                .addGap(65, 65, 65)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(162, Short.MAX_VALUE))
        );

        mainPanel.add(bookCatalog, "bookCatalog");

        shopCartToBookCatButton.setText("Return to Catalog");
        shopCartToBookCatButton.addActionListener(this::shopCartToBookCatButtonActionPerformed);

        jTable3.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Title", "Author", "Genre", "Quantity", "Unit Price"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Object.class, java.lang.Object.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane3.setViewportView(jTable3);

        jTextArea1.setColumns(20);
        jTextArea1.setRows(5);
        jTextArea1.setText("\nTotal Price:");

        jTextArea2.setColumns(20);
        jTextArea2.setRows(5);
        jTextArea2.setText("\nTotal Quantity:");

        submitOrder.setText("Continue to payment");
        submitOrder.addActionListener(this::submitOrderActionPerformed);

        javax.swing.GroupLayout shoppingCartLayout = new javax.swing.GroupLayout(shoppingCart);
        shoppingCart.setLayout(shoppingCartLayout);
        shoppingCartLayout.setHorizontalGroup(
            shoppingCartLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(shoppingCartLayout.createSequentialGroup()
                .addGap(66, 66, 66)
                .addComponent(shopCartToBookCatButton)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, shoppingCartLayout.createSequentialGroup()
                .addContainerGap(191, Short.MAX_VALUE)
                .addGroup(shoppingCartLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 908, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(shoppingCartLayout.createSequentialGroup()
                        .addComponent(jTextArea2, javax.swing.GroupLayout.PREFERRED_SIZE, 174, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jTextArea1, javax.swing.GroupLayout.PREFERRED_SIZE, 175, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(submitOrder))
                .addGap(181, 181, 181))
        );
        shoppingCartLayout.setVerticalGroup(
            shoppingCartLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, shoppingCartLayout.createSequentialGroup()
                .addGap(48, 48, 48)
                .addComponent(shopCartToBookCatButton)
                .addGap(51, 51, 51)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 370, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(shoppingCartLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextArea1, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextArea2, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(42, 42, 42)
                .addComponent(submitOrder)
                .addContainerGap(94, Short.MAX_VALUE))
        );

        mainPanel.add(shoppingCart, "shoppingCart");

        addressTextField.addActionListener(this::addressTextFieldActionPerformed);

        addressLabel.setText("Address");

        saveAddressCheck.setText("Save my address for future orders");
        saveAddressCheck.addActionListener(this::saveAddressCheckActionPerformed);

        cityLabel.setText("City");

        stateLabel.setText("State");

        zipcodeLabel.setText("ZIP Code");

        purchaseBooksButton.setText("Purchase Books");

        jTextArea4.setColumns(20);
        jTextArea4.setRows(5);
        jTextArea4.setText("\nTotal Price:");

        jTable5.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Title", "Author", "Genre", "Quantity", "Unit Price"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Object.class, java.lang.Object.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane5.setViewportView(jTable5);

        removeBooksButton.setText("Remove All Books");

        orderToBookCat.setText("Back to Catalog");
        orderToBookCat.addActionListener(this::orderToBookCatActionPerformed);

        javax.swing.GroupLayout orderLayout = new javax.swing.GroupLayout(order);
        order.setLayout(orderLayout);
        orderLayout.setHorizontalGroup(
            orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, orderLayout.createSequentialGroup()
                .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(orderLayout.createSequentialGroup()
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(removeBooksButton))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, orderLayout.createSequentialGroup()
                        .addGap(64, 64, 64)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(orderLayout.createSequentialGroup()
                                .addComponent(orderToBookCat)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addComponent(jScrollPane5, javax.swing.GroupLayout.DEFAULT_SIZE, 702, Short.MAX_VALUE))))
                .addGap(18, 18, 18)
                .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(orderLayout.createSequentialGroup()
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(addressLabel)
                            .addComponent(cityLabel)
                            .addComponent(stateLabel)
                            .addComponent(zipcodeLabel))
                        .addGap(18, 18, 18)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(addressTextField, javax.swing.GroupLayout.DEFAULT_SIZE, 319, Short.MAX_VALUE)
                            .addComponent(saveAddressCheck)
                            .addComponent(cityTextField)
                            .addComponent(stateTextField)
                            .addComponent(zipcodeTextField)))
                    .addComponent(jTextArea4, javax.swing.GroupLayout.PREFERRED_SIZE, 175, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(purchaseBooksButton))
                .addGap(111, 111, 111))
        );
        orderLayout.setVerticalGroup(
            orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(orderLayout.createSequentialGroup()
                .addGap(62, 62, 62)
                .addComponent(orderToBookCat)
                .addGap(36, 36, 36)
                .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(orderLayout.createSequentialGroup()
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(addressTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(addressLabel))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(cityTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cityLabel))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(stateLabel)
                            .addComponent(stateTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(orderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(zipcodeTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(zipcodeLabel))
                        .addGap(18, 18, 18)
                        .addComponent(saveAddressCheck)
                        .addGap(60, 60, 60)
                        .addComponent(jTextArea4, javax.swing.GroupLayout.PREFERRED_SIZE, 51, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(58, 58, 58)
                        .addComponent(purchaseBooksButton))
                    .addComponent(jScrollPane5, javax.swing.GroupLayout.PREFERRED_SIZE, 476, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(removeBooksButton)
                .addContainerGap(88, Short.MAX_VALUE))
        );

        mainPanel.add(order, "order");

        usernameTextField1.addActionListener(this::usernameTextField1ActionPerformed);

        usernameLabel1.setText("Username");

        passwordLabel1.setText("Password");

        signUpButton.setText("Sign Up");
        signUpButton.addActionListener(this::signUpButtonActionPerformed);

        passwordTextField2.addActionListener(this::passwordTextField2ActionPerformed);

        passwordLabel2.setText("Confirm Password");

        signUpToBookCat1.setText("Back to Catalog");
        signUpToBookCat1.addActionListener(this::signUpToBookCat1ActionPerformed);

        emailTextField.addActionListener(this::emailTextFieldActionPerformed);

        emailLabel.setText("Email");

        passwordsWarningLabel.setForeground(new java.awt.Color(255, 0, 0));
        passwordsWarningLabel.setText("Warning Label (Appears when passwords don't match or are invalid)");

        statusWarningLabel.setForeground(new java.awt.Color(255, 0, 0));
        statusWarningLabel.setText("Warning Label (Appears when username, email, or password is invalid/taken)");

        javax.swing.GroupLayout signUpLayout = new javax.swing.GroupLayout(signUp);
        signUp.setLayout(signUpLayout);
        signUpLayout.setHorizontalGroup(
            signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(signUpLayout.createSequentialGroup()
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(signUpLayout.createSequentialGroup()
                        .addGap(468, 468, 468)
                        .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(passwordLabel2)
                            .addComponent(usernameLabel1)
                            .addComponent(passwordLabel1)
                            .addComponent(emailLabel))
                        .addGap(18, 18, 18)
                        .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(passwordTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, 266, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(usernameTextField1)
                                .addComponent(passwordTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, 266, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(emailTextField))
                            .addComponent(passwordsWarningLabel)
                            .addComponent(statusWarningLabel)))
                    .addGroup(signUpLayout.createSequentialGroup()
                        .addGap(109, 109, 109)
                        .addComponent(signUpToBookCat1)))
                .addContainerGap(292, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, signUpLayout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(signUpButton)
                .addGap(591, 591, 591))
        );
        signUpLayout.setVerticalGroup(
            signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(signUpLayout.createSequentialGroup()
                .addGap(89, 89, 89)
                .addComponent(signUpToBookCat1)
                .addGap(57, 57, 57)
                .addComponent(statusWarningLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(usernameTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(usernameLabel1))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(emailTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(emailLabel))
                .addGap(25, 25, 25)
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(passwordTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(passwordLabel1))
                .addGap(10, 10, 10)
                .addGroup(signUpLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(passwordLabel2)
                    .addComponent(passwordTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(passwordsWarningLabel)
                .addGap(79, 79, 79)
                .addComponent(signUpButton)
                .addContainerGap(276, Short.MAX_VALUE))
        );

        mainPanel.add(signUp, "signUp");

        emailLabelLogin.setText("Email");

        passwordLabel.setText("Password");

        logInButton.setText("Log In");
        logInButton.addActionListener(this::logInButtonActionPerformed);

        loginToBookCat.setText("Back to Catalog");
        loginToBookCat.addActionListener(this::loginToBookCatActionPerformed);

        loginWarningLabel.setForeground(new java.awt.Color(255, 0, 0));
        loginWarningLabel.setText("Warning Label (When email or username is invalid)");

        javax.swing.GroupLayout loginLayout = new javax.swing.GroupLayout(login);
        login.setLayout(loginLayout);
        loginLayout.setHorizontalGroup(
            loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(loginLayout.createSequentialGroup()
                .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(loginLayout.createSequentialGroup()
                        .addGap(387, 387, 387)
                        .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(emailLabelLogin)
                            .addComponent(passwordLabel))
                        .addGap(18, 18, 18)
                        .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(logInButton)
                            .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(emailTextFieldLogin, javax.swing.GroupLayout.DEFAULT_SIZE, 266, Short.MAX_VALUE)
                                .addComponent(passwordTextField))
                            .addComponent(loginWarningLabel)))
                    .addGroup(loginLayout.createSequentialGroup()
                        .addGap(117, 117, 117)
                        .addComponent(loginToBookCat)))
                .addContainerGap(557, Short.MAX_VALUE))
        );
        loginLayout.setVerticalGroup(
            loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, loginLayout.createSequentialGroup()
                .addGap(63, 63, 63)
                .addComponent(loginToBookCat)
                .addGap(71, 71, 71)
                .addComponent(loginWarningLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(emailTextFieldLogin, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(emailLabelLogin))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(loginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(passwordTextField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(passwordLabel))
                .addGap(58, 58, 58)
                .addComponent(logInButton)
                .addContainerGap(404, Short.MAX_VALUE))
        );

        mainPanel.add(login, "login");

        jTable4.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "# of Books", "Price", "Order Date", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.Double.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane4.setViewportView(jTable4);

        accOrdersToBookCat.setText("Back to Catalog");
        accOrdersToBookCat.addActionListener(this::accOrdersToBookCatActionPerformed);

        javax.swing.GroupLayout accountOrdersLayout = new javax.swing.GroupLayout(accountOrders);
        accountOrders.setLayout(accountOrdersLayout);
        accountOrdersLayout.setHorizontalGroup(
            accountOrdersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(accountOrdersLayout.createSequentialGroup()
                .addGap(188, 188, 188)
                .addGroup(accountOrdersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(accOrdersToBookCat)
                    .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, 914, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(178, Short.MAX_VALUE))
        );
        accountOrdersLayout.setVerticalGroup(
            accountOrdersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(accountOrdersLayout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(accOrdersToBookCat)
                .addGap(40, 40, 40)
                .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(154, Short.MAX_VALUE))
        );

        mainPanel.add(accountOrders, "accountOrders");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(mainPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(mainPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void shopCartToBookCatButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_shopCartToBookCatButtonActionPerformed
        card.show(mainPanel, "bookCatalog");
    }//GEN-LAST:event_shopCartToBookCatButtonActionPerformed

    private void bookCatToShopCartButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToShopCartButtonActionPerformed
        card.show(mainPanel, "shoppingCart");                                        

    }//GEN-LAST:event_bookCatToShopCartButtonActionPerformed

    private void logInButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logInButtonActionPerformed
        try{
            BookstoreBackend backend = BookstoreBackend.open("bookstore.db");
            String email = emailTextFieldLogin.getText();
            String password = passwordTextField.getText();
            
            currentUser = backend.auth.login(email, password);
            
            userLoggedIn();
            if (currentUser.isAdmin()){
                bookCatToRegisterAdmin.setVisible(true);
                signUpButton.setText("Register Admin");
            }
        }
        
        catch(BookstoreException ex){
            emailTextFieldLogin.setBorder(invalidBorder);
            passwordTextField.setBorder(invalidBorder);
            loginWarningLabel.setVisible(true);
            loginWarningLabel.setText(ex.getMessage());
        }
        
        catch(Exception ex){
                logger.log(java.util.logging.Level.SEVERE, "Could not log in", ex.getCause());
                    JOptionPane.showMessageDialog(BookStoreUI.this,
                            "Could not log in. " + ex.getCause().getMessage(),
                            "Log In error", JOptionPane.ERROR_MESSAGE);
            }
    }//GEN-LAST:event_logInButtonActionPerformed

    private void submitOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_submitOrderActionPerformed
        card.show(mainPanel, "order");   
    }//GEN-LAST:event_submitOrderActionPerformed

    private void saveAddressCheckActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_saveAddressCheckActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_saveAddressCheckActionPerformed

    private void addressTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addressTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_addressTextFieldActionPerformed

    private void bookCatToLogInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToLogInActionPerformed
        card.show(mainPanel, "login");   
    }//GEN-LAST:event_bookCatToLogInActionPerformed

    private void signUpButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_signUpButtonActionPerformed
        if (signUpPasswordsMatch){
            try{
                BookstoreBackend backend = BookstoreBackend.open("bookstore.db");
                String name = usernameTextField1.getText();
                String email = emailTextField.getText();
                String password = passwordTextField1.getText();
                
                if(currentUser != null && currentUser.isAdmin())
                    backend.auth.registerAdmin(currentUser, name, email, password, name);
                else
                    currentUser = backend.auth.register(name, email, password, ""); //create a new customer, don't set address until they make an order
                
                signUpButton.setText("Sign Up"); //reset from admin version
                userLoggedIn();
            }
            
            catch(BookstoreException ex){
                statusWarningLabel.setVisible(true);
                statusWarningLabel.setText(ex.getMessage());
            }
            
            catch(Exception ex){
                logger.log(java.util.logging.Level.SEVERE, "Could not register new user", ex.getCause());
                    JOptionPane.showMessageDialog(BookStoreUI.this,
                            "Could not register a new user. " + ex.getCause().getMessage(),
                            "Sign Up error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }//GEN-LAST:event_signUpButtonActionPerformed

    private void passwordTextField2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_passwordTextField2ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_passwordTextField2ActionPerformed

    private void usernameTextField1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_usernameTextField1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_usernameTextField1ActionPerformed

    private void accOrdersToBookCatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_accOrdersToBookCatActionPerformed
        card.show(mainPanel, "bookCatalog");   
    }//GEN-LAST:event_accOrdersToBookCatActionPerformed

    private void loginToBookCatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_loginToBookCatActionPerformed
        card.show(mainPanel, "bookCatalog");   
    }//GEN-LAST:event_loginToBookCatActionPerformed

    private void signUpToBookCat1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_signUpToBookCat1ActionPerformed
        card.show(mainPanel, "bookCatalog");   
    }//GEN-LAST:event_signUpToBookCat1ActionPerformed

    private void orderToBookCatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_orderToBookCatActionPerformed
        card.show(mainPanel, "bookCatalog");   
    }//GEN-LAST:event_orderToBookCatActionPerformed

    private void bookCatToAccountOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToAccountOrdersActionPerformed
        card.show(mainPanel, "accountOrders");   
    }//GEN-LAST:event_bookCatToAccountOrdersActionPerformed

    private void bookCatToSignUpOrSignOutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToSignUpOrSignOutActionPerformed
        if(currentUser != null){ // sign out if user is already signed in
            currentUser = null;
            userLoggedOut();
        }
        else
            card.show(mainPanel, "signUp");   
    }//GEN-LAST:event_bookCatToSignUpOrSignOutActionPerformed

    private void emailTextFieldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_emailTextFieldActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_emailTextFieldActionPerformed

    private void bookCatToRegisterAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bookCatToRegisterAdminActionPerformed
        card.show(mainPanel, "signUp");
    }//GEN-LAST:event_bookCatToRegisterAdminActionPerformed
                                                        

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
        java.awt.EventQueue.invokeLater(() -> new BookStoreUI().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton accOrdersToBookCat;
    private javax.swing.JPanel accountOrders;
    private javax.swing.JLabel addressLabel;
    private javax.swing.JTextField addressTextField;
    private javax.swing.JButton bookCatToAccountOrders;
    private javax.swing.JButton bookCatToAccountReviews;
    private javax.swing.JButton bookCatToLogIn;
    private javax.swing.JButton bookCatToRegisterAdmin;
    private javax.swing.JButton bookCatToShopCartButton;
    private javax.swing.JButton bookCatToSignUpOrSignOut;
    private javax.swing.JPanel bookCatalog;
    private javax.swing.JLabel cityLabel;
    private javax.swing.JTextField cityTextField;
    private javax.swing.JLabel emailLabel;
    private javax.swing.JLabel emailLabelLogin;
    private javax.swing.JTextField emailTextField;
    private javax.swing.JTextField emailTextFieldLogin;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JScrollPane jScrollPane5;
    private javax.swing.JTable jTable1;
    private javax.swing.JTable jTable2;
    private javax.swing.JTable jTable3;
    private javax.swing.JTable jTable4;
    private javax.swing.JTable jTable5;
    private javax.swing.JTextArea jTextArea1;
    private javax.swing.JTextArea jTextArea2;
    private javax.swing.JTextArea jTextArea4;
    private javax.swing.JButton logInButton;
    private javax.swing.JPanel login;
    private javax.swing.JButton loginToBookCat;
    private javax.swing.JLabel loginWarningLabel;
    private javax.swing.JPanel mainPanel;
    private javax.swing.JPanel order;
    private javax.swing.JButton orderToBookCat;
    private javax.swing.JLabel passwordLabel;
    private javax.swing.JLabel passwordLabel1;
    private javax.swing.JLabel passwordLabel2;
    private javax.swing.JTextField passwordTextField;
    private javax.swing.JTextField passwordTextField1;
    private javax.swing.JTextField passwordTextField2;
    private javax.swing.JLabel passwordsWarningLabel;
    private javax.swing.JButton purchaseBooksButton;
    private javax.swing.JButton removeBooksButton;
    private javax.swing.JCheckBox saveAddressCheck;
    private javax.swing.JButton shopCartToBookCatButton;
    private javax.swing.JPanel shoppingCart;
    private javax.swing.JPanel signUp;
    private javax.swing.JButton signUpButton;
    private javax.swing.JButton signUpToBookCat1;
    private javax.swing.JLabel stateLabel;
    private javax.swing.JTextField stateTextField;
    private javax.swing.JLabel statusWarningLabel;
    private javax.swing.JButton submitOrder;
    private javax.swing.JLabel usernameLabel1;
    private javax.swing.JTextField usernameTextField1;
    private javax.swing.JLabel zipcodeLabel;
    private javax.swing.JTextField zipcodeTextField;
    // End of variables declaration//GEN-END:variables
}
