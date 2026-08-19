package com.example.proyectoresidencia;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationManagerCompat;

public class EntregarReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int notificationId = intent.getIntExtra("notification_id", -1);

        if (notificationId != -1) {
            // ✅ Cancelar la notificación (se borra de arriba)
            NotificationManagerCompat.from(context).cancel(notificationId);
        }

        // ✅ Abrir MainActivity en fragmento documentos
        Intent abrir = new Intent(context, MainActivity.class);
        abrir.putExtra("abrir_fragmento", "documentos");
        abrir.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(abrir);
    }
}
