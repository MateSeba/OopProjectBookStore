package ec.edu.espe.projectBookstore.controller;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public interface ReportProvider {
    String[] reportNames();

    Report generate(String reportName);
}
