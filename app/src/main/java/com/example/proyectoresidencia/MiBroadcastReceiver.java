package com.example.proyectoresidencia;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

public class MiBroadcastReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        PrefManager prefManager = new PrefManager(context);
        String usuario = prefManager.obtenerSesionActiva();
        if (usuario == null) return;

        String titulo = intent.getStringExtra("titulo");
        String mensaje = intent.getStringExtra("mensaje");

        boolean mostrarBoton = true;
        if (titulo.trim().equalsIgnoreCase("Sin entrega") || mensaje.trim().startsWith("No se entregó")) {
            mostrarBoton = false;
        }

        // ID único basado en título
        int notificationId = titulo.hashCode();

        // ✅ Intent para el botón "Entregar" (con acción única)
        Intent entregarIntent = new Intent(context, EntregarReceiver.class);
        entregarIntent.setAction("entregar_" + notificationId); // <-- hace único el Intent
        entregarIntent.putExtra("notification_id", notificationId);

        PendingIntent entregarPendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId,
                entregarIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Crear notificación
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "ALARM_CHANNEL_V2")
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(titulo)
                .setContentText(mensaje)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        if (mostrarBoton) {
            NotificationCompat.Action actionEntregar = new NotificationCompat.Action.Builder(
                    android.R.color.transparent,  // sin ícono visible
                    "Entregar",
                    entregarPendingIntent
            ).build();

            builder.addAction(actionEntregar);
        }

        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        manager.notify(notificationId, builder.build());
    }
}
