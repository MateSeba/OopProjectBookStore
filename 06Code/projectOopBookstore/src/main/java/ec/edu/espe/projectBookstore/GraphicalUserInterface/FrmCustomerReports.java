package ec.edu.espe.projectBookstore.GraphicalUserInterface;

import ec.edu.espe.projectBookstore.controller.CustomerReportService;
import ec.edu.espe.projectBookstore.controller.CustomerReportService.Report;
import ec.edu.espe.projectBookstore.controller.PdfTableWriter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.text.MessageFormat;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class FrmCustomerReports extends JFrame {

    private static final String TITLE = "Reportes de clientes";

    private final CustomerReportService reportService = new CustomerReportService();
    private Report currentReport;

    private final DefaultTableModel tableModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblReport = new JTable(tableModel);

    private final JComboBox<String> cmbReport = new JComboBox<>(CustomerReportService.REPORT_NAMES);
    private final JButton btnGenerate = new JButton("Generar");
    private final JButton btnExport = new JButton("Exportar CSV");
    private final JButton btnPdf = new JButton("Exportar PDF");
    private final JButton btnPrint = new JButton("Imprimir");
    private final JButton btnClose = new JButton("Cerrar");
    private final JLabel lblInfo = new JLabel(" ");

    public FrmCustomerReports() {
        setTitle(TITLE);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildWindow();

        btnGenerate.addActionListener(e -> generate());
        cmbReport.addActionListener(e -> generate());
        btnExport.addActionListener(e -> export());
        btnPdf.addActionListener(e -> exportPdf());
        btnPrint.addActionListener(e -> print());
        btnClose.addActionListener(e -> dispose());

        pack();
        setLocationRelativeTo(null);
        generate();
    }

    private void generate() {
        try {
            currentReport = reportService.generate((String) cmbReport.getSelectedItem());
            tableModel.setDataVector(currentReport.rows().toArray(new Object[0][]), currentReport.columns());
            lblInfo.setText(currentReport.rows().size() + " fila(s)");
            setActionsEnabled(true);
        } catch (Exception e) {
            currentReport = null;
            tableModel.setRowCount(0);
            lblInfo.setText(" ");
            setActionsEnabled(false);
            showMessage("No se pudo conectar con la base de datos.", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setActionsEnabled(boolean enabled) {
        btnExport.setEnabled(enabled);
        btnPdf.setEnabled(enabled);
        btnPrint.setEnabled(enabled);
    }

    private void export() {
        File file = chooseFile("csv", "Archivo CSV (*.csv)");
        if (file == null) {
            return;
        }
        try {
            reportService.exportCsv(currentReport, file.toPath());
            showMessage("Reporte exportado en:\n" + file.getAbsolutePath(), JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            showMessage("No se pudo guardar el archivo.", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportPdf() {
        File file = chooseFile("pdf", "Archivo PDF (*.pdf)");
        if (file == null) {
            return;
        }
        try {
            PdfTableWriter.write(currentReport, file.toPath());
            showMessage("PDF generado en:\n" + file.getAbsolutePath(), JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            showMessage("No se pudo guardar el archivo.", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Opens the system print dialog (from there the user can also choose "Save as PDF"). */
    private void print() {
        if (currentReport == null) {
            return;
        }
        try {
            tblReport.print(JTable.PrintMode.FIT_WIDTH,
                    new MessageFormat(currentReport.title()),
                    new MessageFormat("Página {0}"));
        } catch (PrinterException e) {
            showMessage("No se pudo imprimir el reporte.", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** @return the chosen file (with the extension added) or null if the user cancelled. */
    private File chooseFile(String extension, String description) {
        if (currentReport == null) {
            return null;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(description, extension));
        chooser.setSelectedFile(new File(currentReport.title().toLowerCase().replace(' ', '_') + "." + extension));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith("." + extension)) {
            file = new File(file.getParentFile(), file.getName() + "." + extension);
        }
        return file;
    }

    private void showMessage(String message, int type) {
        JOptionPane.showMessageDialog(this, message, TITLE, type);
    }

    private void buildWindow() {
        JPanel top = new JPanel();
        top.add(new JLabel("Reporte:"));
        top.add(cmbReport);
        top.add(btnGenerate);

        JPanel bottom = new JPanel(new BorderLayout());
        JPanel buttons = new JPanel();
        buttons.add(btnPrint);
        buttons.add(btnPdf);
        buttons.add(btnExport);
        buttons.add(btnClose);
        bottom.add(lblInfo, BorderLayout.WEST);
        bottom.add(buttons, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(tblReport);
        scroll.setPreferredSize(new Dimension(800, 300));

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(top, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        setContentPane(content);
    }
}