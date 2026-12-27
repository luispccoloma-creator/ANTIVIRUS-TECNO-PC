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

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        actualizador = new Actualizador(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(3, 10, 5));
        scroll.setFitsSystemWindows(true);
        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        caja.setGravity(Gravity.CENTER_HORIZONTAL);
        caja.setPadding(dp(24), dp(32), dp(24), dp(32));
        scroll.addView(caja);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.icono);
        caja.addView(logo, new LinearLayout.LayoutParams(dp(160), dp(160)));

        TextView titulo = new TextView(this);
        titulo.setText("ANTIVIRUS\nTECNO PC");
        titulo.setTextColor(VERDE);
        titulo.setTextSize(30);
        titulo.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        titulo.setGravity(Gravity.CENTER);
        titulo.setPadding(0, dp(16), 0, dp(16));
        caja.addView(titulo);

        for (String nombre : new String[]{"Antivirus", "Firewall", "DNS seguro", "Actualizar"}) {
            Button b = new Button(this);
            b.setText(nombre);
            b.setTextColor(VERDE);
            b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            GradientDrawable fondo = new GradientDrawable();
            fondo.setColor(Color.rgb(8, 28, 12));
            fondo.setStroke(dp(2), VERDE);
            fondo.setCornerRadius(dp(12));
            b.setBackground(fondo);
            b.setOnClickListener(v -> {
                if (nombre.equals("Actualizar")) {
                    actualizador.buscar();
                } else {
                    Toast.makeText(this, nombre + ": próximamente", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(56));
            p.topMargin = dp(12);
            caja.addView(b, p);
        }
        setContentView(scroll);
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
