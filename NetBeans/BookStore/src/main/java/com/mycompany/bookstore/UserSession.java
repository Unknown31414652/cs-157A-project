/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookstore;

/**
 *
 * @author Wayfleh
 */
public class UserSession{
    public static String role;
    
    public static void setRole(String userRole){
        role = userRole;
    }
    
    public static String getRole(){
        return role;
    }
    
    public static boolean isAdmin(){
        return "ADMIN".equalsIgnoreCase(role);
    }
    
}
