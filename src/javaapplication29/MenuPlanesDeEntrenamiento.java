/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package javaapplication29;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import org.bson.Document;

/**
 *
 * @author 001ky
 */
public class MenuPlanesDeEntrenamiento extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(MenuPlanesDeEntrenamiento.class.getName());

    private MongoCollection<Document> coleccion;
    private DefaultTableModel modeloTabla;
    private Integer idSeleccionado = null;
    private List<Document> ejerciciosActuales = new ArrayList<>();

    /*
     * Campos de la pantalla:
     *   tfNombrePlan  = Nombre del plan
     *   cmbCliente    = Cliente (lista con "ID - Nombre")
     *   cmbEntrenador = Entrenador (lista con "ID - Nombre")
     *   tfFechaInicio = Fecha de inicio (AAAA-MM-DD)
     *   tfMaquinas    = Máquinas o herramientas del plan (separadas por coma)
     *   tfEjercicios  = Ejercicios del plan (se gestionan desde el botón "Gestionar...")
     *   chkActivo     = Activo
     */
    public MenuPlanesDeEntrenamiento() {
        initComponents();
        setLocationRelativeTo(null);

        modeloTabla = (DefaultTableModel) tblPlanesDeEntrenamiento.getModel();
        modeloTabla.setColumnIdentifiers(new Object[]{
            "ID", "Plan", "Cliente ID", "Entrenador ID", "Fecha inicio", "Activo", "Máquinas", "Ejercicios"});
        modeloTabla.setRowCount(0);
        tblPlanesDeEntrenamiento.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblPlanesDeEntrenamiento.setRowHeight(24);

        // Tabla con barras de desplazamiento y columnas con ancho propio (no apretadas)
        tblPlanesDeEntrenamiento.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        int[] anchos = {50, 170, 90, 110, 110, 60, 220, 220};
        for (int i = 0; i < anchos.length; i++) {
            tblPlanesDeEntrenamiento.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tblPlanesDeEntrenamiento.getTableHeader().setFont(new java.awt.Font("Segoe UI", 1, 13));
        tblPlanesDeEntrenamiento.setGridColor(new java.awt.Color(220, 220, 220));
        jScrollPane1.setVerticalScrollBarPolicy(javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        jScrollPane1.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tblPlanesDeEntrenamiento.setDefaultEditor(Object.class, null); // las celdas solo se leen

        configurarEventos();
        limpiarCampos();

        // Al cerrar esta ventana, vuelve a mostrarse el menú principal
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                for (java.awt.Frame f : java.awt.Frame.getFrames()) {
                    if (f instanceof MenuPrincipal) f.setVisible(true);
                }
            }
        });

        try {
            coleccion = ConexionMongoDB.obtenerConexion().getCollection("plan_entrenamientos");
            ListasCombo.cargarClientes(cmbCliente);
            ListasCombo.cargarEntrenadores(cmbEntrenador);
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo conectar con MongoDB.\nVerifica que MongoDB esté iniciado.\n\nDetalle: " + e.getMessage());
        }
    }

    // Define qué método se ejecuta al interactuar con los controles de la ventana.
    private void configurarEventos() {
        jButton1.addActionListener(e -> guardarPlan());
        jButton2.addActionListener(e -> actualizarPlan());
        jButton3.addActionListener(e -> eliminarPlan());
        jButton4.addActionListener(e -> limpiarCampos());
        btnEjercicios.addActionListener(e -> abrirDialogoEjercicios());

        tblPlanesDeEntrenamiento.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                llenarCamposDesdeTabla();
            }
        });
    }

    /** Abre una ventana emergente para agregar, editar o quitar ejercicios del plan actual. */
    private void abrirDialogoEjercicios() {
        JDialog dialogo = new JDialog(this, "Ejercicios del Plan", true);
        dialogo.setSize(560, 380);
        dialogo.setLocationRelativeTo(this);
        dialogo.setLayout(new BorderLayout(8, 8));

        // Panel superior para ingresar un ejercicio
        JPanel panelForm = new JPanel(new GridLayout(2, 4, 8, 6));
        panelForm.setBorder(BorderFactory.createEmptyBorder(10, 10, 4, 10));

        JTextField tfEjNombre = new JTextField();
        JTextField tfEjSeries = new JTextField();
        JTextField tfEjReps = new JTextField();
        JTextField tfEjPeso = new JTextField("0");

        panelForm.add(new JLabel("Nombre del ejercicio:"));
        panelForm.add(new JLabel("Series:"));
        panelForm.add(new JLabel("Repeticiones:"));
        panelForm.add(new JLabel("Peso (kg):"));

        panelForm.add(tfEjNombre);
        panelForm.add(tfEjSeries);
        panelForm.add(tfEjReps);
        panelForm.add(tfEjPeso);

        // Tabla de ejercicios del plan
        DefaultTableModel modeloEj = new DefaultTableModel(
                new Object[]{"Nombre", "Series", "Repeticiones", "Peso (kg)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblEj = new JTable(modeloEj);
        tblEj.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblEj.setRowHeight(24);
        tblEj.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        for (Document ej : ejerciciosActuales) {
            Object pesoObj = ej.get("peso");
            double pesoVal = (pesoObj instanceof Number) ? ((Number) pesoObj).doubleValue() : 0.0;
            modeloEj.addRow(new Object[]{
                ej.getString("nombre"),
                ej.get("series"),
                ej.get("repeticiones"),
                pesoVal
            });
        }

        JScrollPane scrollEj = new JScrollPane(tblEj);
        scrollEj.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

        // Botones de acción
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton btnAgregarEj = new JButton("Agregar");
        JButton btnQuitarEj = new JButton("Quitar seleccionado");
        JButton btnAceptarEj = new JButton("Listo");

        btnAgregarEj.setBackground(new java.awt.Color(22, 166, 161));
        btnAgregarEj.setForeground(java.awt.Color.WHITE);
        btnAgregarEj.setFont(new Font("Segoe UI", Font.BOLD, 12));

        btnQuitarEj.setBackground(new java.awt.Color(231, 76, 60));
        btnQuitarEj.setForeground(java.awt.Color.WHITE);
        btnQuitarEj.setFont(new Font("Segoe UI", Font.BOLD, 12));

        btnAceptarEj.setBackground(new java.awt.Color(11, 45, 82));
        btnAceptarEj.setForeground(java.awt.Color.WHITE);
        btnAceptarEj.setFont(new Font("Segoe UI", Font.BOLD, 12));

        btnAgregarEj.addActionListener(ev -> {
            String nombre = tfEjNombre.getText().trim();
            String sSeries = tfEjSeries.getText().trim();
            String sReps = tfEjReps.getText().trim();
            String sPeso = tfEjPeso.getText().trim();

            if (nombre.isEmpty() || sSeries.isEmpty() || sReps.isEmpty()) {
                JOptionPane.showMessageDialog(dialogo,
                        "Nombre, series y repeticiones son obligatorios.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int series;
            int reps;
            double peso = 0.0;
            try {
                series = Integer.parseInt(sSeries);
                reps = Integer.parseInt(sReps);
                if (series <= 0 || reps <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialogo,
                        "Series y repeticiones deben ser números enteros mayores a 0.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!sPeso.isEmpty()) {
                try {
                    peso = Double.parseDouble(sPeso.replace(',', '.'));
                    if (peso < 0 || Double.isNaN(peso) || Double.isInfinite(peso)) throw new NumberFormatException();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(dialogo,
                            "El peso debe ser un número mayor o igual a 0.",
                            "Validación", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }

            modeloEj.addRow(new Object[]{nombre, series, reps, peso});
            tfEjNombre.setText("");
            tfEjSeries.setText("");
            tfEjReps.setText("");
            tfEjPeso.setText("0");
            tfEjNombre.requestFocusInWindow();
        });

        btnQuitarEj.addActionListener(ev -> {
            int fila = tblEj.getSelectedRow();
            if (fila < 0) {
                JOptionPane.showMessageDialog(dialogo,
                        "Selecciona un ejercicio de la tabla para quitarlo.",
                        "Aviso", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            modeloEj.removeRow(fila);
        });

        btnAceptarEj.addActionListener(ev -> {
            List<Document> nuevaLista = new ArrayList<>();
            for (int i = 0; i < modeloEj.getRowCount(); i++) {
                String nombre = String.valueOf(modeloEj.getValueAt(i, 0));
                int series = Integer.parseInt(String.valueOf(modeloEj.getValueAt(i, 1)));
                int reps = Integer.parseInt(String.valueOf(modeloEj.getValueAt(i, 2)));
                double peso = Double.parseDouble(String.valueOf(modeloEj.getValueAt(i, 3)));

                Document docEj = new Document("nombre", nombre)
                        .append("series", series)
                        .append("repeticiones", reps);
                if (peso > 0) {
                    docEj.append("peso", (peso % 1 == 0) ? (int) peso : peso);
                } else {
                    docEj.append("peso", 0);
                }
                nuevaLista.add(docEj);
            }
            ejerciciosActuales = nuevaLista;
            tfEjercicios.setText(ejerciciosATexto(ejerciciosActuales));
            dialogo.dispose();
        });

        panelBotones.add(btnAgregarEj);
        panelBotones.add(btnQuitarEj);
        panelBotones.add(btnAceptarEj);

        dialogo.add(panelForm, BorderLayout.NORTH);
        dialogo.add(scrollEj, BorderLayout.CENTER);
        dialogo.add(panelBotones, BorderLayout.SOUTH);
        dialogo.setVisible(true);
    }

    /** Convierte la fecha guardada en MongoDB (UTC) a texto AAAA-MM-DD. */
    private String fechaATexto(Date fecha) {
        if (fecha == null) return "";
        return fecha.toInstant().atZone(ZoneOffset.UTC).toLocalDate().toString();
    }

    /** Convierte el arreglo de máquinas de MongoDB ["a", "b"] en el texto "a, b". */
    private String maquinasATexto(List<?> maquinas) {
        if (maquinas == null || maquinas.isEmpty()) return "";
        List<String> partes = new ArrayList<>();
        for (Object m : maquinas) partes.add(String.valueOf(m));
        return String.join(", ", partes);
    }

    /** Convierte el texto "a, b" escrito en el campo en una lista de máquinas ["a", "b"]. */
    private List<String> textoAMaquinas(String texto) {
        List<String> maquinas = new ArrayList<>();
        for (String parte : texto.split(",")) {
            if (!parte.trim().isEmpty()) maquinas.add(parte.trim());
        }
        return maquinas;
    }

    /** Resume la lista de ejercicios en una sola línea de texto. */
    private String ejerciciosATexto(List<Document> ejercicios) {
        if (ejercicios == null || ejercicios.isEmpty()) return "";
        List<String> partes = new ArrayList<>();
        for (Document ej : ejercicios) {
            StringBuilder sb = new StringBuilder(String.valueOf(ej.get("nombre")));
            sb.append(" ").append(ej.get("series")).append("x").append(ej.get("repeticiones"));
            Number peso = ej.get("peso", Number.class);
            if (peso != null && peso.doubleValue() > 0) sb.append(" ").append(peso).append("kg");
            partes.add(sb.toString());
        }
        return String.join("; ", partes);
    }

    /** Lee los planes de MongoDB y los muestra en la tabla. */
    // Consulta los planes de entrenamiento y los muestra en la tabla.
    private void cargarTabla() {
        if (coleccion == null) return;
        try {
            modeloTabla.setRowCount(0);
            for (Document doc : coleccion.find().sort(Sorts.ascending("_id"))) {
                modeloTabla.addRow(new Object[]{
                    doc.get("_id"), doc.get("nombrePlan"), doc.get("clienteId"),
                    doc.get("entrenadorId"), fechaATexto(doc.getDate("fechaInicio")),
                    Boolean.TRUE.equals(doc.getBoolean("activo")) ? "Sí" : "No",
                    maquinasATexto(doc.getList("maquinas", Object.class)),
                    ejerciciosATexto(doc.getList("ejercicios", Document.class))
                });
            }
        } catch (Exception e) {
            mostrarError("No se pudieron cargar los planes:\n" + e.getMessage());
        }
    }

    // Registra un plan nuevo cuando todos los datos pasan la validación.
    private void guardarPlan() {
        if (coleccion == null) return;
        if (!camposValidos(false)) return;
        try {
            int nuevoId = siguienteId();
            coleccion.insertOne(crearDocumentoDesdeCampos(nuevoId));
            JOptionPane.showMessageDialog(this, "Plan guardado correctamente. ID: " + nuevoId,
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo guardar el plan:\n" + e.getMessage());
        }
    }

    // Actualiza la información del plan que está seleccionado.
    private void actualizarPlan() {
        if (coleccion == null) return;
        if (idSeleccionado == null) {
            mostrarError("Selecciona un plan de la tabla antes de actualizar.");
            return;
        }
        if (!camposValidos(true)) return;
        try {
            Document datos = crearDocumentoDesdeCampos(idSeleccionado);
            UpdateResult resultado = coleccion.updateOne(Filters.eq("_id", idSeleccionado),
                    Updates.combine(
                            Updates.set("nombrePlan", datos.get("nombrePlan")),
                            Updates.set("clienteId", datos.get("clienteId")),
                            Updates.set("entrenadorId", datos.get("entrenadorId")),
                            Updates.set("fechaInicio", datos.get("fechaInicio")),
                            Updates.set("maquinas", datos.get("maquinas")),
                            Updates.set("ejercicios", datos.get("ejercicios")),
                            Updates.set("activo", datos.get("activo"))));
            if (resultado.getMatchedCount() == 0) {
                mostrarError("No existe el plan seleccionado.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Plan actualizado correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo actualizar el plan:\n" + e.getMessage());
        }
    }

    // Elimina el plan seleccionado de la base de datos.
    private void eliminarPlan() {
        if (coleccion == null) return;
        if (idSeleccionado == null) {
            mostrarError("Selecciona un plan de la tabla antes de eliminar.");
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar el plan con ID " + idSeleccionado + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion != JOptionPane.YES_OPTION) return;
        try {
            DeleteResult resultado = coleccion.deleteOne(Filters.eq("_id", idSeleccionado));
            if (resultado.getDeletedCount() == 0) {
                mostrarError("No se encontró el plan para eliminar.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Plan eliminado correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo eliminar el plan:\n" + e.getMessage());
        }
    }

    /** Siguiente _id disponible: el mayor existente + 1. */
    private int siguienteId() {
        Document ultimo = coleccion.find().sort(Sorts.descending("_id")).first();
        if (ultimo == null || !(ultimo.get("_id") instanceof Number)) return 1;
        return ((Number) ultimo.get("_id")).intValue() + 1;
    }

    /** Arma el documento de MongoDB con lo que hay escrito en los campos. */
    // Reúne los datos del formulario en un documento para MongoDB.
    private Document crearDocumentoDesdeCampos(int id) {
        Date fecha = Date.from(LocalDate.parse(tfFechaInicio.getText().trim())
                .atStartOfDay(ZoneOffset.UTC).toInstant());
        List<Document> copiaEjercicios = new ArrayList<>();
        for (Document ej : ejerciciosActuales) {
            copiaEjercicios.add(new Document(ej));
        }
        return new Document("_id", id)
                .append("clienteId", ListasCombo.obtenerId(cmbCliente))
                .append("entrenadorId", ListasCombo.obtenerId(cmbEntrenador))
                .append("nombrePlan", tfNombrePlan.getText().trim())
                .append("fechaInicio", fecha)
                .append("activo", chkActivo.isSelected())
                .append("maquinas", textoAMaquinas(tfMaquinas.getText()))
                .append("ejercicios", copiaEjercicios);
    }

    // Valida que los campos obligatorios estén completos y que la fecha tenga el formato correcto.
    private boolean camposValidos(boolean paraActualizar) {
        if (paraActualizar && idSeleccionado == null) {
            mostrarError("Selecciona un plan de la tabla.");
            return false;
        }
        if (tfNombrePlan.getText().trim().isEmpty()
                || tfFechaInicio.getText().trim().isEmpty()) {
            mostrarError("El nombre del plan y la fecha de inicio son obligatorios.");
            return false;
        }
        if (ListasCombo.obtenerId(cmbCliente) == null) {
            mostrarError("Elige un cliente de la lista.");
            return false;
        }
        if (ListasCombo.obtenerId(cmbEntrenador) == null) {
            mostrarError("Elige un entrenador de la lista.");
            return false;
        }
        try {
            LocalDate.parse(tfFechaInicio.getText().trim());
        } catch (DateTimeParseException e) {
            mostrarError("La fecha debe tener el formato AAAA-MM-DD (por ejemplo 2026-10-01).");
            return false;
        }
        // El cliente y el entrenador no necesitan comprobarse: se eligen de listas de registros que existen.
        return true;
    }

    private void llenarCamposDesdeTabla() {
        int filaVista = tblPlanesDeEntrenamiento.getSelectedRow();
        if (filaVista < 0) return;
        int fila = tblPlanesDeEntrenamiento.convertRowIndexToModel(filaVista);
        idSeleccionado = Integer.valueOf(modeloTabla.getValueAt(fila, 0).toString());
        tfNombrePlan.setText(textoCelda(fila, 1));
        ListasCombo.seleccionarPorId(cmbCliente, textoCelda(fila, 2));
        ListasCombo.seleccionarPorId(cmbEntrenador, textoCelda(fila, 3));
        tfFechaInicio.setText(textoCelda(fila, 4));
        chkActivo.setSelected("Sí".equals(textoCelda(fila, 5)));
        tfMaquinas.setText(textoCelda(fila, 6));

        ejerciciosActuales = new ArrayList<>();
        if (coleccion != null) {
            try {
                Document doc = coleccion.find(Filters.eq("_id", idSeleccionado)).first();
                if (doc != null) {
                    List<Document> lista = doc.getList("ejercicios", Document.class);
                    if (lista != null) {
                        for (Document ej : lista) {
                            ejerciciosActuales.add(new Document(ej));
                        }
                    }
                }
            } catch (Exception e) {
                logger.warning("No se pudieron leer los ejercicios del plan: " + e.getMessage());
            }
        }
        tfEjercicios.setText(ejerciciosATexto(ejerciciosActuales));
    }

    private String textoCelda(int fila, int columna) {
        Object valor = modeloTabla.getValueAt(fila, columna);
        return valor == null ? "" : valor.toString();
    }

    private void limpiarCampos() {
        idSeleccionado = null;
        ejerciciosActuales = new ArrayList<>();
        tfNombrePlan.setText("");
        cmbCliente.setSelectedIndex(-1);     // ningún cliente elegido
        cmbEntrenador.setSelectedIndex(-1);  // ningún entrenador elegido
        tfFechaInicio.setText("");
        tfMaquinas.setText("");
        tfEjercicios.setText("");
        chkActivo.setSelected(true);
        tblPlanesDeEntrenamiento.clearSelection();
        tfNombrePlan.requestFocusInWindow();
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panelCampos = new javax.swing.JPanel();
        lblNombre = new javax.swing.JLabel();
        lblEdad = new javax.swing.JLabel();
        lblTelefono = new javax.swing.JLabel();
        lblCorreo = new javax.swing.JLabel();
        lblActivo = new javax.swing.JLabel();
        lblMaquinas = new javax.swing.JLabel();
        lblEjercicios = new javax.swing.JLabel();
        tfNombrePlan = new javax.swing.JTextField();
        cmbCliente = new javax.swing.JComboBox<>();
        cmbEntrenador = new javax.swing.JComboBox<>();
        tfFechaInicio = new javax.swing.JTextField();
        tfMaquinas = new javax.swing.JTextField();
        tfEjercicios = new javax.swing.JTextField();
        btnEjercicios = new javax.swing.JButton();
        chkActivo = new javax.swing.JCheckBox();
        panelTabla = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblPlanesDeEntrenamiento = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton4 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setResizable(false);

        panelCampos.setBackground(new java.awt.Color(255, 255, 255));
        panelCampos.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        lblNombre.setBackground(new java.awt.Color(27, 43, 75));
        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblNombre.setText("Nombre Del Plan :");

        lblEdad.setBackground(new java.awt.Color(27, 43, 75));
        lblEdad.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblEdad.setText("Cliente ID : ");

        lblTelefono.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblTelefono.setText("EntrenadorID : ");

        lblCorreo.setBackground(new java.awt.Color(27, 43, 75));
        lblCorreo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblCorreo.setText("Fecha Inicio : ");

        lblActivo.setBackground(new java.awt.Color(27, 43, 75));
        lblActivo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblActivo.setText("Estado :");

        lblMaquinas.setBackground(new java.awt.Color(27, 43, 75));
        lblMaquinas.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblMaquinas.setText("Máquinas : ");

        lblEjercicios.setBackground(new java.awt.Color(27, 43, 75));
        lblEjercicios.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblEjercicios.setText("Ejercicios : ");

        tfNombrePlan.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfNombrePlan.setForeground(new java.awt.Color(27, 43, 75));

        cmbCliente.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbCliente.setForeground(new java.awt.Color(27, 43, 75));

        cmbEntrenador.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbEntrenador.setForeground(new java.awt.Color(27, 43, 75));

        tfFechaInicio.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfFechaInicio.setForeground(new java.awt.Color(27, 43, 75));

        tfMaquinas.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfMaquinas.setForeground(new java.awt.Color(27, 43, 75));

        tfEjercicios.setEditable(false);
        tfEjercicios.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfEjercicios.setForeground(new java.awt.Color(27, 43, 75));

        btnEjercicios.setBackground(new java.awt.Color(11, 45, 82));
        btnEjercicios.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnEjercicios.setForeground(new java.awt.Color(255, 255, 255));
        btnEjercicios.setText("Agregar / Ver");
        btnEjercicios.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        chkActivo.setSelected(true);
        chkActivo.setText("Activo");

        javax.swing.GroupLayout panelCamposLayout = new javax.swing.GroupLayout(panelCampos);
        panelCampos.setLayout(panelCamposLayout);
        panelCamposLayout.setHorizontalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblNombre)
                    .addComponent(lblEdad)
                    .addComponent(lblActivo)
                    .addComponent(lblEjercicios))
                .addGap(6, 6, 6)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(panelCamposLayout.createSequentialGroup()
                        .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(tfNombrePlan, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                            .addComponent(cmbCliente, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                            .addComponent(chkActivo))
                        .addGap(24, 24, 24)
                        .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblCorreo)
                            .addComponent(lblTelefono)
                            .addComponent(lblMaquinas))
                        .addGap(6, 6, 6)
                        .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(tfFechaInicio, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                            .addComponent(cmbEntrenador, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                            .addComponent(tfMaquinas, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)))
                    .addGroup(panelCamposLayout.createSequentialGroup()
                        .addComponent(tfEjercicios)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnEjercicios, javax.swing.GroupLayout.PREFERRED_SIZE, 105, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(12, 12, 12))
        );
        panelCamposLayout.setVerticalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblNombre)
                    .addComponent(tfNombrePlan, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblCorreo)
                    .addComponent(tfFechaInicio, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblEdad)
                    .addComponent(cmbCliente, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTelefono)
                    .addComponent(cmbEntrenador, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblActivo)
                    .addComponent(chkActivo)
                    .addComponent(lblMaquinas)
                    .addComponent(tfMaquinas, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblEjercicios)
                    .addComponent(tfEjercicios, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnEjercicios, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12))
        );

        panelTabla.setBackground(new java.awt.Color(255, 255, 255));
        panelTabla.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        tblPlanesDeEntrenamiento.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Nombre Del Plan", "ClienteID", "EntrenadorID", "FechaInicio", "Activo"
            }
        ));
        jScrollPane1.setViewportView(tblPlanesDeEntrenamiento);

        javax.swing.GroupLayout panelTablaLayout = new javax.swing.GroupLayout(panelTabla);
        panelTabla.setLayout(panelTablaLayout);
        panelTablaLayout.setHorizontalGroup(
            panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelTablaLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 580, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(14, Short.MAX_VALUE))
        );
        panelTablaLayout.setVerticalGroup(
            panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, panelTablaLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 233, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(200, 200, 200))
        );

        jPanel1.setBackground(new java.awt.Color(153, 153, 153));
        jPanel1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        jButton1.setBackground(new java.awt.Color(22, 166, 161));
        jButton1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton1.setForeground(new java.awt.Color(255, 255, 255));
        jButton1.setText("Guardar");
        jButton1.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jButton2.setBackground(new java.awt.Color(11, 45, 82));
        jButton2.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton2.setForeground(new java.awt.Color(255, 255, 255));
        jButton2.setText("Actualizar");
        jButton2.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jButton3.setBackground(new java.awt.Color(231, 76, 60));
        jButton3.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton3.setForeground(new java.awt.Color(255, 255, 255));
        jButton3.setText("Eliminar");
        jButton3.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jButton4.setBackground(new java.awt.Color(113, 128, 150));
        jButton4.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton4.setForeground(new java.awt.Color(255, 255, 255));
        jButton4.setText("Limpiar");
        jButton4.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(55, 55, 55)
                .addComponent(jButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 82, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(51, 51, 51)
                .addComponent(jButton2)
                .addGap(51, 51, 51)
                .addComponent(jButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(51, 51, 51)
                .addComponent(jButton4, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jButton3)
                    .addComponent(jButton4)
                    .addComponent(jButton2)
                    .addComponent(jButton1))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(panelCampos, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(panelTabla, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(panelCampos, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(panelTabla, javax.swing.GroupLayout.PREFERRED_SIZE, 252, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(12, 12, 12))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new MenuPlanesDeEntrenamiento().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnEjercicios;
    private javax.swing.JCheckBox chkActivo;
    private javax.swing.JComboBox<String> cmbCliente;
    private javax.swing.JComboBox<String> cmbEntrenador;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton4;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblActivo;
    private javax.swing.JLabel lblCorreo;
    private javax.swing.JLabel lblEdad;
    private javax.swing.JLabel lblEjercicios;
    private javax.swing.JLabel lblMaquinas;
    private javax.swing.JLabel lblNombre;
    private javax.swing.JLabel lblTelefono;
    private javax.swing.JPanel panelCampos;
    private javax.swing.JPanel panelTabla;
    private javax.swing.JTable tblPlanesDeEntrenamiento;
    private javax.swing.JTextField tfEjercicios;
    private javax.swing.JTextField tfFechaInicio;
    private javax.swing.JTextField tfMaquinas;
    private javax.swing.JTextField tfNombrePlan;
    // End of variables declaration//GEN-END:variables
}
