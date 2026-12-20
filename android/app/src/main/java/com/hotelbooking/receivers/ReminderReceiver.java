package com.hotelbooking.receivers;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.hotelbooking.activities.auth.LoginActivity;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        // Recuperation de l'identifiant de la reservation

        int id = intent.getIntExtra("booking_id", -1);

        if (id <= 0) {
            return;
        }

        String channelId = "reservation_reminders";

        // Creation du canal de notifications

        if (Build.VERSION.SDK_INT >= 26) {

            NotificationManager manager =
                    context.getSystemService(
                            NotificationManager.class
                    );

            manager.createNotificationChannel(

                    new NotificationChannel(
                            channelId,
                            "Rappels des réservations",
                            NotificationManager.IMPORTANCE_DEFAULT
                    )
            );
        }

        // Verification de la permission Android

        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        // Ouverture de l'application

        Intent launch = new Intent(
                context,
                LoginActivity.class
        );

        PendingIntent target = PendingIntent.getActivity(

                context,

                id,

                launch,

                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        // Construction de la notification

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        context,
                        channelId
                )

                .setSmallIcon(
                        android.R.drawable.ic_dialog_info
                )

                .setContentTitle("Smart-Booking")

                .setContentText(
                        "Rappel pour la réservation #" + id
                )

                .setContentIntent(target)

                .setAutoCancel(true);

        // Affichage de la notification

        NotificationManagerCompat.from(context)

                .notify(id, builder.build());
    }
}