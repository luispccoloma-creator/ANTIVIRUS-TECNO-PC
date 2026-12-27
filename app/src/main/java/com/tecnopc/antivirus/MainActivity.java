package com.tecnopc.antivirus;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    private static final int VERDE = Color.rgb(57, 255, 20);
    private Actualizador actualizador;
    private Motor motor;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        actualizador = new Actualizador(this);
        LinearLayout raiz = columna();
        raiz.setBackgroundColor(Color.rgb(3, 10, 5));
        raiz.setPadding(dp(12), dp(36), dp(12), dp(12));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.icono);
        raiz.addView(logo, new LinearLayout.LayoutParams(dp(110), dp(110)));
        raiz.addView(texto("ANTIVIRUS\nTECNO PC", 26));

        LinearLayout centro = columna();
        centro.setGravity(Gravity.CENTER);
        Button escanear = boton("ESCANEAR\nMÓVIL", 22, dp(100));
        TextView avance = texto("Listo para escanear", 14);
        Anillo anillo = new Anillo(this);
        anillo.setVisibility(android.view.View.INVISIBLE);
        FrameLayout circulo = new FrameLayout(this);
        circulo.addView(anillo, new FrameLayout.LayoutParams(dp(224), dp(224)));
        circulo.addView(escanear, new FrameLayout.LayoutParams(dp(200), dp(200), Gravity.CENTER));
        centro.addView(circulo, new LinearLayout.LayoutParams(dp(224), dp(224)));
        centro.addView(avance);
        raiz.addView(centro, new LinearLayout.LayoutParams(-1, 0, 1));

        motor = new Motor(this, escanear, avance, anillo);
        escanear.setOnClickListener(v -> motor.escanear());

        LinearLayout barra = columna();
        LinearLayout arriba = new LinearLayout(this);
        LinearLayout abajo = new LinearLayout(this);
        barra.addView(arriba, new LinearLayout.LayoutParams(-1, -2));
        barra.addView(abajo, new LinearLayout.LayoutParams(-1, -2));
        for (String nombre : new String[]{"Antivirus", "Firewall", "DNS", "Dark web", "Actualizar"}) {
            Button b = boton(nombre, 11, dp(10));
            b.setAllCaps(false);
            b.setPadding(0, 0, 0, 0);
            b.setOnClickListener(v -> {
                if (nombre.equals("Actualizar")) {
                    actualizador.buscar();
                } else if (nombre.equals("Antivirus")) {
                    motor.escanear();
                } else if (nombre.equals("Dark web")) {
                    abrirTor();
                } else if (nombre.equals("DNS")) {
                    cambiarDns();
                } else if (nombre.equals("Firewall")) {
                    elegirApps();
                } else {
                    Toast.makeText(this, nombre + ": próximamente", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(44), 1);
            p.setMargins(dp(3), dp(6), dp(3), 0);
            if (nombre.equals("DNS")) botonDns = b;
            if (nombre.equals("Firewall")) botonFirewall = b;
            (arriba.getChildCount() < 3 ? arriba : abajo).addView(b, p);
        }
        pintar(DnsSeguro.activo, DnsSeguro.cortafuegos);
        raiz.addView(barra, new LinearLayout.LayoutParams(-1, -2));
        FrameLayout marco = new FrameLayout(this);
        marco.setBackgroundColor(Color.rgb(3, 10, 5));
        marco.setFitsSystemWindows(true);
        marco.addView(raiz);
        setContentView(marco);
    }

    private Button botonDns;
    private Button botonFirewall;
    private String pendiente;

    private void pintar(boolean dns, boolean firewall) {
        botonDns.setText(dns ? "DNS ✓" : "DNS");
        botonFirewall.setText(firewall ? "Firewall ✓" : "Firewall");
    }

    private void cambiarDns() {
        android.content.SharedPreferences datos = getSharedPreferences("vpn", MODE_PRIVATE);
        int actual = datos.getInt("servidor", 0);
        String[] opciones = new String[5];
        for (int i = 0; i < 3; i++) {
            opciones[i] = DnsSeguro.SERVIDORES[i][0]
                    + (DnsSeguro.activo && actual == i ? "  ✓" : "")
                    + (i == 2 ? " (sin filtro de malware)" : "");
        }
        opciones[3] = "Probar velocidad";
        opciones[4] = "Apagar DNS";
        new android.app.AlertDialog.Builder(this)
                .setTitle("DNS seguro")
                .setItems(opciones, (d, i) -> {
                    if (i < 3) {
                        datos.edit().putInt("servidor", i).apply();
                        pedirVpn("DNS");
                    } else if (i == 3) {
                        probarVelocidad();
                    } else if (DnsSeguro.activo) {
                        apagar();
                    }
                })
                .show();
    }

    private void probarVelocidad() {
        Toast.makeText(this, "Probando...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            StringBuilder informe = new StringBuilder();
            for (String[] servidor : DnsSeguro.SERVIDORES) {
                long inicio = android.os.SystemClock.elapsedRealtime();
                try (java.net.Socket s = new java.net.Socket()) {
                    s.connect(new java.net.InetSocketAddress(servidor[1], 853), 4000);
                    long ms = android.os.SystemClock.elapsedRealtime() - inicio;
                    informe.append(servidor[0]).append(": ").append(ms).append(" ms\n");
                } catch (java.io.IOException e) {
                    informe.append(servidor[0]).append(": no responde\n");
                }
            }
            runOnUiThread(() -> {
                if (isFinishing()) return;
                new android.app.AlertDialog.Builder(this)
                        .setTitle("Menor número = responde antes")
                        .setMessage(informe.toString())
                        .setPositiveButton("Elegir DNS", (d, w) -> cambiarDns())
                        .setNegativeButton("Cerrar", null)
                        .show();
            });
        }).start();
    }

    private void abrirTor() {
        android.content.Intent tor = getPackageManager()
                .getLaunchIntentForPackage("org.torproject.torbrowser");
        if (tor != null) {
            startActivity(tor);
            return;
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("Necesitas Tor Browser")
                .setMessage("Se abrirá la página oficial del Proyecto Tor para descargarlo.")
                .setPositiveButton("Abrir", (d, w) -> {
                    try {
                        startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://www.torproject.org/download/")));
                    } catch (android.content.ActivityNotFoundException e) {
                        Toast.makeText(this, "No hay navegador", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private void apagar() {
        startService(new android.content.Intent(this, DnsSeguro.class).setAction("PARAR"));
        pintar(false, false);
        Toast.makeText(this, "Protección de red desactivada", Toast.LENGTH_SHORT).show();
    }

    private void pedirVpn(String modo) {
        pendiente = modo;
        android.content.Intent permiso = android.net.VpnService.prepare(this);
        if (permiso != null) {
            startActivityForResult(permiso, 1);
        } else {
            encender();
        }
    }

    @Override
    protected void onActivityResult(int codigo, int resultado, android.content.Intent datos) {
        if (codigo == 1 && resultado == RESULT_OK) encender();
    }

    private void encender() {
        if (pendiente == null) return;
        startService(new android.content.Intent(this, DnsSeguro.class).setAction(pendiente));
        boolean dns = pendiente.equals("DNS");
        pintar(dns, !dns);
        Toast.makeText(this, dns ? "DNS seguro activado" : "Firewall activado",
                Toast.LENGTH_SHORT).show();
    }

    private void elegirApps() {
        android.content.pm.PackageManager pm = getPackageManager();
        java.util.TreeMap<String, String> apps = new java.util.TreeMap<>();
        for (android.content.pm.ApplicationInfo a : pm.getInstalledApplications(0)) {
            if ((a.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                    || a.packageName.equals(getPackageName())) continue;
            apps.put(a.loadLabel(pm) + "\n" + a.packageName, a.packageName);
        }
        String[] nombres = apps.keySet().toArray(new String[0]);
        String[] paquetes = apps.values().toArray(new String[0]);
        android.content.SharedPreferences datos = getSharedPreferences("vpn", MODE_PRIVATE);
        java.util.Set<String> elegidas = new java.util.HashSet<>(
                datos.getStringSet("bloqueadas", new java.util.HashSet<String>()));
        boolean[] marcas = new boolean[paquetes.length];
        for (int i = 0; i < paquetes.length; i++) marcas[i] = elegidas.contains(paquetes[i]);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Marca las apps SIN Internet")
                .setMultiChoiceItems(nombres, marcas, (d, i, si) -> {
                    if (si) elegidas.add(paquetes[i]); else elegidas.remove(paquetes[i]);
                })
                .setPositiveButton("Activar", (d, w) -> {
                    datos.edit().putStringSet("bloqueadas", elegidas).apply();
                    if (!elegidas.isEmpty()) {
                        pedirVpn("FIREWALL");
                    } else if (DnsSeguro.cortafuegos) {
                        apagar();
                    }
                })
                .setNeutralButton("Apagar", (d, w) -> {
                    if (DnsSeguro.cortafuegos) apagar();
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private LinearLayout columna() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        return c;
    }

    private TextView texto(String contenido, int tamano) {
        TextView t = new TextView(this);
        t.setText(contenido);
        t.setTextSize(tamano);
        t.setTextColor(VERDE);
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(12), 0, 0);
        return t;
    }

    private Button boton(String nombre, int tamano, int radio) {
        Button b = new Button(this);
        b.setText(nombre);
        b.setTextSize(tamano);
        b.setTextColor(VERDE);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(Color.rgb(8, 28, 12));
        fondo.setStroke(dp(2), VERDE);
        fondo.setCornerRadius(radio);
        b.setBackground(fondo);
        return b;
    }

    @Override
    protected void onDestroy() {
        actualizador.cerrar();
        super.onDestroy();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
