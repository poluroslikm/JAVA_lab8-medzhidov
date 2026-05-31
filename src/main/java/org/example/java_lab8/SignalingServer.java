package org.example.java_lab8;

import javax.sound.sampled.*;
import java.net.*;

public class AudioSender implements Runnable {
    private final String remoteIp;
    private final int remoteUdpPort;
    private volatile boolean running = false;
    private volatile boolean muted = false;   // Вариант 13: флаг заглушки
    private TargetDataLine line;

    public AudioSender(String remoteIp, int remoteUdpPort) {
        this.remoteIp = remoteIp;
        this.remoteUdpPort = remoteUdpPort;
    }

    @Override
    public void run() {
        try {
            AudioFormat format = new AudioFormat(
                    AppConfig.AUDIO_SAMPLE_RATE, AppConfig.AUDIO_SAMPLE_SIZE,
                    AppConfig.AUDIO_CHANNELS, true, false);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
            line = (TargetDataLine) AudioSystem.getLine(info);
            line.open(format);
            line.start();

            DatagramSocket socket = new DatagramSocket();
            InetAddress address = InetAddress.getByName(remoteIp);
            byte[] buffer = new byte[AppConfig.AUDIO_BUFFER_SIZE];
            // Тишина — буфер нулей для mute
            byte[] silence = new byte[AppConfig.AUDIO_BUFFER_SIZE];

            while (running) {
                int bytesRead = line.read(buffer, 0, buffer.length);
                if (bytesRead > 0) {
                    // Вариант 13: если mute — не отправляем пакет
                    if (!muted) {
                        DatagramPacket packet = new DatagramPacket(
                                buffer, bytesRead, address, remoteUdpPort);
                        socket.send(packet);
                    }
                    // Микрофон продолжает читать — соединение остаётся
                }
            }
            socket.close();
        } catch (Exception e) {
            if (running) e.printStackTrace();
        } finally {
            stop();
        }
    }

    public void start() {
        running = true;
        new Thread(this, "AudioSender").start();
    }

    public void stop() {
        running = false;
        if (line != null) { line.stop(); line.close(); }
    }

    /** Вариант 13: включить/выключить заглушку микрофона */
    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public boolean isMuted() { return muted; }
}