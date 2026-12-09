/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.controller;

import ec.edu.espe.projectBookstore.model.ShoppingCart;
import java.util.Date;

/**
 *
 * @author Michael
 */
public class CartSession {
        private static ShoppingCart cart = new ShoppingCart(0, new Date(), 0f);

    private CartSession() { }

    public static ShoppingCart get() { return cart; }

    public static void clear() { cart = new ShoppingCart(0, new Date(), 0f); }
    
}
