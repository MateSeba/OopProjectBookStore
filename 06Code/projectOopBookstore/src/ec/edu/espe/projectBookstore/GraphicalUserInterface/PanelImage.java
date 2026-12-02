/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.GraphicalUserInterface;

import java.awt.Graphics;
import java.awt.Image;
import javax.swing.ImageIcon;
import javax.swing.JPanel;

/**
 *
 * @author Michael
 */
public class PanelImage extends JPanel {
    private Image background;
     public PanelImage(String route) {
        loadImagen(route);
    }

    public void loadImagen(String route) {
        var url = getClass().getResource(route);
        if (url != null) {
            this.background = new ImageIcon(url).getImage();
        } else {
            System.err.println("No se encontró la imagen: " + route);
            this.background = null;
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (background != null) {
            g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        }
    }
}