package ec.edu.espe.projectBookstore.controller;

import java.util.List;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public record Report(String title, String[] columns, List<Object[]> rows) { }
