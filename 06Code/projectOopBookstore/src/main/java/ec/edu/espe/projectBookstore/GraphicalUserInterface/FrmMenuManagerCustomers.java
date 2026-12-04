package ec.edu.espe.projectBookstore.GraphicalUserInterface;

import ec.edu.espe.projectBookstore.controller.CustomerService;
import ec.edu.espe.projectBookstore.model.Customer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class FrmMenuManagerCustomers extends JFrame {

    private static final String TITLE = "Clientes";
    private static final String[] COLUMNS = {"ID", "Nombre", "Correo", "Teléfono", "Edad", "Dirección"};

    private final CustomerService customerService = new CustomerService();

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblCustomers = new JTable(tableModel);

    private final JTextField txtSearch = new JTextField(20);
    private final JButton btnSearch = new JButton("Buscar");
    private final JButton btnShowAll = new JButton("Ver todos");
    private final JButton btnNew = new JButton("Nuevo");
    private final JButton btnReports = new JButton("Reportes");
    private final JButton btnClose = new JButton("Cerrar");

    public FrmMenuManagerCustomers() {
        setTitle(TITLE);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildWindow();

        btnSearch.addActionListener(e -> search());
        txtSearch.addActionListener(e -> search());
        btnShowAll.addActionListener(e -> loadAll());
        btnNew.addActionListener(e -> openCreateForm());
        btnReports.addActionListener(e -> new FrmCustomerReports().setVisible(true));
        btnClose.addActionListener(e -> dispose());

        pack();
        setLocationRelativeTo(null);
        loadAll();
    }

    private void loadAll() {
        txtSearch.setText("");
        showCustomers(() -> customerService.findAll());
    }

    private void search() {
        String text = txtSearch.getText().trim();
        if (text.isEmpty()) {
            loadAll();
            return;
        }
        // Only warn "not found" when the query worked (not when the connection failed).
        if (showCustomers(() -> customerService.findByName(text)) && tableModel.getRowCount() == 0) {
            showMessage("No se encontraron clientes con ese nombre.", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** @return true if the query worked and the table was filled. */
    private boolean showCustomers(Supplier<List<Customer>> query) {
        try {
            fillTable(query.get());
            return true;
        } catch (Exception e) {
            showMessage("No se pudo conectar con la base de datos.", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void fillTable(List<Customer> customers) {
        tableModel.setRowCount(0);
        for (Customer customer : customers) {
            tableModel.addRow(new Object[]{
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAge(),
                customer.getAddress().getFormattedAddress()});
        }
    }

    private void openCreateForm() {
        FrmMenuCustomerEditInformation form =
                new FrmMenuCustomerEditInformation(FrmMenuCustomerEditInformation.Mode.CREATE);
        form.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                loadAll();
            }
        });
        form.setLocationRelativeTo(this);
        form.setVisible(true);
    }

    private void showMessage(String message, int type) {
        JOptionPane.showMessageDialog(this, message, TITLE, type);
    }

    private void buildWindow() {
        JPanel searchPanel = new JPanel();
        searchPanel.add(txtSearch);
        searchPanel.add(btnSearch);
        searchPanel.add(btnShowAll);

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.add(btnNew);
        buttonsPanel.add(btnReports);
        buttonsPanel.add(btnClose);

        JScrollPane scroll = new JScrollPane(tblCustomers);
        scroll.setPreferredSize(new Dimension(800, 300));

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(searchPanel, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(buttonsPanel, BorderLayout.SOUTH);
        setContentPane(content);
    }
}
