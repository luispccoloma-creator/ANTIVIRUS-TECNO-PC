package com.tecnopc.antivirus;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.*;
import android.net.Uri;
import android.widget.Button;
import android.widget.TextView;
import java.io.*;
import java.net.URL;
import java.net.URLConnection;
import java.security.MessageDigest;
import java.util.*;

class Motor {
    private static final String FIRMAS =
            "https://raw.githubusercontent.com/luispccoloma-creator/ANTIVIRUS-TECNO-PC/main/firmas.txt";
    private final Activity app;
    private final Button boton;
    private final TextView avance;

    private final android.view.View anillo;

    Motor(Activity app, Button boton, TextView avance, android.view.View anillo) {
        this.anillo = anillo;
        this.app = app;
        this.boton = boton;
        this.avance = avance;
    }

    void escanear() {
        if (!boton.isEnabled()) return;
        boton.setEnabled(false);
        anillo.setVisibility(android.view.View.VISIBLE);
        new Thread(() -> {
            Set<String> firmas = descargarFirmas();
            PackageManager pm = app.getPackageManager();
            List<String> nombres = new ArrayList<>();
            List<String> paquetes = new ArrayList<>();
            List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            int total = 0;
            int errores = 0;
            for (int i = 0; i < apps.size(); i++) {
                ApplicationInfo a = apps.get(i);
                if ((a.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                        || a.packageName.equals(app.getPackageName())) continue;
                String nombre = a.loadLabel(pm).toString();
                String mensaje = "Analizando: " + nombre;
                app.runOnUiThread(() -> avance.setText(mensaje));
                total++;
                try {
                    String motivo = null;
                    if (firmas.contains(huella(a.sourceDir))) {
                        motivo = "VIRUS conocido";
                    } else if (!"com.android.vending".equals(
                            pm.getInstallerPackageName(a.packageName))
                            && riesgosa(pm, a.packageName)) {
                        motivo = "Revisar: fuera de Play Store con permisos delicados";
                    }
                    if (motivo != null) {
                        nombres.add(nombre + "\n" + motivo);
                        paquetes.add(a.packageName);
                    }
                } catch (Exception e) {
                    errores++;
                }
            }
            String resumen = total + " apps analizadas, " + paquetes.size() + " avisos"
                    + (errores > 0 ? ", " + errores + " sin revisar" : "")
                    + (firmas.isEmpty() ? "\nSin lista de virus: solo se revisaron permisos" : "");
            app.runOnUiThread(() -> mostrar(resumen, nombres, paquetes));
        }).start();
    }

    private void mostrar(String resumen, List<String> nombres, List<String> paquetes) {
        boton.setEnabled(true);
        anillo.setVisibility(android.view.View.INVISIBLE);
        avance.setText(resumen);
        if (paquetes.isEmpty() || app.isFinishing()) return;
        new AlertDialog.Builder(app)
                .setTitle("Toca una app para desinstalarla")
                .setItems(nombres.toArray(new String[0]), (d, i) -> app.startActivity(
                        new Intent(Intent.ACTION_DELETE,
                                Uri.parse("package:" + paquetes.get(i)))))
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private boolean riesgosa(PackageManager pm, String paquete) throws Exception {
        PackageInfo p = pm.getPackageInfo(paquete,
                PackageManager.GET_PERMISSIONS | PackageManager.GET_SERVICES);
        if (p.requestedPermissions != null) {
            for (String permiso : p.requestedPermissions) {
                if (permiso.equals("android.permission.RECEIVE_SMS")
                        || permiso.equals("android.permission.READ_SMS")) return true;
            }
        }
        if (p.services != null) {
            for (ServiceInfo s : p.services) {
                if ("android.permission.BIND_ACCESSIBILITY_SERVICE".equals(s.permission)) return true;
            }
        }
        return false;
    }

    private Set<String> descargarFirmas() {
        Set<String> firmas = new HashSet<>();
        try {
            URLConnection c = new URL(FIRMAS).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(20000);
            try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                String linea;
                while ((linea = r.readLine()) != null) {
                    linea = linea.trim().toLowerCase(Locale.ROOT);
                    if (linea.matches("[0-9a-f]{64}")) firmas.add(linea);
                }
            }
        } catch (IOException e) {
            firmas.clear();
        }
        return firmas;
    }

    private String huella(String ruta) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(ruta)) {
            byte[] bloque = new byte[65536];
            int n;
            while ((n = in.read(bloque)) != -1) md.update(bloque, 0, n);
        }
        StringBuilder s = new StringBuilder();
        for (byte b : md.digest()) s.append(String.format("%02x", b & 0xff));
        return s.toString();
    }
}
