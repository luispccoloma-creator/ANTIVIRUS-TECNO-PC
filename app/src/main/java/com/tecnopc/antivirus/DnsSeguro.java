package com.tecnopc.antivirus;

import android.content.Intent;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import android.system.OsConstants;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.*;

/** VPN local: solo recibe las consultas DNS y las envía cifradas (DoT) a Quad9. */
public class DnsSeguro extends VpnService {
    static volatile boolean activo;
    static final String[][] SERVIDORES = {
            {"Quad9", "9.9.9.9", "dns.quad9.net"},
            {"Cloudflare", "1.1.1.2", "security.cloudflare-dns.com"},
            {"Google", "8.8.8.8", "dns.google"}};
    private String[] servidor = SERVIDORES[0];
    static volatile boolean cortafuegos;
    private ParcelFileDescriptor tunel;
    private ExecutorService hilos;
    private final ThreadLocal<SSLSocket> conexion = new ThreadLocal<>();

    @Override
    public int onStartCommand(Intent i, int banderas, int id) {
        if (i != null && "PARAR".equals(i.getAction())) {
            parar();
            stopSelf();
            return START_NOT_STICKY;
        }
        android.content.SharedPreferences datos = getSharedPreferences("vpn", MODE_PRIVATE);
        String modo = i != null && i.getAction() != null ? i.getAction()
                : datos.getString("modo", "DNS");
        datos.edit().putString("modo", modo).apply();
        parar();
        if ("FIREWALL".equals(modo)) return bloquear(datos);
        servidor = SERVIDORES[datos.getInt("servidor", 0)];
        tunel = new Builder()
                .setSession("DNS seguro TECNO PC")
                .addAddress("10.111.222.1", 32)
                .addDnsServer("10.111.222.2")
                .addRoute("10.111.222.2", 32)
                .allowFamily(OsConstants.AF_INET6)
                .setBlocking(true)
                .setMtu(4096)
                .establish();
        if (tunel == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        activo = true;
        hilos = Executors.newFixedThreadPool(4);
        ParcelFileDescriptor actual = tunel;
        ExecutorService grupo = hilos;
        new Thread(() -> leer(actual, grupo)).start();
        return START_STICKY;
    }

    private int bloquear(android.content.SharedPreferences datos) {
        Builder b = new Builder()
                .setSession("Firewall TECNO PC")
                .addAddress("10.111.222.1", 32)
                .addAddress("fd00:1:1::1", 128)
                .addRoute("0.0.0.0", 0)
                .addRoute("::", 0);
        int total = 0;
        for (String paquete : datos.getStringSet("bloqueadas",
                java.util.Collections.<String>emptySet())) {
            try {
                b.addAllowedApplication(paquete);
                total++;
            } catch (android.content.pm.PackageManager.NameNotFoundException e) {
                // La app ya no está instalada
            }
        }
        // Sin apps en la lista, la VPN cortaría a todas: no se enciende
        if (total > 0) tunel = b.establish();
        if (tunel == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        cortafuegos = true;
        return START_STICKY;
    }

    private void leer(ParcelFileDescriptor fd, ExecutorService grupo) {
        byte[] paquete = new byte[4096];
        try {
            FileInputStream entrada = new FileInputStream(fd.getFileDescriptor());
            FileOutputStream salida = new FileOutputStream(fd.getFileDescriptor());
            while (activo) {
                int n = entrada.read(paquete);
                if (n < 28 || (paquete[0] >> 4) != 4 || paquete[9] != 17) continue;
                int ip = (paquete[0] & 15) * 4;
                if (ip + 8 > n || puerto(paquete, ip + 2) != 53) continue;
                byte[] copia = Arrays.copyOf(paquete, n);
                grupo.execute(() -> responder(copia, ip, salida));
            }
        } catch (Exception e) {
            // El túnel se cerró
        }
    }

    private void responder(byte[] pedido, int ip, FileOutputStream salida) {
        byte[] consulta = Arrays.copyOfRange(pedido, ip + 8, pedido.length);
        for (int intento = 0; intento < 2; intento++) {
            try {
                byte[] r = preguntar(consulta);
                ByteBuffer p = ByteBuffer.allocate(28 + r.length);
                p.put((byte) 0x45).put((byte) 0).putShort((short) (28 + r.length));
                p.putInt(0).put((byte) 64).put((byte) 17).putShort((short) 0);
                p.put(pedido, 16, 4).put(pedido, 12, 4);
                p.put(pedido, ip + 2, 2).put(pedido, ip, 2);
                p.putShort((short) (8 + r.length)).putShort((short) 0).put(r);
                int suma = 0;
                for (int i = 0; i < 20; i += 2) suma += p.getShort(i) & 0xffff;
                while (suma > 0xffff) suma = (suma & 0xffff) + (suma >> 16);
                p.putShort(10, (short) ~suma);
                synchronized (salida) {
                    salida.write(p.array());
                }
                return;
            } catch (IOException e) {
                cerrarConexion();
            }
        }
    }

    private byte[] preguntar(byte[] consulta) throws IOException {
        SSLSocket s = conexion.get();
        if (s == null) {
            Socket base = new Socket();
            base.connect(new InetSocketAddress(servidor[1], 853), 5000);
            s = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                    .createSocket(base, servidor[2], 853, true);
            SSLParameters p = s.getSSLParameters();
            p.setEndpointIdentificationAlgorithm("HTTPS");
            s.setSSLParameters(p);
            s.setSoTimeout(5000);
            conexion.set(s);
        }
        ByteBuffer envio = ByteBuffer.allocate(consulta.length + 2);
        envio.putShort((short) consulta.length).put(consulta);
        s.getOutputStream().write(envio.array());
        DataInputStream in = new DataInputStream(s.getInputStream());
        byte[] r = new byte[in.readUnsignedShort()];
        in.readFully(r);
        return r;
    }

    private void cerrarConexion() {
        try {
            SSLSocket s = conexion.get();
            if (s != null) s.close();
        } catch (IOException e) {
            // Ya estaba cerrada
        }
        conexion.remove();
    }

    private static int puerto(byte[] p, int i) {
        return ((p[i] & 255) << 8) | (p[i + 1] & 255);
    }

    private void parar() {
        activo = false;
        cortafuegos = false;
        if (hilos != null) hilos.shutdownNow();
        try {
            if (tunel != null) tunel.close();
        } catch (IOException e) {
            // Nada que hacer
        }
        tunel = null;
    }

    @Override
    public void onDestroy() {
        parar();
        super.onDestroy();
    }
}
