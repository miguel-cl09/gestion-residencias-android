package com.example.proyectoresidencia;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public class CalendarioFragment extends Fragment {

    private ImageView fecha1, fecha2, fecha3;
    private TextView textFecha1, textFecha2, textFecha3;
    private EditText etTitulo1, etTitulo2, etTitulo3;
    private RadioButton radioFecha1, radioFecha2, radioFecha3;
    private Button btnBorrar;
    private boolean cargando = false;

    public CalendarioFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_calendario, container, false);

        fecha1 = view.findViewById(R.id.fecha1);
        fecha2 = view.findViewById(R.id.fecha2);
        fecha3 = view.findViewById(R.id.fecha3);

        textFecha1 = view.findViewById(R.id.textFecha1);
        textFecha2 = view.findViewById(R.id.textFecha2);
        textFecha3 = view.findViewById(R.id.textFecha3);

        etTitulo1 = view.findViewById(R.id.etTitulo1);
        etTitulo2 = view.findViewById(R.id.etTitulo2);
        etTitulo3 = view.findViewById(R.id.etTitulo3);


        radioFecha1 = view.findViewById(R.id.radioFecha1);
        radioFecha2 = view.findViewById(R.id.radioFecha2);
        radioFecha3 = view.findViewById(R.id.radioFecha3);

        btnBorrar = view.findViewById(R.id.btnBorrar);

        activar(fecha1, textFecha1, etTitulo1, radioFecha1);
        fecha1.setOnClickListener(v -> mostrarDatePicker(textFecha1));

        desactivar(fecha2, textFecha2, etTitulo2, radioFecha2);
        desactivar(fecha3, textFecha3, etTitulo3, radioFecha3);

        cargarFechasDesdeFirebase();

        configurarRadio(radioFecha1, textFecha1, etTitulo1, "Fecha 1", fecha2, textFecha2, etTitulo2, radioFecha2);
        configurarRadio(radioFecha2, textFecha2, etTitulo2, "Fecha 2", fecha3, textFecha3, etTitulo3, radioFecha3);
        configurarRadio(radioFecha3, textFecha3, etTitulo3, "Fecha 3", null, null, null, null);

        btnBorrar.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Confirmar borrado")
                    .setMessage("¿Estás seguro de que deseas borrar todas las fechas?")
                    .setPositiveButton("Sí", (dialog, which) -> borrarFechasDeFirebase())
                    .setNegativeButton("Cancelar", null)
                    .show();
        });

        return view;
    }
    private void mostrarDatePicker(TextView campoFecha) {
        final Calendar calendar = Calendar.getInstance();
        int anio = calendar.get(Calendar.YEAR);
        int mes = calendar.get(Calendar.MONTH);
        int dia = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            Calendar selectedDate = Calendar.getInstance();
            selectedDate.set(year, month, dayOfMonth);

            int diaSemana = selectedDate.get(Calendar.DAY_OF_WEEK);
            if (diaSemana == Calendar.SATURDAY || diaSemana == Calendar.SUNDAY) {
                Toast.makeText(getContext(), "No se permiten sábados ni domingos", Toast.LENGTH_SHORT).show();
                return;
            }

            if (campoFecha == textFecha2) {
                Calendar f1 = parseFecha(textFecha1.getText().toString());
                if (f1 != null && (selectedDate.before(f1) || selectedDate.equals(f1))) {
                    Toast.makeText(getContext(), "La Fecha 2 debe ser posterior a la Fecha 1", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            if (campoFecha == textFecha3) {
                Calendar f2 = parseFecha(textFecha2.getText().toString());
                if (f2 != null && (selectedDate.before(f2) || selectedDate.equals(f2))) {
                    Toast.makeText(getContext(), "La Fecha 3 debe ser posterior a la Fecha 2", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            String fechaFormateada = sdf.format(selectedDate.getTime());

            if ((campoFecha != textFecha1 && fechaFormateada.equals(textFecha1.getText().toString())) ||
                    (campoFecha != textFecha2 && fechaFormateada.equals(textFecha2.getText().toString())) ||
                    (campoFecha != textFecha3 && fechaFormateada.equals(textFecha3.getText().toString()))) {
                Toast.makeText(getContext(), "Esa fecha ya fue seleccionada en otra sección", Toast.LENGTH_SHORT).show();
                return;
            }

            campoFecha.setText(fechaFormateada);
        }, anio, mes, dia);

        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);

        dialog.show();
    }
    private Calendar parseFecha(String fecha) {
        if (fecha.equals("Fecha")) return null;
        String[] partes = fecha.contains("/") ? fecha.split("/") : fecha.split("-");
        if (partes.length != 3) return null;
        Calendar c = Calendar.getInstance();
        c.set(Integer.parseInt(partes[0]), Integer.parseInt(partes[1]) - 1, Integer.parseInt(partes[2]));
        return c;
    }
    private void configurarRadio(RadioButton radio, TextView texto, EditText titulo, String etiqueta,
                                 ImageView siguienteIcono, TextView siguienteTexto, EditText siguienteTitulo, RadioButton siguienteRadio) {

        radio.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (cargando) return;

            if (isChecked && radio.isEnabled()) {
                String fecha = texto.getText().toString();
                String tituloTexto = titulo.getText().toString();

                if (fecha.equals("Fecha") || fecha.trim().isEmpty()) {
                    Toast.makeText(getContext(), "Selecciona una fecha antes de guardar", Toast.LENGTH_SHORT).show();
                    radio.setChecked(false);
                    return;
                }

                if (tituloTexto.trim().isEmpty()) {
                    Toast.makeText(getContext(), "Agrega un título antes de guardar", Toast.LENGTH_SHORT).show();
                    radio.setChecked(false);
                    return;
                }

                guardarEnFirebase(etiqueta, fecha, tituloTexto);
                radio.setEnabled(false); radio.setAlpha(0.4f);
                desactivarIconoYTextoPorGuardado(texto, titulo);

                if (siguienteIcono != null) {
                    activar(siguienteIcono, siguienteTexto, siguienteTitulo, siguienteRadio);
                    siguienteIcono.setOnClickListener(v -> mostrarDatePicker(siguienteTexto));
                }
            }
        });
    }
    private void guardarEnFirebase(String etiqueta, String fecha, String titulo) {
        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentReference docRef = querySnapshot.getDocuments().get(0).getReference();
                        String id = etiqueta.toLowerCase().replace(" ", "");

                        HashMap<String, Object> datos = new HashMap<>();
                        datos.put("fecha", fecha);
                        datos.put("titulo", titulo);

                        docRef.collection("calendario").document(id).set(datos)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(getContext(), "Guardado correctamente en Firebase", Toast.LENGTH_SHORT).show();
                                    programarAlarmas(fecha, titulo);  // ← Aquí se llaman las 3 alarmas
                                })
                                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al guardar", Toast.LENGTH_SHORT).show());
                    }
                });
    }
    private void cargarFechasDesdeFirebase() {
        cargando = true;

        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        DocumentReference docRef = query.getDocuments().get(0).getReference();

                        // Cargar fecha1
                        docRef.collection("calendario").document("fecha1")
                                .get()
                                .addOnSuccessListener(doc1 -> {
                                    if (doc1.exists()) {
                                        String fecha = doc1.getString("fecha");
                                        String titulo = doc1.getString("titulo");

                                        radioFecha1.setOnCheckedChangeListener(null);
                                        textFecha1.setText(fecha);
                                        etTitulo1.setText(titulo);
                                        radioFecha1.setChecked(true);
                                        radioFecha1.setEnabled(false);
                                        radioFecha1.setAlpha(0.4f);
                                        desactivarIconoYTextoPorGuardado(textFecha1, etTitulo1);

                                        activar(fecha2, textFecha2, etTitulo2, radioFecha2);
                                        fecha2.setOnClickListener(v -> mostrarDatePicker(textFecha2));
                                        configurarRadio(radioFecha1, textFecha1, etTitulo1, "Fecha 1", fecha2, textFecha2, etTitulo2, radioFecha2);

                                        programarAlarmas(fecha, titulo); //programar si ya exixte la fecha
                                    }

                                    // Cargar fecha2
                                    docRef.collection("calendario").document("fecha2")
                                            .get()
                                            .addOnSuccessListener(doc2 -> {
                                                if (doc2.exists()) {
                                                    String fecha = doc2.getString("fecha");
                                                    String titulo = doc2.getString("titulo");

                                                    radioFecha2.setOnCheckedChangeListener(null);
                                                    textFecha2.setText(fecha);
                                                    etTitulo2.setText(titulo);
                                                    radioFecha2.setChecked(true);
                                                    radioFecha2.setEnabled(false);
                                                    radioFecha2.setAlpha(0.4f);
                                                    desactivarIconoYTextoPorGuardado(textFecha2, etTitulo2);

                                                    activar(fecha3, textFecha3, etTitulo3, radioFecha3);
                                                    fecha3.setOnClickListener(v -> mostrarDatePicker(textFecha3));
                                                    configurarRadio(radioFecha2, textFecha2, etTitulo2, "Fecha 2", fecha3, textFecha3, etTitulo3, radioFecha3);

                                                    programarAlarmas(fecha, titulo); //programar si ya exixte la fecha
                                                }

                                                // Cargar fecha3
                                                docRef.collection("calendario").document("fecha3")
                                                        .get()
                                                        .addOnSuccessListener(doc3 -> {
                                                            if (doc3.exists()) {
                                                                String fecha = doc3.getString("fecha");
                                                                String titulo = doc3.getString("titulo");

                                                                radioFecha3.setOnCheckedChangeListener(null);
                                                                textFecha3.setText(fecha);
                                                                etTitulo3.setText(titulo);
                                                                radioFecha3.setChecked(true);
                                                                radioFecha3.setEnabled(false);
                                                                radioFecha3.setAlpha(0.4f);
                                                                desactivarIconoYTextoPorGuardado(textFecha3, etTitulo3);
                                                                configurarRadio(radioFecha3, textFecha3, etTitulo3, "Fecha 3", null, null, null, null);

                                                                programarAlarmas(fecha, titulo); //programar si ya exixte la fecha
                                                            }

                                                            cargando = false;
                                                        });
                                            });
                                });
                    } else {
                        cargando = false;
                    }
                });
    }
    private void borrarFechasDeFirebase() {
        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        DocumentReference docRef = query.getDocuments().get(0).getReference();
                        String uid = query.getDocuments().get(0).getId();

                        // Eliminar fechas
                        String[] etiquetas = {"fecha1", "fecha2", "fecha3"};
                        for (String id : etiquetas) {
                            docRef.collection("calendario").document(id).delete();

                            // Eliminar subcolección de notificaciones
                            db.collection("usuario")
                                    .document(uid)
                                    .collection("calendario")
                                    .document(id)
                                    .collection("notificaciones")
                                    .get()
                                    .addOnSuccessListener(snapshot -> {
                                        for (var doc : snapshot.getDocuments()) {
                                            Object idAlarmaObj = doc.get("idAlarma");
                                            if (idAlarmaObj instanceof Number) {
                                                cancelarAlarma(((Number) idAlarmaObj).intValue());
                                            }
                                            doc.getReference().delete();
                                        }
                                    });
                        }

                        // Eliminar documentos Firestore
                        for (int i = 1; i <= 3; i++) {
                            docRef.collection("documentos").document("documento" + i).delete();
                        }

                        // Eliminar PDFs
                        FirebaseStorage storage = FirebaseStorage.getInstance();
                        for (int i = 1; i <= 3; i++) {
                            storage.getReference("usuarios/" + uid + "/documento" + i + ".pdf")
                                    .delete();
                        }

                        resetUI();
                        Toast.makeText(getContext(), "Fechas y documentos borrados correctamente", Toast.LENGTH_SHORT).show();
                    }
                });
    }
    private void resetUI() {
        textFecha1.setText("Fecha"); textFecha2.setText("Fecha"); textFecha3.setText("Fecha");
        etTitulo1.setText(""); etTitulo2.setText(""); etTitulo3.setText("");
        radioFecha1.setChecked(false); radioFecha2.setChecked(false); radioFecha3.setChecked(false);

        radioFecha1.setEnabled(true); radioFecha1.setAlpha(1f);
        radioFecha2.setEnabled(false); radioFecha2.setAlpha(0.4f);
        radioFecha3.setEnabled(false); radioFecha3.setAlpha(0.4f);

        activar(fecha1, textFecha1, etTitulo1, radioFecha1);
        desactivar(fecha2, textFecha2, etTitulo2, radioFecha2);
        desactivar(fecha3, textFecha3, etTitulo3, radioFecha3);

        fecha1.setOnClickListener(v2 -> mostrarDatePicker(textFecha1));
    }
    private void desactivarIconoYTextoPorGuardado(TextView texto, EditText titulo) {
        ImageView icono = texto == textFecha1 ? fecha1 : texto == textFecha2 ? fecha2 : fecha3;
        icono.setOnClickListener(null);
        icono.setEnabled(false); icono.setAlpha(0.4f);
        texto.setEnabled(false); texto.setAlpha(0.4f);
        titulo.setEnabled(false); titulo.setAlpha(0.4f);
    }
    private void programarAlarmas(String fecha, String titulo) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        try {
            Date fechaEntrega = sdf.parse(fecha);
            if (fechaEntrega == null) return;

            String etiquetaFecha = null;
            if (textFecha1.getText().toString().equals(fecha)) etiquetaFecha = "fecha1";
            else if (textFecha2.getText().toString().equals(fecha)) etiquetaFecha = "fecha2";
            else if (textFecha3.getText().toString().equals(fecha)) etiquetaFecha = "fecha3";

            if (etiquetaFecha == null) return;

            // Día anterior – 22:00
            Calendar cal1 = Calendar.getInstance();
            cal1.setTime(fechaEntrega);
            cal1.add(Calendar.DAY_OF_MONTH, -1);
            cal1.set(Calendar.HOUR_OF_DAY, 11);
            cal1.set(Calendar.MINUTE, 50);
            cal1.set(Calendar.SECOND, 0);
            cal1.set(Calendar.MILLISECOND, 0);
            crearAlarma(cal1, "Recordatorio", "Mañana se entrega: " + titulo, etiquetaFecha);

            // Día de entrega – 3 horarios personalizados
            for (int[] horaYMinuto : new int[][]{{11, 46}, {11, 47}, {11, 48}}) {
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
    private void crearAlarma(Calendar fecha, String titulo, String mensaje, String etiquetaFecha) {
        if (fecha.getTimeInMillis() <= System.currentTimeMillis()) return; // No alarmas pasadas

        Context context = requireContext();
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
        PrefManager prefManager = new PrefManager(requireContext());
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
        Context context = requireContext();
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
    private void desactivar(ImageView icono, TextView texto, EditText titulo, RadioButton radio) {
        icono.setEnabled(false); icono.setAlpha(0.4f);
        texto.setEnabled(false); texto.setAlpha(0.4f);
        titulo.setEnabled(false); titulo.setAlpha(0.4f);
        radio.setEnabled(false); radio.setAlpha(0.4f);
    }
    private void activar(ImageView icono, TextView texto, EditText titulo, RadioButton radio) {
        icono.setEnabled(true); icono.setAlpha(1f);
        texto.setEnabled(true); texto.setAlpha(1f);
        titulo.setEnabled(true); titulo.setAlpha(1f);
        radio.setEnabled(true); radio.setAlpha(1f);
    }
    @Override
    public void onResume() {
        super.onResume();
    }
}