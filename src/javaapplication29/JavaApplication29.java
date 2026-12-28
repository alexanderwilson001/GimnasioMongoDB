package javaapplication29;

public class JavaApplication29 {

    // Punto de inicio de la aplicación: muestra la ventana de inicio de sesión.
    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            new frmLogin().setVisible(true);
        });
        
        System.out.println("Conection Was Effective");
    }
}
