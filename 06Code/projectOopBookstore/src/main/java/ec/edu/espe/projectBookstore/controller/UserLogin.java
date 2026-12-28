/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.controller;

/**
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class UserLogin {
    private static String idUser;
    private static String nameUser;

    public UserLogin(String id, String name) {
        idUser = id;
        nameUser = name;
    }  
    
   public static void LogOut() {
        idUser = null;
        nameUser = null;
    }
    public static String getIdUser() {
        return idUser;
    }

    public static String getNameUser() {
        return nameUser;
    }
}
