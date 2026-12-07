package ec.edu.espe.projectBookstore.view;

import ec.edu.espe.projectBookstore.controller.PricingService;
import ec.edu.espe.projectBookstore.controller.PricingService.PriceBreakdown;
import ec.edu.espe.projectBookstore.model.OrderDetail;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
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
public class FrmOrderPricing extends JFrame {

    private static final String TITLE = "Calcular precio de pedido";
    private static final String[] COLUMNS = {"Libro", "Cantidad", "Precio unitario", "Subtotal"};

    private record Line(String title, int quantity, float price) { }

    private final List<Line> lines = new ArrayList<>();

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblLines = new JTable(tableModel);

    private final JTextField txtTitle = new JTextField(18);
    private final JTextField txtQuantity = new JTextField(4);
    private final JTextField txtPrice = new JTextField(6);
    private final JTextField txtIva = new JTextField("15", 4);

    private final JButton btnAdd = new JButton("Agregar");
    private final JButton btnRemove = new JButton("Quitar seleccionado");
    private final JButton btnClear = new JButton("Limpiar");
    private final JButton btnCalculate = new JButton("Calcular");
    private final JButton btnClose = new JButton("Cerrar");

    private final JLabel lblUnits = value();
    private final JLabel lblSubtotal = value();
    private final JLabel lblDiscount = value();
    private final JLabel lblIva = value();
    private final JLabel lblShipping = value();
    private final JLabel lblTotal = value();

    public FrmOrderPricing() {
        setTitle(TITLE);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildWindow();

        btnAdd.addActionListener(e -> addLine());
        txtPrice.addActionListener(e -> addLine());
        btnRemove.addActionListener(e -> removeSelected());
        btnClear.addActionListener(e -> clearAll());
        btnCalculate.addActionListener(e -> calculate());
        txtIva.addActionListener(e -> calculate());
        btnClose.addActionListener(e -> dispose());

        pack();
        setLocationRelativeTo(null);
        calculate();
    }

    private void addLine() {
        String title = txtTitle.getText().trim();
        if (title.isEmpty()) {
            showMessage("Escribe el nombre del libro.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int quantity = Integer.parseInt(txtQuantity.getText().trim());
            float price = Float.parseFloat(txtPrice.getText().trim().replace(',', '.'));
            if (quantity <= 0) {
                showMessage("La cantidad debe ser mayor que 0.", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (price <= 0) {
                showMessage("El precio debe ser mayor que 0.", JOptionPane.WARNING_MESSAGE);
                return;
            }
            lines.add(new Line(title, quantity, price));
        } catch (NumberFormatException e) {
            showMessage("La cantidad debe ser un número entero y el precio un número (ej. 12.50).",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        txtTitle.setText("");
        txtQuantity.setText("");
        txtPrice.setText("");
        txtTitle.requestFocus();
        calculate();
    }

    private void removeSelected() {
        int row = tblLines.getSelectedRow();
        if (row < 0) {
            showMessage("Selecciona una fila de la tabla.", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        lines.remove(row);
        calculate();
    }

    private void clearAll() {
        lines.clear();
        calculate();
    }

    /** Refreshes the table and the totals using PricingService. */
    private void calculate() {
        BigDecimal ivaRate = readIvaRate();
        if (ivaRate == null) {
            return;
        }
        refreshTable();

        List<OrderDetail> details = new ArrayList<>();
        int id = 1;
        for (Line line : lines) {
            details.add(new OrderDetail(id++, line.quantity(), null, line.price()));
        }
        PriceBreakdown b = new PricingService(ivaRate).calculate(details);

        lblUnits.setText(String.valueOf(b.units()));
        lblSubtotal.setText(money(b.subtotal()));
        lblDiscount.setText("-" + money(b.discount()) + "  (" + b.discountRate().movePointRight(2).intValue() + "%)");
        lblIva.setText(money(b.iva()));
        lblShipping.setText(money(b.shipping()));
        lblTotal.setText(money(b.total()));
    }

    /** @return the IVA as a fraction (15 -> 0.15) or null (with a message) if the text is not valid */
    private BigDecimal readIvaRate() {
        try {
            BigDecimal percent = new BigDecimal(txtIva.getText().trim().replace(',', '.'));
            if (percent.signum() < 0 || percent.compareTo(BigDecimal.valueOf(100)) > 0) {
                throw new NumberFormatException();
            }
            return percent.movePointLeft(2);
        } catch (NumberFormatException e) {
            showMessage("El IVA debe ser un número entre 0 y 100.", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        for (Line line : lines) {
            tableModel.addRow(new Object[]{
                line.title(),
                line.quantity(),
                String.format(Locale.US, "$%.2f", line.price()),
                String.format(Locale.US, "$%.2f", line.price() * line.quantity())});
        }
    }

    private String money(BigDecimal amount) {
        return "$" + amount.toPlainString();
    }

    private void showMessage(String message, int type) {
        JOptionPane.showMessageDialog(this, message, TITLE, type);
    }

    private static JLabel value() {
        JLabel label = new JLabel("-");
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    private void buildWindow() {
        JPanel inputPanel = new JPanel();
        inputPanel.add(new JLabel("Libro:"));
        inputPanel.add(txtTitle);
        inputPanel.add(new JLabel("Cantidad:"));
        inputPanel.add(txtQuantity);
        inputPanel.add(new JLabel("Precio:"));
        inputPanel.add(txtPrice);
        inputPanel.add(btnAdd);

        JPanel tableButtons = new JPanel();
        tableButtons.add(btnRemove);
        tableButtons.add(btnClear);

        JScrollPane scroll = new JScrollPane(tblLines);
        scroll.setPreferredSize(new Dimension(640, 200));

        JPanel center = new JPanel(new BorderLayout());
        center.add(scroll, BorderLayout.CENTER);
        center.add(tableButtons, BorderLayout.SOUTH);

        JPanel summary = new JPanel(new GridLayout(0, 2, 8, 4));
        summary.setBorder(BorderFactory.createTitledBorder("Resumen del pedido"));
        summary.add(new JLabel("Libros (unidades):"));
        summary.add(lblUnits);
        summary.add(new JLabel("Subtotal:"));
        summary.add(lblSubtotal);
        summary.add(new JLabel("Descuento por volumen:"));
        summary.add(lblDiscount);
        JPanel ivaPanel = new JPanel(new BorderLayout(4, 0));
        ivaPanel.add(new JLabel("IVA (%):"), BorderLayout.WEST);
        ivaPanel.add(txtIva, BorderLayout.CENTER);
        summary.add(ivaPanel);
        summary.add(lblIva);
        summary.add(new JLabel("Envío:"));
        summary.add(lblShipping);
        summary.add(new JLabel("TOTAL A PAGAR:"));
        summary.add(lblTotal);

        JPanel bottomButtons = new JPanel();
        bottomButtons.add(btnCalculate);
        bottomButtons.add(btnClose);

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.add(summary, BorderLayout.CENTER);
        south.add(bottomButtons, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(inputPanel, BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);
        content.add(south, BorderLayout.SOUTH);
        setContentPane(content);
    }
}
