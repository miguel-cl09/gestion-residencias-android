package com.example.proyectoresidencia;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.annotation.SuppressLint;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public class DocumentoFragment extends Fragment {

    private TextView etTitulo1, etTitulo2, etTitulo3;
    private ImageView guardar1, visualizar1, guardar2, visualizar2, guardar3, visualizar3;

    private TextView tvFechaLimite1, tvFechaLimite2, tvFechaLimite3;
    private static final int PICK_PDF_REQUEST = 1;
    private Uri pdfUri;
    private int pdfActual = 1;

    private String fecha1, fecha2, fecha3;
    private boolean avisoFechasMostrado = false;
    private boolean avisoRechazoMostrado = false;

    public DocumentoFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_documento, container, false);

        etTitulo1 = view.findViewById(R.id.etTitulo1);
        etTitulo2 = view.findViewById(R.id.etTitulo2);
        etTitulo3 = view.findViewById(R.id.etTitulo3);

        tvFechaLimite1  = view.findViewById(R.id.tvFechaLimite1);
        tvFechaLimite2 = view.findViewById(R.id.tvFechaLimite2);
        tvFechaLimite3 = view.findViewById(R.id.tvFechaLimite3);

        guardar1 = view.findViewById(R.id.guardar1);
        visualizar1 = view.findViewById(R.id.visualizar1);
        guardar2 = view.findViewById(R.id.guardar2);
        visualizar2 = view.findViewById(R.id.visualizar2);
        guardar3 = view.findViewById(R.id.guardar3);
        visualizar3 = view.findViewById(R.id.visualizar3);

        desactivarBoton(guardar1);
        desactivarBoton(guardar2);
        desactivarBoton(guardar3);

        cargarTitulos();


        guardar1.setOnClickListener(v -> seleccionarPDF(1));
        guardar2.setOnClickListener(v -> seleccionarPDF(2));
        guardar3.setOnClickListener(v -> seleccionarPDF(3));

        visualizar1.setOnClickListener(v -> visualizarPDF(1));
        visualizar2.setOnClickListener(v -> visualizarPDF(2));
        visualizar3.setOnClickListener(v -> visualizarPDF(3));

        return view;
    }

    private void cargarTitulos() {
        Context ctx = getContext();
        if (ctx == null) {
            // Fragment no adjunto, no tiene sentido seguir
            return;
        }

        PrefManager prefManager = new PrefManager(ctx);
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        DocumentReference docRef = query.getDocuments().get(0).getReference();

                        docRef.collection("calendario").document("fecha1")
                                .addSnapshotListener((doc1, error) -> {
                                    if (!isAdded()) return;
                                    if (doc1 != null && doc1.exists()) {
                                        fecha1 = doc1.getString("fecha");
                                        String titulo = doc1.getString("titulo");
                                        etTitulo1.setText(titulo != null ? titulo : "");

                                        // FECHA LÍMITE EN LA TARJETA 1
                                        if (fecha1 != null && !fecha1.isEmpty()) {
                                            tvFechaLimite1.setText(
                                                    "Fecha límite: " + formatearFechaDDMMYYYY(fecha1));
                                                    programarAlarmas(fecha1, titulo != null ? titulo : "Primera entrega", "fecha1");
                                        } else {
                                            tvFechaLimite1.setText("Fecha límite: -");
                                        }
                                    } else {
                                        fecha1 = null;
                                        etTitulo1.setText("");
                                        tvFechaLimite1.setText("Fecha límite: -");
                                    }
                                    validarFechasSecuenciales();
                                    intentarMostrarAvisoFechas();
                                });

                        docRef.collection("calendario").document("fecha2")
                                .addSnapshotListener((doc2, error) -> {
                                    if (!isAdded()) return;
                                    if (doc2 != null && doc2.exists()) {
                                        fecha2 = doc2.getString("fecha");
                                        String titulo = doc2.getString("titulo");
                                        etTitulo2.setText(titulo != null ? titulo : "");

                                        // FECHA LÍMITE EN LA TARJETA 2
                                        if (fecha2 != null && !fecha2.isEmpty()) {
                                            tvFechaLimite2.setText(
                                                    "Fecha límite: " + formatearFechaDDMMYYYY(fecha2));
                                            programarAlarmas(fecha2, titulo != null ? titulo : "Segunda entrega", "fecha2");
                                        } else {
                                            tvFechaLimite2.setText("Fecha límite: -");
                                        }
                                    } else {
                                        fecha2 = null;
                                        etTitulo2.setText("");
                                        tvFechaLimite2.setText("Fecha límite: -");
                                    }
                                    validarFechasSecuenciales();
                                    intentarMostrarAvisoFechas();
                                });

                        docRef.collection("calendario").document("fecha3")
                                .addSnapshotListener((doc3, error) -> {
                                    if (!isAdded()) return;
                                    if (doc3 != null && doc3.exists()) {
                                        fecha3 = doc3.getString("fecha");
                                        String titulo = doc3.getString("titulo");
                                        etTitulo3.setText(titulo != null ? titulo : "");
                                        // FECHA LÍMITE EN LA TARJETA 1
                                        if (fecha3 != null && !fecha3.isEmpty()) {
                                            tvFechaLimite3.setText(
                                                    "Fecha límite: " + formatearFechaDDMMYYYY(fecha3));
                                            programarAlarmas(fecha3, titulo != null ? titulo : "Entrega final", "fecha3");
                                        } else {
                                            tvFechaLimite3.setText("Fecha límite: -");
                                        }
                                    } else {
                                        fecha3 = null;
                                        etTitulo3.setText("");
                                        tvFechaLimite3.setText("Fecha límite: -");
                                    }
                                    validarFechasSecuenciales();
                                    intentarMostrarAvisoFechas();
                                });

                        // Escuchar el estado de las actividades de seguimiento
                        docRef.collection("seguimiento")
                                .addSnapshotListener((snapshot, error) -> {
                                    if (!isAdded() || snapshot == null) return;

                                    // Si ya mostramos un aviso de rechazo, no repetir
                                    // (puedes declararlo arriba: private boolean avisoRechazoMostrado = false;)
                                    if (avisoRechazoMostrado) return;

                                    boolean hayRechazado = false;
                                    for (DocumentSnapshot d : snapshot.getDocuments()) {
                                        String est = d.getString("estado");
                                        if ("RECHAZADO".equalsIgnoreCase(est)) {
                                            hayRechazado = true;
                                            break;
                                        }
                                    }

                                    if (hayRechazado) {
                                        avisoRechazoMostrado = true;

                                        new AlertDialog.Builder(requireContext())
                                                .setTitle("Actividad rechazada")
                                                .setMessage("Tu actividad fue rechazada. Sube una nueva versión para que pueda ser evaluada de nuevo.")
                                                .setPositiveButton("Entendido", null)
                                                .show();
                                    }
                                });


                    }
                })
                .addOnFailureListener(e -> {
                    if (ctx != null) {
                        Toast.makeText(getContext(), "Error al cargar títulos", Toast.LENGTH_SHORT).show();
                }
        });
    }

    private String formatearFechaDDMMYYYY(String fechaIso) {
        try {
            java.text.SimpleDateFormat sdfIn  = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
            java.text.SimpleDateFormat sdfOut = new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault());
            java.util.Date date = sdfIn.parse(fechaIso);
            return date != null ? sdfOut.format(date) : fechaIso;
        } catch (Exception e) {
            return fechaIso; // si falla, mostramos tal cual
        }
    }

    private void intentarMostrarAvisoFechas() {
        // Evitar mostrar el diálogo varias veces
        if (avisoFechasMostrado) return;

        boolean sinFecha1 = (fecha1 == null || fecha1.trim().isEmpty());
        boolean sinFecha2 = (fecha2 == null || fecha2.trim().isEmpty());
        boolean sinFecha3 = (fecha3 == null || fecha3.trim().isEmpty());

        // Si las 3 están vacías → mostrar aviso
        if (sinFecha1 && sinFecha2 && sinFecha3) {
            avisoFechasMostrado = true;

            if (!isAdded()) return;  // por seguridad

            new AlertDialog.Builder(requireContext())
                    .setTitle("Aún no tienes actividades asignadas")
                    .setMessage(
                            "Tu docente todavía no ha registrado tus actividades y fechas.\n\n" +
                                    "Cuando las asigne, aquí podrás subir tus reportes."
                    )
                    .setPositiveButton("Entendido", null)
                    .show();
        }
    }


    private void validarFechasSecuenciales() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Date hoy = new Date();
        Date hoySinHora = null;

        try {
            // Normaliza 'hoy' para quitar la hora
            hoySinHora = sdf.parse(sdf.format(hoy));

            Date d1 = fecha1 != null ? sdf.parse(fecha1) : null;
            Date d2 = fecha2 != null ? sdf.parse(fecha2) : null;
            Date d3 = fecha3 != null ? sdf.parse(fecha3) : null;

            if (d1 != null && hoySinHora.compareTo(d1) <= 0) {
                activarBoton(guardar1);
                desactivarBoton(guardar2);
                desactivarBoton(guardar3);
            } else if (d1 != null && d2 != null && hoySinHora.after(d1) && hoySinHora.compareTo(d2) <= 0) {
                activarBoton(guardar2);
                desactivarBoton(guardar1);
                desactivarBoton(guardar3);
            } else if (d2 != null && d3 != null && hoySinHora.after(d2) && hoySinHora.compareTo(d3) <= 0) {
                activarBoton(guardar3);
                desactivarBoton(guardar1);
                desactivarBoton(guardar2);
            } else {
                desactivarBoton(guardar1);
                desactivarBoton(guardar2);
                desactivarBoton(guardar3);
            }

        } catch (ParseException e) {
            e.printStackTrace();
        }
    }
    private void activarBoton(ImageView boton) {
        boton.setEnabled(true);
        boton.setAlpha(1f);
    }
    private void desactivarBoton(ImageView boton) {
        boton.setEnabled(false);
        boton.setAlpha(0.3f);
    }
    private void seleccionarPDF(int cual) {
        pdfActual = cual;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/pdf");
        startActivityForResult(Intent.createChooser(intent, "Selecciona un PDF"), PICK_PDF_REQUEST);
    }
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_PDF_REQUEST && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            pdfUri = data.getData();
            guardarEnFirebaseStorage(pdfActual);
        }
    }
    private void guardarEnFirebaseStorage(int cual) {
        if (pdfUri == null) return;

        String nombreUsuario = obtenerUsuario();
        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        String uid = query.getDocuments().get(0).getId(); // ID del documento del usuario
                        String nombreRemoto = "usuarios/" + uid + "/documento" + cual + ".pdf";

                        FirebaseStorage.getInstance()
                                .getReference(nombreRemoto)
                                .putFile(pdfUri)
                                .addOnSuccessListener(taskSnapshot -> taskSnapshot.getStorage().getDownloadUrl()
                                        .addOnSuccessListener(downloadUrl -> {
                                            // Guardamos la URL en Firestore
                                            db.collection("usuario").document(uid)
                                                    .collection("documentos")
                                                    .document("documento" + cual)
                                                    .set(new Documento(downloadUrl.toString()))

                                                    .addOnSuccessListener(aVoid -> {
                                                        Toast.makeText(getContext(), "PDF subido correctamente", Toast.LENGTH_SHORT).show();

                                                        // Cancelar alarmas asociadas al documento entregado
                                                        String fechaId = "fecha" + cual;
                                                        cancelarAlarmasDelDocumento(uid, fechaId);

                                                        //Actualizar seguimiento
                                                        actualizarSeguimiento(uid, cual, downloadUrl.toString());
                                                    })
                                                    .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al guardar URL en Firestore", Toast.LENGTH_SHORT).show());
                                        }))
                                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al subir PDF", Toast.LENGTH_SHORT).show());
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al buscar usuario", Toast.LENGTH_SHORT).show());
    }

    private void actualizarSeguimiento(String uid, int cual, String urlPdf) {
        // Sacamos título y fecha según cuál entrega es
        String titulo = "";
        String fechaLimite = null;

        switch (cual) {
            case 1:
                titulo = etTitulo1.getText().toString();
                fechaLimite = fecha1; // llena en DocumentoFragment
                break;
            case 2:
                titulo = etTitulo2.getText().toString();
                fechaLimite = fecha2;
                break;
            case 3:
                titulo = etTitulo3.getText().toString();
                fechaLimite = fecha3;
                break;
        }

        if (titulo == null) titulo = "";
        if (fechaLimite == null) fechaLimite = "";

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        String docId = "actividad" + cual;

        HashMap<String, Object> datos = new HashMap<>();
        datos.put("numero", cual);
        datos.put("titulo", titulo);
        datos.put("fechaLimite", fechaLimite);
        datos.put("estado", "EN_REVISION");       // siempre que sube PDF pasa a "EN_REVISION"
        datos.put("comentariosDocente", "");      // vacío al inicio
        datos.put("urlPdf", urlPdf);              // link al PDF que subió

        db.collection("usuario")
                .document(uid)
                .collection("seguimiento")
                .document(docId)
                .set(datos)   // set() sobreescribe o crea
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(getContext(), "Seguimiento actualizado", Toast.LENGTH_SHORT).show()
                )
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Error al actualizar seguimiento", Toast.LENGTH_SHORT).show()
                );
    }

    public class Documento {
        private String url;

        public Documento() {}  // Necesario para Firestore

        public Documento(String url) {
            this.url = url;
        }

        public String getUrl() {
            return url;
        }
    }
    private void visualizarPDF(int cual) {
        String nombreUsuario = obtenerUsuario();
        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        String uid = query.getDocuments().get(0).getId();

                        db.collection("usuario")
                                .document(uid)
                                .collection("documentos")
                                .document("documento" + cual)
                                .get()
                                .addOnSuccessListener(doc -> {
                                    if (doc.exists()) {
                                        String url = doc.getString("url");
                                        if (url != null && !url.isEmpty()) {
                                            // Abrir en el navegador o visor externo
                                            Intent intent = new Intent(Intent.ACTION_VIEW);
                                            intent.setDataAndType(Uri.parse(url), "application/pdf");
                                            intent.setFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
                                            startActivity(intent);
                                        } else {
                                            Toast.makeText(getContext(), "URL vacía", Toast.LENGTH_SHORT).show();
                                        }
                                    } else {
                                        Toast.makeText(getContext(), "Documento no encontrado", Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al cargar URL", Toast.LENGTH_SHORT).show());
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al buscar usuario", Toast.LENGTH_SHORT).show());
    }
    private void cancelarAlarmasDelDocumento(String uid, String fechaId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .document(uid)
                .collection("calendario")
                .document(fechaId)
                .collection("notificaciones")
                .get()
                .addOnSuccessListener(snapshot -> {
                    for (var doc : snapshot.getDocuments()) {
                        Object idAlarmaObj = doc.get("idAlarma");
                        if (idAlarmaObj instanceof Number) {
                            int idAlarma = ((Number) idAlarmaObj).intValue();
                            cancelarAlarma(idAlarma); // Cancela con AlarmManager
                        }

                        // Marca como entregado y oculta
                        doc.getReference().update("estado", "entregado", "mostrar", false);
                    }
                });
    }

    private void programarAlarmas(String fecha, String titulo,  String etiquetaFecha) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        try {
            Date fechaEntrega = sdf.parse(fecha);
            if (fechaEntrega == null) return;


            // Día anterior – 22:00
            Calendar cal1 = Calendar.getInstance();
            cal1.setTime(fechaEntrega);
            cal1.add(Calendar.DAY_OF_MONTH, -1);
            cal1.set(Calendar.HOUR_OF_DAY, 19);
            cal1.set(Calendar.MINUTE, 32);
            cal1.set(Calendar.SECOND, 0);
            cal1.set(Calendar.MILLISECOND, 0);
            crearAlarma(cal1, "Recordatorio", "Mañana se entrega: " + titulo, etiquetaFecha);

            // Día de entrega – 3 horarios personalizados
            for (int[] horaYMinuto : new int[][]{{19, 40}, {19, 43}, {11, 46}}) {
                Calendar calEntrega = Calendar.getInstance();
                calEntrega.setTime(fechaEntrega);
                calEntrega.set(Calendar.HOUR_OF_DAY, horaYMinuto[0]);
                calEntrega.set(Calendar.MINUTE, horaYMinuto[1]);
                calEntrega.set(Calendar.SECOND, 0);
                calEntrega.set(Calendar.MILLISECOND, 0);
                crearAlarma(calEntrega, "Entrega", "Hoy se entrega: " + titulo, etiquetaFecha);
            }

            // Día siguiente – 00:00 para marcar como "No se entregó"
            Calendar cal3 = Calendar.getInstance();
            cal3.setTime(fechaEntrega);
            cal3.add(Calendar.DAY_OF_MONTH, 1);
            cal3.set(Calendar.HOUR_OF_DAY, 11);
            cal3.set(Calendar.MINUTE, 50);
            cal3.set(Calendar.SECOND, 0);
            cal3.set(Calendar.MILLISECOND, 0);
            crearAlarma(cal3, "Sin entrega", "No se entregó " + titulo, etiquetaFecha);

        } catch (ParseException e) {
            e.printStackTrace();
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private void crearAlarma(Calendar fecha, String titulo, String mensaje, String etiquetaFecha) {
        if (fecha.getTimeInMillis() <= System.currentTimeMillis()) return; // No alarmas pasadas

        Context context = getContext();
        if (context == null) {
            // El fragment ya no está adjunto -> no intentamos crear la alarma
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        int idUnico = (int) (fecha.getTimeInMillis() % Integer.MAX_VALUE);

        Intent intent = new Intent(context, MiBroadcastReceiver.class);
        intent.putExtra("titulo", titulo);
        intent.putExtra("mensaje", mensaje);
        intent.putExtra("fechaId", etiquetaFecha); // ← IMPORTANTE
        intent.putExtra("idAlarma", idUnico);      // ← IMPORTANTE

        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, idUnico, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        alarmManager.setExact(AlarmManager.RTC_WAKEUP, fecha.getTimeInMillis(), pendingIntent);

        // Guardar en Firestore
        guardarNotificacionEnFirestore(idUnico, titulo, mensaje, fecha, etiquetaFecha);
    }

    //Guardar notificaciones en Firebase
    private void guardarNotificacionEnFirestore(int idAlarma, String titulo, String mensaje, Calendar fechaAlarma, String etiquetaFecha) {
        Context ctx = getContext();
        if (ctx == null) return;

        PrefManager prefManager = new PrefManager(ctx);
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        String uid = querySnapshot.getDocuments().get(0).getId();

                        DocumentReference notiRef = db.collection("usuario")
                                .document(uid)
                                .collection("calendario")
                                .document(etiquetaFecha)
                                .collection("notificaciones")
                                .document("noti_" + idAlarma);

                        SimpleDateFormat sdfFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        SimpleDateFormat sdfHora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

                        HashMap<String, Object> datos = new HashMap<>();
                        datos.put("titulo", titulo);
                        datos.put("mensaje", mensaje);
                        datos.put("fecha", sdfFecha.format(fechaAlarma.getTime()));
                        datos.put("hora", sdfHora.format(fechaAlarma.getTime()));
                        datos.put("estado", "pendiente");
                        datos.put("tipo", "entrega");
                        datos.put("idAlarma", idAlarma);
                        datos.put("mostrar", true);
                        datos.put("uid", uid);

                        notiRef.set(datos);
                    }
                });
    }
    private void cancelarAlarma(int idAlarma) {
        Context context = getContext();
        if (context == null) return;

        Intent intent = new Intent(context, MiBroadcastReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                idAlarma,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarmManager.cancel(pendingIntent);
    }
    private String obtenerUsuario() {
        PrefManager pref = new PrefManager(requireContext());
        return pref.obtenerSesionActiva();
    }
}
