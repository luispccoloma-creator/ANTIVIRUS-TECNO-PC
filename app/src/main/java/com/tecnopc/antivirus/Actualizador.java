package com.tecnopc.antivirus;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.widget.Toast;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

class Actualizador {
    private static final String REPO = "luispccoloma-creator/ANTIVIRUS-TECNO-PC";
    private static final String ACCION = "com.tecnopc.antivirus.INSTALAR";
    private final Activity app;
    private int tamano;

    private final BroadcastReceiver receptor = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int estado = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
            if (estado == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                app.startActivity((Intent) i.getParcelableExtra(Intent.EXTRA_INTENT));
            } else if (estado != PackageInstaller.STATUS_SUCCESS) {
                avisar("No se instaló la actualización");
            }
        }
    };

    Actualizador(Activity app) {
        this.app = app;
        IntentFilter filtro = new IntentFilter(ACCION);
        if (Build.VERSION.SDK_INT >= 33) {
            app.registerReceiver(receptor, filtro, Context.RECEIVER_NOT_EXPORTED);
        } else {
            app.registerReceiver(receptor, filtro);
        }
    }

    void cerrar() {
        app.unregisterReceiver(receptor);
    }

    private void avisar(String texto) {
        app.runOnUiThread(() -> Toast.makeText(app, texto, Toast.LENGTH_LONG).show());
    }

    private InputStream abrir(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        if (c.getResponseCode() != 200) throw new IOException("Error " + c.getResponseCode());
        tamano = c.getContentLength();
        return c.getInputStream();
    }

    void buscar() {
        avisar("Buscando actualización...");
        new Thread(() -> {
            try (InputStream in = abrir("https://api.github.com/repos/" + REPO + "/releases/latest")) {
                ByteArrayOutputStream texto = new ByteArrayOutputStream();
                copiar(in, texto, null, null);
                String etiqueta = new JSONObject(texto.toString("UTF-8")).getString("tag_name");
                int nueva = Integer.parseInt(etiqueta.replace("v", ""));
                int actual = app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionCode;
                if (nueva <= actual) {
                    avisar("Ya tienes la última versión");
                    return;
                }
                app.runOnUiThread(() -> new AlertDialog.Builder(app)
                        .setTitle("Hay una versión nueva")
                        .setMessage("¿Deseas actualizar a la versión 1." + nueva + "?")
                        .setPositiveButton("Actualizar", (d, w) -> instalar())
                        .setNegativeButton("Después", null)
                        .show());
            } catch (Exception e) {
                avisar("No se pudo buscar. Revisa tu Internet.");
            }
        }).start();
    }

    private void instalar() {
        android.widget.LinearLayout caja = new android.widget.LinearLayout(app);
        caja.setOrientation(android.widget.LinearLayout.VERTICAL);
        caja.setPadding(60, 30, 60, 30);
        android.widget.ProgressBar barra = new android.widget.ProgressBar(
                app, null, android.R.attr.progressBarStyleHorizontal);
        android.widget.TextView porciento = new android.widget.TextView(app);
        porciento.setText("0 %");
        caja.addView(barra);
        caja.addView(porciento);
        AlertDialog ventana = new AlertDialog.Builder(app)
                .setTitle("Descargando actualización")
                .setView(caja)
                .setCancelable(false)
                .show();
        new Thread(() -> {
            try {
                PackageInstaller instalador = app.getPackageManager().getPackageInstaller();
                int id = instalador.createSession(new PackageInstaller.SessionParams(
                        PackageInstaller.SessionParams.MODE_FULL_INSTALL));
                try (PackageInstaller.Session sesion = instalador.openSession(id)) {
                    try (InputStream in = abrir("https://github.com/" + REPO
                                 + "/releases/latest/download/antivirus-tecno-pc.apk");
                         OutputStream out = sesion.openWrite("app.apk", 0, -1)) {
                        copiar(in, out, barra, porciento);
                        sesion.fsync(out);
                    }
                    int banderas = PendingIntent.FLAG_UPDATE_CURRENT;
                    if (Build.VERSION.SDK_INT >= 31) banderas |= PendingIntent.FLAG_MUTABLE;
                    PendingIntent aviso = PendingIntent.getBroadcast(app, id,
                            new Intent(ACCION).setPackage(app.getPackageName()), banderas);
                    sesion.commit(aviso.getIntentSender());
                    app.runOnUiThread(ventana::dismiss);
                }
            } catch (Exception e) {
                app.runOnUiThread(ventana::dismiss);
                avisar("Falló la descarga. Intenta otra vez.");
            }
        }).start();
    }

    private void copiar(InputStream in, OutputStream out, android.widget.ProgressBar barra,
                        android.widget.TextView porciento) throws IOException {
        long leido = 0;
        int anterior = 0;
        byte[] bloque = new byte[65536];
        int n;
        while ((n = in.read(bloque)) != -1) {
            out.write(bloque, 0, n);
            leido += n;
            if (barra != null && tamano > 0) {
                int avance = (int) (leido * 100 / tamano);
                if (avance != anterior) {
                    anterior = avance;
                    barra.setProgress(avance);
                    app.runOnUiThread(() -> porciento.setText(barra.getProgress() + " %"));
                }
            }
        }
    }
}
