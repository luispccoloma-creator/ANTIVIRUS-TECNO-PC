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

        LinearLayout barra = new LinearLayout(this);
        for (String nombre : new String[]{"Antivirus", "Firewall", "DNS", "Actualizar"}) {
            Button b = boton(nombre, 11, dp(10));
            b.setAllCaps(false);
            b.setPadding(0, 0, 0, 0);
            b.setOnClickListener(v -> {
                if (nombre.equals("Actualizar")) {
                    actualizador.buscar();
                } else if (nombre.equals("Antivirus")) {
                    motor.escanear();
                } else if (nombre.equals("DNS")) {
                    cambiarDns((Button) v);
                } else {
                    Toast.makeText(this, nombre + ": próximamente", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(44), 1);
            p.setMargins(dp(3), 0, dp(3), 0);
            if (nombre.equals("DNS") && DnsSeguro.activo) b.setText("DNS ✓");
            barra.addView(b, p);
        }
        raiz.addView(barra, new LinearLayout.LayoutParams(-1, -2));
        FrameLayout marco = new FrameLayout(this);
        marco.setBackgroundColor(Color.rgb(3, 10, 5));
        marco.setFitsSystemWindows(true);
        marco.addView(raiz);
        setContentView(marco);
    }

    private Button botonDns;

    private void cambiarDns(Button b) {
        botonDns = b;
        if (DnsSeguro.activo) {
            startService(new android.content.Intent(this, DnsSeguro.class).setAction("PARAR"));
            b.setText("DNS");
            Toast.makeText(this, "DNS seguro desactivado", Toast.LENGTH_SHORT).show();
            return;
        }
        android.content.Intent permiso = android.net.VpnService.prepare(this);
        if (permiso != null) {
            startActivityForResult(permiso, 1);
        } else {
            encenderDns();
        }
    }

    @Override
    protected void onActivityResult(int codigo, int resultado, android.content.Intent datos) {
        if (codigo == 1 && resultado == RESULT_OK) encenderDns();
    }

    private void encenderDns() {
        startService(new android.content.Intent(this, DnsSeguro.class));
        if (botonDns != null) botonDns.setText("DNS ✓");
        Toast.makeText(this, "DNS seguro activado", Toast.LENGTH_SHORT).show();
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
